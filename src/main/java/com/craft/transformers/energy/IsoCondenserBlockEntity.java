package com.craft.transformers.energy;

import com.craft.transformers.groundbridge.EnergonCrystalBlock;
import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Isotopic Condenser: passive renewable Energon generator (4 EmB/t base, +4 EmB/t for each
 * adjacent Energon Crystal block!) that wirelessly beams power to Relays, Columns, and Ground Bridges.
 */
public class IsoCondenserBlockEntity extends BlockEntity implements IEnergonTransmitter, MenuProvider {
    public static final int MAX_ENERGY = 8000;
    public static final int RANGE = 14;

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int energy = 0;
    private int genRate = 4;
    private int redstoneMode = 0; // 0 = Always, 1 = Redstone High, 2 = Redstone Low
    private int targetFilterIndex = -1;
    private int candidateCount = 0;
    private final List<BlockPos> activeTargets = new ArrayList<>();
    private int scanCooldown = 0;
    public int animationTicks = 0;

    public IsoCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ISO_CONDENSER.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    public int getRedstoneMode() { return redstoneMode; }
    public int getTargetFilterIndex() { return targetFilterIndex; }
    public int getCandidateCount() { return candidateCount; }

    public void cycleRedstoneMode() {
        redstoneMode = (redstoneMode + 1) % 3;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void cycleTargetFilter() {
        if (candidateCount <= 0) {
            targetFilterIndex = -1;
        } else {
            targetFilterIndex++;
            if (targetFilterIndex >= candidateCount) {
                targetFilterIndex = -1;
            }
        }
        scanCooldown = 0;
        setChanged();
    }

    public void tick(Level level, BlockPos pos) {
        animationTicks++;
        if (level.isClientSide) return;

        // Charge PowerCanister in slot 0
        ItemStack chargeSlot = inventory.getStackInSlot(0);
        if (chargeSlot.getItem() instanceof PowerCanisterItem pci && energy > 0) {
            int stored = PowerCanisterItem.getStored(chargeSlot);
            int space = pci.getCapacity() - stored;
            if (space > 0) {
                int move = Math.min(80, Math.min(energy, space));
                PowerCanisterItem.setStored(chargeSlot, stored + move);
                energy -= move;
                setChanged();
            }
        }

        boolean canTransmit = switch (redstoneMode) {
            case 1 -> level.hasNeighborSignal(pos);
            case 2 -> !level.hasNeighborSignal(pos);
            default -> true;
        };

        boolean syncNeeded = false;
        if (--scanCooldown <= 0) {
            scanCooldown = 25;
            int adjacentCrystals = 0;
            for (Direction d : Direction.values()) {
                if (level.getBlockState(pos.relative(d)).getBlock() instanceof EnergonCrystalBlock) {
                    adjacentCrystals++;
                }
            }
            genRate = 4 + adjacentCrystals * 4;

            List<BlockPos> found = EnergonTransmitterBlockEntity.findReceivers(level, pos, RANGE, energy);
            candidateCount = found.size();
            if (targetFilterIndex >= candidateCount) targetFilterIndex = -1;
            List<BlockPos> chosen = !canTransmit ? List.of() :
                    (targetFilterIndex >= 0 && targetFilterIndex < found.size()
                            ? List.of(found.get(targetFilterIndex))
                            : found);
            if (!chosen.equals(activeTargets)) {
                activeTargets.clear();
                activeTargets.addAll(chosen);
                syncNeeded = true;
            }
        }

        if (energy < MAX_ENERGY) {
            energy = Math.min(MAX_ENERGY, energy + genRate);
            setChanged();
        }

        if (canTransmit && energy > 0 && !activeTargets.isEmpty()) {
            int share = Math.max(1, Math.min(energy, 60) / activeTargets.size());
            for (BlockPos t : activeTargets) {
                BlockEntity be = level.getBlockEntity(t);
                if (be instanceof IEnergonReceiver recv && recv.canReceiveEnergon()) {
                    int sent = recv.receiveEnergon(Math.min(energy, share), false);
                    energy -= sent;
                    if (energy <= 0) break;
                }
            }
        }

        if (syncNeeded) {
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public int getEnergy() { return energy; }
    public int getCurrentGenerationRate() { return genRate; }

    @Override
    public List<BlockPos> getActiveBeamTargets() { return activeTargets; }

    @Override
    public boolean isTransmittingBeams() { return energy > 0 && !activeTargets.isEmpty(); }

    @Override
    public Vec3 getEnergyOutputOffset(float partialTick) { return new Vec3(0.0, 0.75, 0.0); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", inventory.serializeNBT(registries));
        tag.putInt("Energy", energy);
        tag.putInt("GenRate", genRate);
        tag.putInt("RedstoneMode", redstoneMode);
        tag.putInt("TargetFilter", targetFilterIndex);
        ListTag targetsTag = new ListTag();
        for (BlockPos p : activeTargets) targetsTag.add(LongTag.valueOf(p.asLong()));
        tag.put("BeamTargets", targetsTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) inventory.deserializeNBT(registries, tag.getCompound("Items"));
        energy = tag.getInt("Energy");
        genRate = Math.max(4, tag.getInt("GenRate"));
        redstoneMode = tag.getInt("RedstoneMode");
        targetFilterIndex = tag.contains("TargetFilter") ? tag.getInt("TargetFilter") : -1;
        activeTargets.clear();
        ListTag targetsTag = tag.getList("BeamTargets", Tag.TAG_LONG);
        for (int i = 0; i < targetsTag.size(); i++) {
            activeTargets.add(BlockPos.of(((LongTag) targetsTag.get(i)).getAsLong()));
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.transformers.isotopic_condenser");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new IsoCondenserMenu(id, playerInv, this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
