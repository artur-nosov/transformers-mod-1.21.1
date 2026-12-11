package com.craft.transformers.energy;

import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 3-block-tall Energon Transmitter tower: converts liquid Energon (from Fuel Canisters,
 * adjacent Energon Processors, or direct crystals) into EmB energy and beams it wirelessly
 * via glowing cyan Energon lasers to Ground Bridge Control Panels, Relay Towers, and Energy Columns!
 */
public class EnergonTransmitterBlockEntity extends BlockEntity implements IEnergonTransmitter, MenuProvider {
    public static final int MAX_ENERGY = 16000;
    public static final int FLUID_CAPACITY = 6000;
    public static final int TRANSMISSION_RATE = 350;
    public static final int RANGE = 20;

    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            EnergonTransmitterBlockEntity.this.setChanged();
        }
    };

    private int energy = 0;
    private int blueMb = 0;
    private int redMb = 0;
    private final List<BlockPos> activeTargets = new ArrayList<>();
    private int scanCooldown = 0;
    public int animationTicks = 0;

    public EnergonTransmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGON_TRANSMITTER.get(), pos, state);
    }

    public void tick(Level level, BlockPos pos) {
        animationTicks++;
        if (level.isClientSide) return;

        boolean syncNeeded = false;

        // 1. Drain Fuel Canister or consume direct Energon crystal in slot 0
        ItemStack input = inventory.getItem(0);
        if (!input.isEmpty()) {
            if (input.getItem() instanceof EnergonFuelCanisterItem canisterItem) {
                EnergonFluidData fluid = EnergonFuelCanisterItem.getFluid(input);
                if (!fluid.isEmpty() && getFreeFluidSpace() > 0) {
                    int move = Math.min(100, Math.min(fluid.totalMb(), getFreeFluidSpace()));
                    if (canisterItem.isCreative()) {
                        blueMb += move;
                    } else {
                        int moveRed = Math.round((float) move * fluid.redMb() / fluid.totalMb());
                        int moveBlue = move - moveRed;
                        blueMb += Math.min(moveBlue, fluid.blueMb());
                        redMb += Math.min(moveRed, fluid.redMb());
                        EnergonFuelCanisterItem.setFluid(input, fluid.withDrained(move));
                    }
                    setChanged();
                }
            } else {
                int[] yield = EnergonProcessorBlockEntity.getCrystalFluidYield(input);
                int sum = yield[0] + yield[1];
                if (sum > 0 && sum <= getFreeFluidSpace()) {
                    blueMb += yield[0];
                    redMb += yield[1];
                    input.shrink(1);
                    inventory.setItem(0, input);
                    setChanged();
                }
            }
        }

        // 2. Convert liquid Energon into EmB Energy
        if (totalMb() > 0 && energy < MAX_ENERGY) {
            int burnMb = Math.min(12, totalMb());
            int burnRed = Math.round((float) burnMb * redMb / totalMb());
            int burnBlue = burnMb - burnRed;
            burnBlue = Math.min(burnBlue, blueMb);
            burnRed = Math.min(burnRed, redMb);
            int gain = burnBlue * 5 + burnRed * 10;
            if (gain > 0) {
                blueMb -= burnBlue;
                redMb -= burnRed;
                energy = Math.min(MAX_ENERGY, energy + gain);
                setChanged();
            }
        }

        // 3. Periodically scan for nearby wireless Energon receivers within RANGE
        if (--scanCooldown <= 0) {
            scanCooldown = 20;
            List<BlockPos> found = findReceivers(level, pos, RANGE);
            if (!found.equals(activeTargets)) {
                activeTargets.clear();
                activeTargets.addAll(found);
                syncNeeded = true;
            }
        }

        // 4. Transmit EmB energy wirelessly along beams
        boolean hadEnergy = energy > 0;
        if (energy > 0 && !activeTargets.isEmpty()) {
            List<IEnergonReceiver> valid = new ArrayList<>();
            for (BlockPos target : activeTargets) {
                BlockEntity be = level.getBlockEntity(target);
                if (be instanceof IEnergonReceiver recv && recv.canReceiveEnergon()) {
                    valid.add(recv);
                }
            }
            if (!valid.isEmpty()) {
                int perTarget = Math.max(1, Math.min(energy, TRANSMISSION_RATE) / valid.size());
                for (IEnergonReceiver recv : valid) {
                    int sent = recv.receiveEnergon(Math.min(energy, perTarget), false);
                    energy -= sent;
                    if (energy <= 0) break;
                }
                setChanged();
            }
        }

        if (hadEnergy != (energy > 0) || syncNeeded) {
            syncToClients();
        }
    }

    public static List<BlockPos> findReceivers(Level level, BlockPos origin, int radius) {
        return findReceivers(level, origin, radius, Integer.MAX_VALUE);
    }

    public static List<BlockPos> findReceivers(Level level, BlockPos origin, int radius, int sourceEnergy) {
        List<BlockPos> result = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int rSq = radius * radius;
        for (int dy = -10; dy <= 10; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (dx * dx + dy * dy + dz * dz > rSq) continue;
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(cursor)) continue;
                    BlockEntity be = level.getBlockEntity(cursor);
                    if (be instanceof IEnergonReceiver recv) {
                        if ((be instanceof RelayTowerBlockEntity || be instanceof RelayTorchBlockEntity)
                                && sourceEnergy != Integer.MAX_VALUE
                                && recv.getEnergonStored() + 40 >= sourceEnergy) {
                            continue;
                        }
                        result.add(cursor.immutable());
                        if (result.size() >= 6) return result;
                    }
                }
            }
        }
        return result;
    }

    public int getFreeFluidSpace() {
        return Math.max(0, FLUID_CAPACITY - totalMb());
    }

    public void addFluid(int addBlue, int addRed) {
        int free = getFreeFluidSpace();
        int b = Math.min(free, Math.max(0, addBlue));
        free -= b;
        int r = Math.min(free, Math.max(0, addRed));
        blueMb += b;
        redMb += r;
        setChanged();
    }

    public void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public List<BlockPos> getActiveBeamTargets() {
        return activeTargets;
    }

    @Override
    public boolean isTransmittingBeams() {
        return (energy > 0 || totalMb() > 0) && !activeTargets.isEmpty();
    }

    @Override
    public Vec3 getEnergyOutputOffset(float partialTick) {
        float f = animationTicks + partialTick;
        return new Vec3(0.0, 2.0 + (Mth.cos(f / 10.0F) * 2.0F + 2.0F) / 16.0, 0.0);
    }

    public SimpleContainer getInventory() { return inventory; }
    public int getEnergy() { return energy; }
    public int getBlueMb() { return blueMb; }
    public int getRedMb() { return redMb; }
    public int totalMb() { return blueMb + redMb; }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> list = NonNullList.create();
        ItemStack s = inventory.getItem(0);
        if (!s.isEmpty()) list.add(s);
        return list;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.transformers.energon_transmitter");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new TransmitterMenu(id, playerInv, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.putInt("BlueMb", blueMb);
        tag.putInt("RedMb", redMb);
        ListTag targetsTag = new ListTag();
        for (BlockPos p : activeTargets) {
            targetsTag.add(LongTag.valueOf(p.asLong()));
        }
        tag.put("BeamTargets", targetsTag);
        NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        items.set(0, inventory.getItem(0));
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = tag.getInt("Energy");
        blueMb = tag.getInt("BlueMb");
        redMb = tag.getInt("RedMb");
        activeTargets.clear();
        ListTag targetsTag = tag.getList("BeamTargets", Tag.TAG_LONG);
        for (int i = 0; i < targetsTag.size(); i++) {
            activeTargets.add(BlockPos.of(((LongTag) targetsTag.get(i)).getAsLong()));
        }
        NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        inventory.setItem(0, items.get(0));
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
