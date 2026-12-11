package com.craft.transformers.energy;

import net.minecraft.world.phys.Vec3;

/**
 * Implemented by machines that can receive wireless Energon (EmB) beams
 * (Ground Bridge Control Panel, Energy Relay Tower, Energy Column, etc.).
 */
public interface IEnergonReceiver {
    int receiveEnergon(int maxReceive, boolean simulate);

    int getEnergonStored();

    int getMaxEnergonStored();

    default boolean canReceiveEnergon() {
        return getEnergonStored() < getMaxEnergonStored();
    }

    /**
     * Offset from the center of the block (x+0.5, y+0.5, z+0.5) where incoming Energon beams attach.
     */
    default Vec3 getEnergyInputOffset() {
        return Vec3.ZERO;
    }
}
