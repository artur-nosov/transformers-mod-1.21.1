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

public class EnergonTankMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;

    public EnergonTankMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, new ItemStackHandler(2), new SimpleContainerData(2), buf.readBlockPos());
    }

    public EnergonTankMenu(int id, Inventory playerInv, EnergonFluidTankBlockEntity be) {
        this(id, playerInv, be.getInventory(), new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> be.getBlueMb();
                    case 1 -> be.getRedMb();
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 2; }
        }, be.getBlockPos());
    }

    private EnergonTankMenu(int id, Inventory playerInv, ItemStackHandler inv, ContainerData data, BlockPos pos) {
        super(ModMenus.ENERGON_TANK_MENU.get(), id);
        this.pos = pos;
        this.data = data;

        // Slot 0: Drain Canister -> Tank; Slot 1: Fill Canister <- Tank
        for (int s = 0; s < 2; s++) {
            this.addSlot(new SlotItemHandler(inv, s, 44, 21 + s * 30) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof EnergonFuelCanisterItem;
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

    public int getBlueMb() { return data.get(0); }
    public int getRedMb() { return data.get(1); }
    public int getTotalMb() { return getBlueMb() + getRedMb(); }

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
