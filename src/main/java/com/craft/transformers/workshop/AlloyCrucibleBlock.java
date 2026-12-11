package com.craft.transformers.workshop;

import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.energy.EnergonFuelCanisterItem;
import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;

public class AlloyCrucibleBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public AlloyCrucibleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false)
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, ACTIVE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof EnergonFuelCanisterItem canister) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof AlloyCrucibleBlockEntity be) {
                int space = be.getMaxEnergonStored() - be.getEnergonStored();
                if (space <= 0) {
                    player.displayClientMessage(Component.translatable("message.transformers.alloy_crucible.full"), true);
                    return ItemInteractionResult.CONSUME;
                }

                EnergonFluidData fluid = EnergonFuelCanisterItem.getFluid(stack);
                if (canister.isCreative() || !fluid.isEmpty()) {
                    int maxMbBySpace = Math.max(1, space / 10);
                    int drainMb = canister.isCreative() ? Math.min(250, maxMbBySpace) : Math.min(250, Math.min(fluid.totalMb(), maxMbBySpace));
                    if (drainMb > 0) {
                        int embAdded = Math.round(drainMb * fluid.getEnergyPerMb() * 2.0F);
                        if (embAdded <= 0) embAdded = drainMb * 10;
                        int accepted = be.receiveEnergon(Math.min(space, embAdded), false);
                        if (accepted > 0 && !canister.isCreative()) {
                            EnergonFuelCanisterItem.setFluid(stack, fluid.withDrained(drainMb));
                        }
                        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.25F);
                        player.displayClientMessage(Component.translatable("message.transformers.alloy_crucible.energy",
                                be.getEnergonStored(), be.getMaxEnergonStored()), true);
                    }
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (level.getBlockEntity(pos) instanceof AlloyCrucibleBlockEntity be) {
                sp.openMenu(be, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof AlloyCrucibleBlockEntity be) {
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
        return new AlloyCrucibleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != ModBlockEntities.ALLOY_CRUCIBLE.get()
                ? null
                : (lvl, p, st, be) -> ((AlloyCrucibleBlockEntity) be).serverTick(lvl, p, st);
    }
}
