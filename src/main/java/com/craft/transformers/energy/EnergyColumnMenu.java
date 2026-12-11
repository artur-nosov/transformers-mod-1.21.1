package com.craft.transformers.energy;

import com.craft.transformers.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class EnergyColumnMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;

    public EnergyColumnMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, new ItemStackHandler(2), new SimpleContainerData(5), buf.readBlockPos());
    }

    public EnergyColumnMenu(int id, Inventory playerInv, EnergyColumnBlockEntity be) {
        this(id, playerInv, be.getInventory(), new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> be.getEnergonStored() >>> 16;
                    case 1 -> be.getEnergonStored() & 0xFFFF;
                    case 2 -> be.getRedstoneMode();
                    case 3 -> be.getTargetFilterIndex();
                    case 4 -> be.getCandidateCount();
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 5; }
        }, be.getBlockPos());
    }

    private EnergyColumnMenu(int id, Inventory playerInv, ItemStackHandler inv, ContainerData data, BlockPos pos) {
        super(ModMenus.ENERGY_COLUMN_MENU.get(), id);
        this.pos = pos;
        this.data = data;

        // Slot 0: Charge Canister, Slot 1: Discharge Canister
        for (int s = 0; s < 2; s++) {
            this.addSlot(new SlotItemHandler(inv, s, 62, 22 + s * 28) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof PowerCanisterItem;
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 142));
        }
        this.addDataSlots(data);
    }

    public BlockPos getPos() { return pos; }
    public int getEnergy() { return (data.get(0) << 16) | (data.get(1) & 0xFFFF); }
    public int getRedstoneMode() { return data.get(2); }
    public int getTargetFilterIndex() { return data.get(3); }
    public int getCandidateCount() { return data.get(4); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack copy = slot.getItem();
        ItemStack orig = copy.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(copy, 2, 38, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(copy, 0, 2, false)) return ItemStack.EMPTY;
        }
        if (copy.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return orig;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getCenter()) <= 64.0;
    }
}
