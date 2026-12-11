package com.craft.transformers.energy;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Bidirectional EmB <-> Forge Energy (FE/RF) bridge block (1 EmB = 4 FE).
 * Receives wireless Energon beams and exports FE to adjacent tech blocks,
 * or accepts FE into its EmB buffer.
 */
public class EnergyPortBlockEntity extends BlockEntity implements IEnergonReceiver {
    public static final int MAX_EMB = 10_000;
    public static final int FE_PER_EMB = 4;

    private int energon = 0;

    private final IEnergyStorage forgeEnergy = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int maxEmb = Math.min(MAX_EMB - energon, toReceive / FE_PER_EMB);
            if (maxEmb <= 0) return 0;
            if (!simulate) {
                energon += maxEmb;
                setChanged();
            }
            return maxEmb * FE_PER_EMB;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            int maxEmb = Math.min(energon, toExtract / FE_PER_EMB);
            if (maxEmb <= 0) return 0;
            if (!simulate) {
                energon -= maxEmb;
                setChanged();
            }
            return maxEmb * FE_PER_EMB;
        }

        @Override
        public int getEnergyStored() {
            return energon * FE_PER_EMB;
        }

        @Override
        public int getMaxEnergyStored() {
            return MAX_EMB * FE_PER_EMB;
        }

        @Override
        public boolean canExtract() { return true; }

        @Override
        public boolean canReceive() { return true; }
    };

    public EnergyPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_PORT.get(), pos, state);
    }

    public IEnergyStorage getForgeEnergyStorage() {
        return forgeEnergy;
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        boolean active = energon > 0;
        if (state.getValue(EnergyPortBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(EnergyPortBlock.ACTIVE, active), Block.UPDATE_ALL);
        }

        if (energon <= 0) return;

        for (Direction dir : Direction.values()) {
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(dir), dir.getOpposite());
            if (target != null && target.canReceive()) {
                int offerFe = Math.min(400, energon * FE_PER_EMB);
                int acceptedFe = target.receiveEnergy(offerFe, false);
                if (acceptedFe > 0) {
                    int embUsed = Math.max(1, acceptedFe / FE_PER_EMB);
                    energon = Math.max(0, energon - embUsed);
                    setChanged();
                    if (energon <= 0) break;
                }
            }
        }
    }

    @Override
    public int receiveEnergon(int maxReceive, boolean simulate) {
        int accept = Math.min(Math.max(0, maxReceive), MAX_EMB - energon);
        if (!simulate && accept > 0) {
            energon += accept;
            setChanged();
        }
        return accept;
    }

    @Override
    public int getEnergonStored() { return energon; }

    @Override
    public int getMaxEnergonStored() { return MAX_EMB; }

    @Override
    public Vec3 getEnergyInputOffset() { return new Vec3(0.0, 0.25, 0.0); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energon", energon);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energon = tag.getInt("Energon");
    }
}
