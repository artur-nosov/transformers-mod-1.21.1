package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModSounds;
import com.craft.transformers.transformer.ArmorColorData;
import com.craft.transformers.transformer.DyeColorUtil;
import com.craft.transformers.transformer.TransformerArmorItem;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;

public class DisplayStationBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1); // 0 = base, 1 = top
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public DisplayStationBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public static BlockPos getBasePos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == 0 ? pos : pos.below();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos();
        if (base.getY() + 1 >= level.getMaxBuildHeight()) return null;
        if (!level.getBlockState(base.above()).canBeReplaced(context)) return null;
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(PART, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            level.setBlock(pos.above(), state.setValue(PART, 1), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        int part = state.getValue(PART);
        if (dir == Direction.UP && part == 0 && (!neighbor.is(this) || neighbor.getValue(PART) != 1)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (dir == Direction.DOWN && part == 1 && (!neighbor.is(this) || neighbor.getValue(PART) != 0)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos base = getBasePos(state, pos);
        Integer dyeRgb = DyeColorUtil.getRgbForDye(stack);
        if (dyeRgb != null) {
            if (!level.isClientSide && level.getBlockEntity(base) instanceof DisplayStationBlockEntity be) {
                boolean secondary = player.isShiftKeyDown();
                boolean dyedAny = false;
                ItemStackHandler inv = be.getInventory();
                for (int i = 0; i < 4; i++) {
                    ItemStack armorStack = inv.getStackInSlot(i);
                    if (armorStack.getItem() instanceof TransformerArmorItem armor && armor.getTransformerType().supportsDyeing()) {
                        ArmorColorData cur = armorStack.get(ModDataComponents.ARMOR_COLOR.get());
                        int prim = cur != null ? cur.primaryRgb() : 0xFFFFFF;
                        int sec = cur != null ? cur.secondaryRgb() : 0xFFFFFF;
                        ArmorColorData updated = secondary ? new ArmorColorData(prim, dyeRgb) : new ArmorColorData(dyeRgb, sec);
                        armorStack.set(ModDataComponents.ARMOR_COLOR.get(), updated);
                        dyedAny = true;
                    }
                }
                if (dyedAny) {
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                    be.syncToClients();
                    level.playSound(null, base, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.displayClientMessage(Component.translatable(
                            secondary ? "message.transformers.display_station.dyed_secondary" : "message.transformers.display_station.dyed_primary"
                    ), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.transformers.display_station.cannot_dye"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(Items.WATER_BUCKET) || stack.is(Items.SPONGE)) {
            if (!level.isClientSide && level.getBlockEntity(base) instanceof DisplayStationBlockEntity be) {
                boolean cleanedAny = false;
                ItemStackHandler inv = be.getInventory();
                for (int i = 0; i < 4; i++) {
                    ItemStack armorStack = inv.getStackInSlot(i);
                    if (!armorStack.isEmpty() && armorStack.has(ModDataComponents.ARMOR_COLOR.get())) {
                        armorStack.remove(ModDataComponents.ARMOR_COLOR.get());
                        cleanedAny = true;
                    }
                }
                if (cleanedAny) {
                    be.syncToClients();
                    level.playSound(null, base, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.1F);
                    player.displayClientMessage(Component.translatable("message.transformers.display_station.dye_cleared"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(ModItems.COLOR_COMPONENT.get())) {
            if (!level.isClientSide && level.getBlockEntity(base) instanceof DisplayStationBlockEntity be) {
                ItemStackHandler inv = be.getInventory();
                ArmorColorData first = null;
                boolean hasDyeable = false;
                for (int i = 0; i < 4; i++) {
                    ItemStack armorStack = inv.getStackInSlot(i);
                    if (armorStack.getItem() instanceof TransformerArmorItem armor && armor.getTransformerType().supportsDyeing()) {
                        hasDyeable = true;
                        if (first == null) {
                            first = armorStack.get(ModDataComponents.ARMOR_COLOR.get());
                        }
                    }
                }
                if (hasDyeable && DyeColorUtil.PRESET_SCHEMES.length > 0) {
                    int idx = 0;
                    if (first != null) {
                        for (int p = 0; p < DyeColorUtil.PRESET_SCHEMES.length; p++) {
                            int[] scheme = DyeColorUtil.PRESET_SCHEMES[p];
                            if (first.primaryRgb() == scheme[0] && first.secondaryRgb() == scheme[1]) {
                                idx = (p + 1) % DyeColorUtil.PRESET_SCHEMES.length;
                                break;
                            }
                        }
                    }
                    int[] chosen = DyeColorUtil.PRESET_SCHEMES[idx];
                    ArmorColorData preset = new ArmorColorData(chosen[0], chosen[1]);
                    for (int i = 0; i < 4; i++) {
                        ItemStack armorStack = inv.getStackInSlot(i);
                        if (armorStack.getItem() instanceof TransformerArmorItem armor && armor.getTransformerType().supportsDyeing()) {
                            armorStack.set(ModDataComponents.ARMOR_COLOR.get(), preset);
                        }
                    }
                    be.syncToClients();
                    level.playSound(null, base, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.9F, 1.2F);
                    player.displayClientMessage(Component.translatable("message.transformers.display_station.preset_applied"), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.transformers.display_station.cannot_dye"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (player.isShiftKeyDown()) {
            return togglePreviewMode(level, base, player)
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (stack.getItem() instanceof TransformerArmorItem armor) {
            if (!level.isClientSide && level.getBlockEntity(base) instanceof DisplayStationBlockEntity be) {
                int slotIdx = DisplayStationBlockEntity.slotIndexFor(armor.getEquipmentSlot());
                if (slotIdx >= 0) {
                    ItemStack prev = be.getInventory().getStackInSlot(slotIdx).copy();
                    be.getInventory().setStackInSlot(slotIdx, stack.copyWithCount(1));
                    if (!player.isCreative()) {
                        if (stack.getCount() == 1) {
                            player.setItemInHand(hand, prev);
                        } else {
                            stack.shrink(1);
                            if (!prev.isEmpty() && !player.getInventory().add(prev)) {
                                player.drop(prev, false);
                            }
                        }
                    } else if (!prev.isEmpty() && !player.getInventory().add(prev)) {
                        player.drop(prev, false);
                    }
                    be.syncToClients();
                    level.playSound(null, base, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.8F, 1.0F);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos base = getBasePos(state, pos);
        if (player.isShiftKeyDown()) {
            togglePreviewMode(level, base, player);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getBlockEntity(base) instanceof DisplayStationBlockEntity be) {
            serverPlayer.openMenu(be, buf -> buf.writeBlockPos(base));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private boolean togglePreviewMode(Level level, BlockPos base, Player player) {
        if (!level.isClientSide && level.getBlockEntity(base) instanceof DisplayStationBlockEntity be) {
            boolean jet = !be.isVehiclePreview();
            be.setVehiclePreview(jet);
            level.playSound(
                    null,
                    base,
                    jet ? ModSounds.TRANSFORM_STEALTH_IN.get() : ModSounds.TRANSFORM_STEALTH.get(),
                    SoundSource.BLOCKS,
                    0.8F,
                    1.0F
            );
            player.displayClientMessage(Component.translatable(
                    jet ? "message.transformers.display_station.mode_jet" : "message.transformers.display_station.mode_robot"
            ), true);
            return true;
        }
        return level.isClientSide;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide && state.getValue(PART) == 0 && level.getBlockEntity(pos) instanceof DisplayStationBlockEntity be) {
                ItemStackHandler inv = be.getInventory();
                for (int i = 0; i < inv.getSlots(); i++) {
                    ItemStack s = inv.getStackInSlot(i);
                    if (!s.isEmpty()) {
                        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DisplayStationBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide || type != ModBlockEntities.DISPLAY_STATION.get() || state.getValue(PART) != 0) {
            return null;
        }
        return (lvl, p, st, be) -> ((DisplayStationBlockEntity) be).clientTick();
    }
}
