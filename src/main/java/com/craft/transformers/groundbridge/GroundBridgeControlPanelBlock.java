package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class GroundBridgeControlPanelBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<PanelPart> PART = EnumProperty.create("part", PanelPart.class);
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.25, 16.0);

    public enum PanelPart implements StringRepresentable {
        LEFT("left"),
        RIGHT("right");

        private final String name;

        PanelPart(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public GroundBridgeControlPanelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, PanelPart.LEFT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /**
     * When looking at the front of the panel, the RIGHT half sits one block to the player's right
     * (which is {@code facing.getCounterClockWise()} when {@code FACING} points toward the player).
     */
    public static Direction getRightHalfOffset(Direction facing) {
        return facing.getCounterClockWise();
    }

    public static BlockPos getMasterPos(BlockState state, BlockPos pos) {
        if (state.getValue(PART) == PanelPart.LEFT) {
            return pos;
        }
        return pos.relative(getRightHalfOffset(state.getValue(FACING)).getOpposite());
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos rightPos = context.getClickedPos().relative(getRightHalfOffset(facing));
        Level level = context.getLevel();
        if (level.getWorldBorder().isWithinBounds(rightPos) && level.getBlockState(rightPos).canBeReplaced(context)) {
            return this.defaultBlockState().setValue(FACING, facing).setValue(PART, PanelPart.LEFT);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            BlockPos rightPos = pos.relative(getRightHalfOffset(state.getValue(FACING)));
            level.setBlock(rightPos, state.setValue(PART, PanelPart.RIGHT), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction expectedNeighbor = state.getValue(PART) == PanelPart.LEFT
                ? getRightHalfOffset(state.getValue(FACING))
                : getRightHalfOffset(state.getValue(FACING)).getOpposite();
        if (direction == expectedNeighbor) {
            if (!neighborState.is(this) || neighborState.getValue(PART) == state.getValue(PART)) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (state.getValue(PART) == PanelPart.LEFT) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof GroundBridgeControlPanelBlockEntity panel) {
                    panel.releaseForcedChunk();
                    Containers.dropContents(level, pos, panel.getDrops());
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockPos masterPos = getMasterPos(state, pos);
        BlockEntity be = level.getBlockEntity(masterPos);
        if (!(be instanceof GroundBridgeControlPanelBlockEntity panel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // 1. Coordinate Storage Drive (CSD) loads saved coordinates directly
        if (stack.getItem() instanceof CoordinateStorageDriveItem && !player.isShiftKeyDown()) {
            GlobalPos saved = stack.get(ModDataComponents.STORED_TARGET.get());
            if (saved != null) {
                if (!level.isClientSide) {
                    if (panel.isLeverActive()) {
                        player.displayClientMessage(Component.translatable("csd.load.fail").withStyle(ChatFormatting.RED), true);
                    } else {
                        panel.loadTargetFromGlobalPos(saved);
                        player.displayClientMessage(Component.translatable(
                                "csd.load.success",
                                saved.dimension().location().getPath(),
                                saved.pos().getX(), saved.pos().getY(), saved.pos().getZ()
                        ).withStyle(ChatFormatting.GREEN), true);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        // 2. Ground Bridge Remote binds on Shift+Right-Click OR when unbound
        if (stack.getItem() instanceof GroundBridgeRemoteItem
                && (player.isShiftKeyDown() || stack.get(ModDataComponents.STORED_TARGET.get()) == null)) {
            if (!level.isClientSide) {
                stack.set(ModDataComponents.STORED_TARGET.get(), GlobalPos.of(level.dimension(), masterPos));
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.3F);
                player.displayClientMessage(Component.translatable(
                        "remote.bind.success",
                        masterPos.getX(), masterPos.getY(), masterPos.getZ()
                ).withStyle(ChatFormatting.AQUA), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos masterPos = getMasterPos(state, pos);
        BlockEntity be = level.getBlockEntity(masterPos);
        if (!(be instanceof GroundBridgeControlPanelBlockEntity panel)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                panel.toggleLever();
            } else {
                panel.openMenuFor(serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == PanelPart.LEFT ? new GroundBridgeControlPanelBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != PanelPart.LEFT || type != ModBlockEntities.GROUND_BRIDGE_CONTROL_PANEL.get()) {
            return null;
        }
        return (lvl, p, st, be) -> ((GroundBridgeControlPanelBlockEntity) be).tick(lvl, p, st);
    }
}
