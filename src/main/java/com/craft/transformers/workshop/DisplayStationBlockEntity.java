package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;

public class DisplayStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final ItemStackHandler inventory = new ItemStackHandler(5) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == 4 ? 16 : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private boolean vehiclePreview = false;

    // Client-side smooth transform animation between Robot (0.0) and T-50 Jet (1.0)
    public float previewProgress = 0.0F;
    public float prevPreviewProgress = 0.0F;
    public int animTicks = 0;

    public DisplayStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISPLAY_STATION.get(), pos, state);
    }

    public static int slotIndexFor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            case FEET -> 3;
            default -> -1;
        };
    }

    public void clientTick() {
        animTicks++;
        prevPreviewProgress = previewProgress;
        float target = (vehiclePreview && hasFullArmorSet()) ? 1.0F : 0.0F;
        if (previewProgress < target) {
            previewProgress = Math.min(target, previewProgress + 0.08F);
        } else if (previewProgress > target) {
            previewProgress = Math.max(target, previewProgress - 0.08F);
        }
    }

    @Nullable
    public TransformerType getFullSetType() {
        TransformerType first = TransformerArmorItem.getPieceType(inventory.getStackInSlot(0));
        if (first == null) return null;
        for (int i = 1; i < 4; i++) {
            if (TransformerArmorItem.getPieceType(inventory.getStackInSlot(i)) != first) {
                return null;
            }
        }
        return first;
    }

    public boolean hasFullArmorSet() {
        return getFullSetType() != null;
    }

    public boolean hasAnyArmor() {
        for (int i = 0; i < 4; i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public boolean isVehiclePreview() {
        return vehiclePreview;
    }

    public void setVehiclePreview(boolean vehiclePreview) {
        this.vehiclePreview = vehiclePreview;
        syncToClients();
    }

    public void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Armor", inventory.serializeNBT(registries));
        tag.putBoolean("VehiclePreview", vehiclePreview);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Armor")) {
            inventory.deserializeNBT(registries, tag.getCompound("Armor"));
            if (inventory.getSlots() < 5) {
                ItemStack[] old = new ItemStack[inventory.getSlots()];
                for (int i = 0; i < old.length; i++) old[i] = inventory.getStackInSlot(i);
                inventory.setSize(5);
                for (int i = 0; i < old.length; i++) inventory.setStackInSlot(i, old[i]);
            }
        }
        vehiclePreview = tag.getBoolean("VehiclePreview");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.transformers.display_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new DisplayStationMenu(id, playerInv, this);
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
