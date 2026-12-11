package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModMenus;
import com.craft.transformers.transformer.TransformerArmorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

public class DisplayStationMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;
    @Nullable
    private final DisplayStationBlockEntity serverBe;

    public DisplayStationMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, null, new ItemStackHandler(5), new SimpleContainerData(1), buf.readBlockPos());
    }

    public DisplayStationMenu(int id, Inventory playerInv, DisplayStationBlockEntity be) {
        this(id, playerInv, be, be.getInventory(), new ContainerData() {
            @Override
            public int get(int i) {
                return i == 0 ? (be.isVehiclePreview() ? 1 : 0) : 0;
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 1; }
        }, be.getBlockPos());
    }

    private DisplayStationMenu(int id, Inventory playerInv, @Nullable DisplayStationBlockEntity be, ItemStackHandler inv, ContainerData data, BlockPos pos) {
        super(ModMenus.DISPLAY_STATION_MENU.get(), id);
        this.serverBe = be;
        this.data = data;
        this.pos = pos;

        // Slots 0..3: Armor (HEAD, CHEST, LEGS, FEET)
        for (int i = 0; i < 4; i++) {
            EquipmentSlot eqSlot = DisplayStationBlockEntity.ARMOR_SLOTS[i];
            this.addSlot(new SlotItemHandler(inv, i, 12, 10 + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof TransformerArmorItem armor && armor.getEquipmentSlot() == eqSlot;
                }
            });
        }

        // Slot 4: Upgrade / Color Module (COLOR_COMPONENT or ARMOR_COMPONENT)
        this.addSlot(new SlotItemHandler(inv, 4, 44, 64) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.COLOR_COMPONENT.get()) || stack.is(ModItems.ARMOR_COMPONENT.get());
            }
        });

        // Player Inventory (27) + Hotbar (9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 150));
        }

        this.addDataSlots(data);
    }

    public BlockPos getPos() { return pos; }
    public boolean isVehiclePreview() { return data.get(0) != 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack copy = slot.getItem();
        ItemStack orig = copy.copy();

        if (index < 5) {
            if (!this.moveItemStackTo(copy, 5, 41, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(copy, 0, 5, false)) return ItemStack.EMPTY;
        }

        if (copy.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();

        if (serverBe != null) serverBe.syncToClients();
        return orig;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getCenter()) <= 64.0;
    }
}
