package com.craft.transformers.energy;

import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 2-block-tall Energy Relay Tower: receives wireless Energon beams and forwards them
 * up to 16 blocks to Ground Bridge Control Panels, Energy Columns, or downstream Relay Towers.
 */
public class RelayTowerBlockEntity extends BlockEntity implements IEnergonReceiver, IEnergonTransmitter {
    public static final int MAX_ENERGY = 2000;
    public static final int TRANSMISSION_RATE = 150;
    public static final int RANGE = 16;

    private int energy = 0;
    private final List<BlockPos> activeTargets = new ArrayList<>();
    private int scanCooldown = 0;

    public RelayTowerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RELAY_TOWER.get(), pos, state);
    }

    public void tick(Level level, BlockPos pos) {
        if (level.isClientSide) return;

        boolean syncNeeded = false;
        if (--scanCooldown <= 0) {
            scanCooldown = 25;
            List<BlockPos> found = scanDownstreamTargets(level, pos);
            if (!found.equals(activeTargets)) {
                activeTargets.clear();
                activeTargets.addAll(found);
                syncNeeded = true;
            }
        }

        boolean hadEnergy = energy > 0;
        if (energy > 0 && !activeTargets.isEmpty()) {
            List<IEnergonReceiver> valid = new ArrayList<>();
            for (BlockPos t : activeTargets) {
                BlockEntity be = level.getBlockEntity(t);
                if (be instanceof IEnergonReceiver recv && recv.canReceiveEnergon()) {
                    // Prevent ping-pong between two relays: only forward to relay with strictly less energy
                    if ((be instanceof RelayTowerBlockEntity || be instanceof RelayTorchBlockEntity)
                            && recv.getEnergonStored() + 40 >= energy) {
                        continue;
                    }
                    valid.add(recv);
                }
            }
            if (!valid.isEmpty()) {
                int share = Math.max(1, Math.min(energy, TRANSMISSION_RATE) / valid.size());
                for (IEnergonReceiver recv : valid) {
                    int sent = recv.receiveEnergon(Math.min(energy, share), false);
                    energy -= sent;
                    if (energy <= 0) break;
                }
                setChanged();
            }
        }

        if (hadEnergy != (energy > 0) || syncNeeded) {
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private List<BlockPos> scanDownstreamTargets(Level level, BlockPos origin) {
        List<BlockPos> targets = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int rSq = RANGE * RANGE;
        for (int dy = -8; dy <= 8; dy++) {
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (dx * dx + dy * dy + dz * dz > rSq) continue;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) continue;
                    BlockEntity be = level.getBlockEntity(cursor);
                    if (be instanceof IEnergonReceiver recv) {
                        if ((be instanceof RelayTowerBlockEntity || be instanceof RelayTorchBlockEntity)
                                && recv.getEnergonStored() >= energy) {
                            continue;
                        }
                        targets.add(cursor.immutable());
                        if (targets.size() >= 4) return targets;
                    }
                }
            }
        }
        return targets;
    }

    @Override
    public int receiveEnergon(int maxReceive, boolean simulate) {
        int accepted = Math.min(Math.max(0, maxReceive), MAX_ENERGY - energy);
        if (!simulate && accepted > 0) {
            boolean wasEmpty = energy == 0;
            energy += accepted;
            setChanged();
            if (wasEmpty && level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
            }
        }
        return accepted;
    }

    @Override
    public int getEnergonStored() { return energy; }

    @Override
    public int getMaxEnergonStored() { return MAX_ENERGY; }

    @Override
    public Vec3 getEnergyInputOffset() { return new Vec3(0.0, 1.35, 0.0); }

    @Override
    public Vec3 getEnergyOutputOffset(float partialTick) { return new Vec3(0.0, 1.35, 0.0); }

    @Override
    public List<BlockPos> getActiveBeamTargets() { return activeTargets; }

    @Override
    public boolean isTransmittingBeams() { return energy > 0 && !activeTargets.isEmpty(); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        ListTag targetsTag = new ListTag();
        for (BlockPos p : activeTargets) targetsTag.add(LongTag.valueOf(p.asLong()));
        tag.put("BeamTargets", targetsTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = tag.getInt("Energy");
        activeTargets.clear();
        ListTag targetsTag = tag.getList("BeamTargets", Tag.TAG_LONG);
        for (int i = 0; i < targetsTag.size(); i++) {
            activeTargets.add(BlockPos.of(((LongTag) targetsTag.get(i)).getAsLong()));
        }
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
