package com.craft.transformers.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Implemented by wireless Energon beam emitters (Energon Transmitter, Energy Relay Tower,
 * Energy Column, Isotopic Condenser).
 */
public interface IEnergonTransmitter {
    List<BlockPos> getActiveBeamTargets();

    boolean isTransmittingBeams();

    /**
     * Offset from block center (x+0.5, y+0.5, z+0.5) where outgoing Energon beams originate.
     */
    Vec3 getEnergyOutputOffset(float partialTick);
}
