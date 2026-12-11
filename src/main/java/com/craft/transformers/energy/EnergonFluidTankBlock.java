package com.craft.transformers.energy;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class EnergonFluidTankBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public EnergonFluidTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof EnergonFuelCanisterItem canister) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergonFluidTankBlockEntity tank) {
                EnergonFluidData cFluid = EnergonFuelCanisterItem.getFluid(stack);

                if (player.isShiftKeyDown() || cFluid.totalMb() > 0 && (tank.totalMb() == 0 || cFluid.isFull())) {
                    // Drain canister -> tank
                    int space = tank.getFreeSpace();
                    if (space > 0 && (canister.isCreative() || !cFluid.isEmpty())) {
                        int move = canister.isCreative() ? Math.min(2000, space) : Math.min(cFluid.totalMb(), space);
                        if (move > 0) {
                            if (canister.isCreative()) {
                                tank.addFluid(move, 0);
                            } else {
                                int addRed = Math.round((float) move * cFluid.redMb() / cFluid.totalMb());
                                int addBlue = move - addRed;
                                tank.addFluid(addBlue, addRed);
                                EnergonFuelCanisterItem.setFluid(stack, cFluid.withDrained(move));
                            }
                            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.75F, 1.1F);
                        }
                    }
                } else if (!canister.isCreative() && tank.totalMb() > 0 && !cFluid.isFull()) {
                    // Fill canister <- tank
                    int space = cFluid.capacity() - cFluid.totalMb();
                    int move = Math.min(space, tank.totalMb());
                    if (move > 0) {
                        int[] drained = tank.drainMixed(move);
                        EnergonFuelCanisterItem.setFluid(stack, cFluid.withAdded(drained[0], drained[1]));
                        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.75F, 1.1F);
                    }
                }

                player.displayClientMessage(Component.translatable("message.transformers.tank_status",
                        tank.totalMb(), EnergonFluidTankBlockEntity.CAPACITY), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof EnergonFluidTankBlockEntity tank) {
            serverPlayer.openMenu(tank, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof EnergonFluidTankBlockEntity tank) {
            for (int i = 0; i < tank.getInventory().getSlots(); i++) {
                ItemStack s = tank.getInventory().getStackInSlot(i);
                if (!s.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergonFluidTankBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != ModBlockEntities.ENERGON_FLUID_TANK.get()
                ? null
                : (lvl, p, st, be) -> ((EnergonFluidTankBlockEntity) be).serverTick(lvl, p);
    }
}
