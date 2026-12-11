package com.craft.transformers.energy;

import com.craft.transformers.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public class EnergonProcessorMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;
    @Nullable
    private final EnergonProcessorBlockEntity serverBe;

    public EnergonProcessorMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, null, new SimpleContainer(EnergonProcessorBlockEntity.CONTAINER_SIZE), new SimpleContainerData(6), buf.readBlockPos());
    }

    public EnergonProcessorMenu(int id, Inventory playerInv, EnergonProcessorBlockEntity be) {
        this(id, playerInv, be, be.getInventory(), new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> be.getBlueMb();
                    case 1 -> be.getRedMb();
                    case 2 -> be.getBurnTime();
                    case 3 -> be.getPowerTime();
                    case 4 -> be.getMaxPowerTime();
                    case 5 -> be.getFillTime();
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 6; }
        }, be.getBlockPos());
    }

    private EnergonProcessorMenu(int id, Inventory playerInv, @Nullable EnergonProcessorBlockEntity be, Container inv, ContainerData data, BlockPos pos) {
        super(ModMenus.ENERGON_PROCESSOR_MENU.get(), id);
        this.serverBe = be;
        this.data = data;
        this.pos = pos;

        // Slot 0: Power Fuel (bottom-left)
        this.addSlot(new Slot(inv, EnergonProcessorBlockEntity.SLOT_POWER, 24, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EnergonProcessorBlockEntity.getPowerSourceTicks(stack) > 0;
            }
        });
        // Slot 1: Crystal Input (top-left)
        this.addSlot(new Slot(inv, EnergonProcessorBlockEntity.SLOT_CRYSTAL, 24, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                int[] y = EnergonProcessorBlockEntity.getCrystalFluidYield(stack);
                return y[0] + y[1] > 0;
            }
        });
        // Slot 2: Fuel Canister Output (right)
        this.addSlot(new Slot(inv, EnergonProcessorBlockEntity.SLOT_CANISTER, 134, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof EnergonFuelCanisterItem c && !c.isCreative();
            }
            @Override public int getMaxStackSize() { return 1; }
        });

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
    public int getTotalMb() { return data.get(0) + data.get(1); }
    public int getBurnTime() { return data.get(2); }
    public int getPowerTime() { return data.get(3); }
    public int getMaxPowerTime() { return Math.max(1, data.get(4)); }
    public int getFillTime() { return data.get(5); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            result = raw.copy();
            if (index < 3) {
                if (!this.moveItemStackTo(raw, 3, this.slots.size(), true)) return ItemStack.EMPTY;
            } else {
                int[] y = EnergonProcessorBlockEntity.getCrystalFluidYield(raw);
                if (y[0] + y[1] > 0) {
                    if (!this.moveItemStackTo(raw, 1, 2, false)) return ItemStack.EMPTY;
                } else if (EnergonProcessorBlockEntity.getPowerSourceTicks(raw) > 0) {
                    if (!this.moveItemStackTo(raw, 0, 1, false)) return ItemStack.EMPTY;
                } else if (raw.getItem() instanceof EnergonFuelCanisterItem) {
                    if (!this.moveItemStackTo(raw, 2, 3, false)) return ItemStack.EMPTY;
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (raw.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        if (serverBe != null && serverBe.isRemoved()) return false;
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
