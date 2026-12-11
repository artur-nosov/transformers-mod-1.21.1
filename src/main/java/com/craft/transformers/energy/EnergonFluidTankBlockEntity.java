package com.craft.transformers.energy;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;

public class EnergonFluidTankBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CAPACITY = 16_000;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int blueMb = 0;
    private int redMb = 0;

    public EnergonFluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGON_FLUID_TANK.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }

    public void serverTick(Level level, BlockPos pos) {
        if (level.getGameTime() % 4L != 0L) return;

        // Slot 0: Drain EnergonFuelCanisterItem -> tank
        ItemStack drainCan = inventory.getStackInSlot(0);
        if (drainCan.getItem() instanceof EnergonFuelCanisterItem can && getFreeSpace() > 0) {
            EnergonFluidData cFluid = EnergonFuelCanisterItem.getFluid(drainCan);
            if (can.isCreative()) {
                addFluid(Math.min(500, getFreeSpace()), 0);
            } else if (!cFluid.isEmpty()) {
                int move = Math.min(500, Math.min(cFluid.totalMb(), getFreeSpace()));
                if (move > 0) {
                    int addRed = Math.round((float) move * cFluid.redMb() / cFluid.totalMb());
                    int addBlue = move - addRed;
                    addFluid(addBlue, addRed);
                    EnergonFuelCanisterItem.setFluid(drainCan, cFluid.withDrained(move));
                }
            }
        }

        // Slot 1: Fill EnergonFuelCanisterItem <- tank
        ItemStack fillCan = inventory.getStackInSlot(1);
        if (fillCan.getItem() instanceof EnergonFuelCanisterItem can && !can.isCreative() && totalMb() > 0) {
            EnergonFluidData cFluid = EnergonFuelCanisterItem.getFluid(fillCan);
            int space = cFluid.capacity() - cFluid.totalMb();
            int move = Math.min(500, Math.min(space, totalMb()));
            if (move > 0) {
                int[] drained = drainMixed(move);
                EnergonFuelCanisterItem.setFluid(fillCan, cFluid.withAdded(drained[0], drained[1]));
            }
        }

        if (totalMb() <= 0) return;

        // 1. Gravity drain into another tank below
        if (level.getBlockEntity(pos.below()) instanceof EnergonFluidTankBlockEntity lower && lower.getFreeSpace() > 0) {
            int move = Math.min(250, Math.min(totalMb(), lower.getFreeSpace()));
            if (move > 0) {
                int[] drained = drainMixed(move);
                lower.addFluid(drained[0], drained[1]);
                return;
            }
        }

        // 2. Auto-feed adjacent Energon Transmitters
        for (Direction dir : Direction.values()) {
            if (level.getBlockEntity(pos.relative(dir)) instanceof EnergonTransmitterBlockEntity transmitter) {
                int free = transmitter.getFreeFluidSpace();
                if (free > 0) {
                    int[] moved = drainMixed(Math.min(50, free));
                    transmitter.addFluid(moved[0], moved[1]);
                    break;
                }
            }
        }
    }

    public int totalMb() { return blueMb + redMb; }
    public int getBlueMb() { return blueMb; }
    public int getRedMb() { return redMb; }
    public int getFreeSpace() { return Math.max(0, CAPACITY - totalMb()); }

    public int getBlendedRgb() {
        return new EnergonFluidData(blueMb, redMb, CAPACITY).getBlendedRgb();
    }

    public void addFluid(int addBlue, int addRed) {
        int free = getFreeSpace();
        int b = Math.min(free, Math.max(0, addBlue));
        free -= b;
        int r = Math.min(free, Math.max(0, addRed));
        if (b > 0 || r > 0) {
            blueMb += b;
            redMb += r;
            syncToClients();
        }
    }

    public int[] drainMixed(int amount) {
        int total = totalMb();
        if (total <= 0 || amount <= 0) return new int[]{0, 0};
        int actual = Math.min(total, amount);
        int takeRed = Math.round((float) actual * redMb / total);
        int takeBlue = actual - takeRed;
        if (takeBlue > blueMb) {
            takeRed += (takeBlue - blueMb);
            takeBlue = blueMb;
        }
        if (takeRed > redMb) {
            takeBlue += (takeRed - redMb);
            takeRed = redMb;
        }
        blueMb = Math.max(0, blueMb - takeBlue);
        redMb = Math.max(0, redMb - takeRed);
        syncToClients();
        return new int[]{takeBlue, takeRed};
    }

    public void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState s = getBlockState();
            level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", inventory.serializeNBT(registries));
        tag.putInt("BlueMb", blueMb);
        tag.putInt("RedMb", redMb);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) inventory.deserializeNBT(registries, tag.getCompound("Items"));
        blueMb = tag.getInt("BlueMb");
        redMb = tag.getInt("RedMb");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.transformers.energon_fluid_tank");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new EnergonTankMenu(id, playerInv, this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
