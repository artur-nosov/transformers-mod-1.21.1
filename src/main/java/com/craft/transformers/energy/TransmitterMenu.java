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

public class TransmitterMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;
    @Nullable
    private final EnergonTransmitterBlockEntity serverBe;

    public TransmitterMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, null, new SimpleContainer(1), new SimpleContainerData(4), buf.readBlockPos());
    }

    public TransmitterMenu(int id, Inventory playerInv, EnergonTransmitterBlockEntity be) {
        this(id, playerInv, be, be.getInventory(), new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> be.getEnergy();
                    case 1 -> be.getBlueMb();
                    case 2 -> be.getRedMb();
                    case 3 -> be.getActiveBeamTargets().size();
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 4; }
        }, be.getBlockPos());
    }

    private TransmitterMenu(int id, Inventory playerInv, @Nullable EnergonTransmitterBlockEntity be, Container inv, ContainerData data, BlockPos pos) {
        super(ModMenus.TRANSMITTER_MENU.get(), id);
        this.serverBe = be;
        this.data = data;
        this.pos = pos;

        this.addSlot(new Slot(inv, 0, 26, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (stack.getItem() instanceof EnergonFuelCanisterItem) return true;
                int[] y = EnergonProcessorBlockEntity.getCrystalFluidYield(stack);
                return y[0] + y[1] > 0;
            }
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

    public int getEnergy() { return data.get(0); }
    public int getBlueMb() { return data.get(1); }
    public int getRedMb() { return data.get(2); }
    public int getTotalMb() { return data.get(1) + data.get(2); }
    public int getLinkedCount() { return data.get(3); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            result = raw.copy();
            if (index == 0) {
                if (!this.moveItemStackTo(raw, 1, this.slots.size(), true)) return ItemStack.EMPTY;
            } else {
                if (!this.moveItemStackTo(raw, 0, 1, false)) return ItemStack.EMPTY;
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
