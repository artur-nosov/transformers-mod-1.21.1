package com.craft.transformers.energy;

import com.craft.transformers.cloudtrap.CloudtrapController;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.transformer.TransformerArmorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 2-block-tall Energy Column: high-capacity 64,000 EmB Energon battery that receives
 * wireless beams from Transmitters/Relays/Condensers and wirelessly powers nearby Ground Bridges!
 */
public class EnergyColumnBlockEntity extends BlockEntity implements IEnergonReceiver, IEnergonTransmitter, MenuProvider {
    public static final int MAX_ENERGY = 64000;
    public static final int OUTPUT_RATE = 200;
    public static final int RANGE = 16;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int energy = 0;
    private int redstoneMode = 0; // 0 = Always, 1 = Redstone High, 2 = Redstone Low
    private int targetFilterIndex = -1; // -1 = Auto (all), >= 0 = single target index
    private int candidateCount = 0;
    private final List<BlockPos> activeTargets = new ArrayList<>();
    private int scanCooldown = 0;
    private int overchargePulseTick = 0;

    public EnergyColumnBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_COLUMN.get(), pos, state);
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
        if (level.isClientSide) return;

        // Handle PowerCanister charge (slot 0) & discharge (slot 1)
        ItemStack chargeSlot = inventory.getStackInSlot(0);
        if (chargeSlot.getItem() instanceof PowerCanisterItem pci && energy > 0) {
            int stored = PowerCanisterItem.getStored(chargeSlot);
            int space = pci.getCapacity() - stored;
            if (space > 0) {
                int move = Math.min(250, Math.min(energy, space));
                PowerCanisterItem.setStored(chargeSlot, stored + move);
                energy -= move;
                setChanged();
            }
        }
        ItemStack drainSlot = inventory.getStackInSlot(1);
        if (drainSlot.getItem() instanceof PowerCanisterItem && energy < MAX_ENERGY) {
            int stored = PowerCanisterItem.getStored(drainSlot);
            if (stored > 0) {
                int move = Math.min(250, Math.min(stored, MAX_ENERGY - energy));
                PowerCanisterItem.setStored(drainSlot, stored - move);
                energy += move;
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
            List<BlockPos> found = scanGroundBridgeTargets(level, pos);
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

        boolean hadEnergy = energy > 0;
        if (canTransmit && energy > 0 && !activeTargets.isEmpty()) {
            for (BlockPos t : activeTargets) {
                BlockEntity be = level.getBlockEntity(t);
                if (be instanceof IEnergonReceiver recv && recv.canReceiveEnergon()) {
                    int sent = recv.receiveEnergon(Math.min(energy, OUTPUT_RATE), false);
                    energy -= sent;
                    if (sent > 0) setChanged();
                    if (energy <= 0) break;
                }
            }
        }

        if (canTransmit && energy > 0 && ++overchargePulseTick >= 10) {
            overchargePulseTick = 0;
            List<ServerPlayer> nearby = level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(RANGE));
            Vec3 center = Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0);
            for (ServerPlayer sp : nearby) {
                if (sp.distanceToSqr(center) > (double) RANGE * RANGE) continue;
                if (TransformerArmorItem.getFullSetType(sp) == null) continue;

                // Wireless Power Canister top-up
                ItemStack canisterToCharge = ItemStack.EMPTY;
                for (ItemStack st : sp.getInventory().items) {
                    if (st.getItem() instanceof PowerCanisterItem pci && PowerCanisterItem.getStored(st) < pci.getCapacity()) {
                        canisterToCharge = st;
                        break;
                    }
                }
                if (canisterToCharge.isEmpty()) {
                    ItemStack offhand = sp.getOffhandItem();
                    if (offhand.getItem() instanceof PowerCanisterItem pci && PowerCanisterItem.getStored(offhand) < pci.getCapacity()) {
                        canisterToCharge = offhand;
                    }
                }
                if (!canisterToCharge.isEmpty() && energy > 0) {
                    PowerCanisterItem pci = (PowerCanisterItem) canisterToCharge.getItem();
                    int stored = PowerCanisterItem.getStored(canisterToCharge);
                    int move = Math.min(100, Math.min(energy, pci.getCapacity() - stored));
                    if (move > 0) {
                        PowerCanisterItem.setStored(canisterToCharge, stored + move);
                        energy -= move;
                    }
                }

                // Wireless Armor Repair
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack armor = sp.getItemBySlot(slot);
                    if (armor.getItem() instanceof TransformerArmorItem && armor.isDamaged() && energy >= 15) {
                        armor.setDamageValue(armor.getDamageValue() - 1);
                        energy -= 15;
                    }
                }

                // Overcharge Upkeep
                energy -= Math.min(energy, 5);
                CloudtrapController.applyOverchargePulse(sp, 30, TFPlayerData.OVERCHARGE_COLUMN);
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sp.getX(), sp.getY() + 1.0, sp.getZ(), 3, 0.4, 0.5, 0.4, 0.05);
                }
                setChanged();
                if (energy <= 0) break;
            }
        }

        if (hadEnergy != (energy > 0) || syncNeeded) {
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private List<BlockPos> scanGroundBridgeTargets(Level level, BlockPos origin) {
        List<BlockPos> targets = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int rSq = RANGE * RANGE;
        for (int dy = -8; dy <= 8; dy++) {
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    if (dx * dx + dy * dy + dz * dz > rSq) continue;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) continue;
                    BlockEntity targetBe = level.getBlockEntity(cursor);
                    if (targetBe instanceof GroundBridgeControlPanelBlockEntity
                            || targetBe instanceof EnergyPortBlockEntity
                            || targetBe instanceof com.craft.transformers.workshop.AlloyCrucibleBlockEntity) {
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

    public int extractEnergon(int maxExtract) {
        int taken = Math.min(Math.max(0, maxExtract), energy);
        if (taken > 0) {
            energy -= taken;
            setChanged();
            if (energy == 0 && level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
            }
        }
        return taken;
    }

    @Override
    public int getEnergonStored() { return energy; }

    @Override
    public int getMaxEnergonStored() { return MAX_ENERGY; }

    @Override
    public Vec3 getEnergyInputOffset() { return new Vec3(0.0, 1.45, 0.0); }

    @Override
    public Vec3 getEnergyOutputOffset(float partialTick) { return new Vec3(0.0, 1.45, 0.0); }

    @Override
    public List<BlockPos> getActiveBeamTargets() { return activeTargets; }

    @Override
    public boolean isTransmittingBeams() { return energy > 0 && !activeTargets.isEmpty(); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", inventory.serializeNBT(registries));
        tag.putInt("Energy", energy);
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
        return Component.translatable("block.transformers.energy_column");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new EnergyColumnMenu(id, playerInv, this);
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
