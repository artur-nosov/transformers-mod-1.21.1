package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import javax.annotation.Nullable;

public class AlloyCrucibleMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;
    @Nullable
    private final AlloyCrucibleBlockEntity serverBe;

    public AlloyCrucibleMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, null, new ItemStackHandler(AlloyCrucibleBlockEntity.INVENTORY_SIZE), new SimpleContainerData(5), buf.readBlockPos());
    }

    public AlloyCrucibleMenu(int id, Inventory playerInv, AlloyCrucibleBlockEntity be) {
        this(id, playerInv, be, be.getInventory(), new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> be.getEnergonStored();
                    case 1 -> be.getMaxEnergonStored();
                    case 2 -> be.getSmeltTime();
                    case 3 -> be.getSmeltTimeMax();
                    case 4 -> be.getMode().ordinal();
                    default -> 0;
                };
            }

            @Override
            public void set(int i, int value) {}

            @Override
            public int getCount() {
                return 5;
            }
        }, be.getBlockPos());
    }

    private AlloyCrucibleMenu(
            int id,
            Inventory playerInv,
            @Nullable AlloyCrucibleBlockEntity be,
            ItemStackHandler inv,
            ContainerData data,
            BlockPos pos
    ) {
        super(ModMenus.ALLOY_CRUCIBLE_MENU.get(), id);
        this.serverBe = be;
        this.data = data;
        this.pos = pos;

        // Slots 0..2: Three alloy/smelting input slots (vertical stack)
        for (int i = 0; i < 3; i++) {
            this.addSlot(new SlotItemHandler(inv, i, 73, 19 + i * 18));
        }

        // Slot 3: Output slot
        this.addSlot(new SlotItemHandler(inv, AlloyCrucibleBlockEntity.SLOT_OUTPUT, 119, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        // Slot 4: Energon charge slot (below Energy Bar)
        this.addSlot(new SlotItemHandler(inv, AlloyCrucibleBlockEntity.SLOT_CHARGE, 25, 55) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return AlloyCrucibleBlockEntity.getChargeItemValue(stack) > 0;
            }
        });

        // Player Inventory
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

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && serverBe != null) {
            serverBe.cycleMode();
            return true;
        }
        return false;
    }

    public int getEnergy() { return data.get(0); }
    public int getMaxEnergy() { return Math.max(1, data.get(1)); }
    public int getSmeltTime() { return data.get(2); }
    public int getSmeltTimeMax() { return Math.max(1, data.get(3)); }
    public AlloyCrucibleBlockEntity.SmeltingMode getMode() {
        AlloyCrucibleBlockEntity.SmeltingMode[] modes = AlloyCrucibleBlockEntity.SmeltingMode.values();
        return modes[Math.floorMod(data.get(4), modes.length)];
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            result = raw.copy();
            int machineSlots = AlloyCrucibleBlockEntity.INVENTORY_SIZE;

            if (index < machineSlots) {
                if (!this.moveItemStackTo(raw, machineSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (AlloyCrucibleBlockEntity.getChargeItemValue(raw) > 0) {
                    if (!this.moveItemStackTo(raw, 4, 5, false)
                            && !this.moveItemStackTo(raw, 0, 3, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(raw, 0, 3, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (raw.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return ContainerLevelAccess.create(player.level(), pos).evaluate(
                (level, p) -> level.getBlockState(p).is(ModBlocks.ALLOY_CRUCIBLE.get())
                        && player.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0,
                true
        );
    }
}
