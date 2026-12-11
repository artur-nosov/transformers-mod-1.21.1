package com.craft.transformers.energy;

import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Energon Processor (Extractor): melts Energon Crystals, Shards, and Cubes into liquid Energon (mB),
 * fills Fuel Canisters, and automatically pumps liquid Energon into adjacent Energon Transmitters!
 */
public class EnergonProcessorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_POWER = 0;
    public static final int SLOT_CRYSTAL = 1;
    public static final int SLOT_CANISTER = 2;
    public static final int CONTAINER_SIZE = 3;
    public static final int MAX_PROCESS_TIME = 120; // 6 seconds per crystal
    public static final int MAX_FILL_TIME = 40;     // 2 seconds to fill canister
    public static final int TANK_CAPACITY = 2000;

    private final SimpleContainer inventory = new SimpleContainer(CONTAINER_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            EnergonProcessorBlockEntity.this.setChanged();
        }
    };

    private int blueMb = 0;
    private int redMb = 0;
    private int burnTime = 0;
    private int powerTime = 0;
    private int maxPowerTime = 1;
    private int fillTime = 0;

    // Client-side 3D crusher spin animation
    public float animTimer = 0.0F;
    public float prevAnimTimer = 0.0F;
    public int animBurnTicks = 0;

    public EnergonProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGON_PROCESSOR.get(), pos, state);
    }

    public void tick(Level level, BlockPos pos) {
        if (level.isClientSide) {
            prevAnimTimer = animTimer;
            if (burnTime > 0) {
                animBurnTicks++;
                animTimer = Math.min(1.0F, (animTimer + 0.015F) * 1.05F);
            } else {
                animBurnTicks = 0;
                animTimer *= 0.92F;
                if (animTimer < 0.005F) animTimer = 0.0F;
            }
            return;
        }

        boolean wasActive = burnTime > 0;
        boolean dirty = false;

        ItemStack powerStack = inventory.getItem(SLOT_POWER);
        ItemStack crystalStack = inventory.getItem(SLOT_CRYSTAL);
        ItemStack canisterStack = inventory.getItem(SLOT_CANISTER);

        if (powerTime > 0) {
            powerTime--;
            dirty = true;
        }

        boolean canProcess = canProcessCrystal(crystalStack);
        if (powerTime <= 0 && canProcess && !powerStack.isEmpty()) {
            int fuelVal = getPowerSourceTicks(powerStack);
            if (fuelVal > 0) {
                maxPowerTime = fuelVal;
                powerTime = fuelVal;
                powerStack.shrink(1);
                inventory.setItem(SLOT_POWER, powerStack);
                dirty = true;
            }
        }

        if (powerTime > 0 && canProcess) {
            burnTime++;
            dirty = true;
            if (burnTime >= MAX_PROCESS_TIME) {
                int[] yield = getCrystalFluidYield(crystalStack);
                blueMb += yield[0];
                redMb += yield[1];
                crystalStack.shrink(1);
                inventory.setItem(SLOT_CRYSTAL, crystalStack);
                burnTime = 0;
                syncToClients();
            }
        } else if (burnTime > 0) {
            burnTime = 0;
            dirty = true;
        }

        // Fill Fuel Canister in Slot 2
        if (totalMb() > 0 && canisterStack.getItem() instanceof EnergonFuelCanisterItem canisterItem && !canisterItem.isCreative()) {
            EnergonFluidData existing = EnergonFuelCanisterItem.getFluid(canisterStack);
            if (!existing.isFull()) {
                fillTime++;
                dirty = true;
                if (fillTime >= MAX_FILL_TIME) {
                    int space = existing.capacity() - existing.totalMb();
                    int toMove = Math.min(space, totalMb());
                    int[] drained = drainMixed(toMove);
                    EnergonFuelCanisterItem.setFluid(canisterStack, existing.withAdded(drained[0], drained[1]));
                    fillTime = 0;
                    syncToClients();
                }
            } else {
                fillTime = 0;
            }
        } else {
            fillTime = 0;
        }

        // Auto-pump liquid Energon into adjacent Energon Transmitters or Energon Fluid Tanks!
        if (totalMb() > 0 && level.getGameTime() % 5L == 0L) {
            for (Direction dir : Direction.values()) {
                BlockEntity adj = level.getBlockEntity(pos.relative(dir));
                if (adj instanceof EnergonTransmitterBlockEntity transmitter) {
                    int free = transmitter.getFreeFluidSpace();
                    if (free > 0) {
                        int[] moved = drainMixed(Math.min(50, free));
                        transmitter.addFluid(moved[0], moved[1]);
                        dirty = true;
                        break;
                    }
                } else if (adj instanceof EnergonFluidTankBlockEntity tank) {
                    int free = tank.getFreeSpace();
                    if (free > 0) {
                        int[] moved = drainMixed(Math.min(100, free));
                        tank.addFluid(moved[0], moved[1]);
                        dirty = true;
                        break;
                    }
                }
            }
        }

        if (wasActive != (burnTime > 0)) {
            syncToClients();
        }
        if (dirty) {
            setChanged();
        }
    }

    private int[] drainMixed(int amount) {
        int total = totalMb();
        if (total <= 0 || amount <= 0) return new int[]{0, 0};
        int actual = Math.min(total, amount);
        int takeRed = Math.round((float) actual * redMb / total);
        int takeBlue = actual - takeRed;
        if (takeBlue > blueMb) {
            takeRed += (takeBlue - blueMb);
            takeBlue = blueMb;
        }
        if (takeRed > redMb) {
            takeBlue += (takeRed - redMb);
            takeRed = redMb;
        }
        blueMb = Math.max(0, blueMb - takeBlue);
        redMb = Math.max(0, redMb - takeRed);
        return new int[]{takeBlue, takeRed};
    }

    public boolean canProcessCrystal(ItemStack stack) {
        if (stack.isEmpty()) return false;
        int[] yield = getCrystalFluidYield(stack);
        int sum = yield[0] + yield[1];
        return sum > 0 && (totalMb() + sum) <= TANK_CAPACITY;
    }

    /**
     * Returns {blueMb, redMb} yield for valid Energon crystal/shard/cube items.
     */
    public static int[] getCrystalFluidYield(ItemStack stack) {
        if (stack.is(ModItems.ENERGON_CRYSTAL_SHARD.get())) return new int[]{100, 0};
        if (stack.is(ModBlocks.ENERGON_CRYSTAL.get().asItem())) return new int[]{400, 0};
        if (stack.is(ModBlocks.ENERGON_CUBE.get().asItem())) return new int[]{900, 0};
        if (stack.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) return new int[]{0, 100};
        if (stack.is(ModBlocks.RED_ENERGON_CRYSTAL.get().asItem())) return new int[]{0, 400};
        if (stack.is(ModBlocks.RED_ENERGON_CUBE.get().asItem())) return new int[]{0, 900};
        return new int[]{0, 0};
    }

    public static int getPowerSourceTicks(ItemStack stack) {
        if (stack.is(Items.REDSTONE)) return 300;
        if (stack.is(Items.REDSTONE_BLOCK)) return 2700;
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) return 600;
        if (stack.is(Items.BLAZE_POWDER)) return 900;
        if (stack.is(Items.BLAZE_ROD)) return 1800;
        if (stack.is(ModItems.ENERGON_DUST.get())) return 500;
        return 0;
    }

    public void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public SimpleContainer getInventory() { return inventory; }
    public int getBlueMb() { return blueMb; }
    public int getRedMb() { return redMb; }
    public int totalMb() { return blueMb + redMb; }
    public int getBurnTime() { return burnTime; }
    public int getPowerTime() { return powerTime; }
    public int getMaxPowerTime() { return Math.max(1, maxPowerTime); }
    public int getFillTime() { return fillTime; }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> list = NonNullList.create();
        for (int i = 0; i < CONTAINER_SIZE; i++) {
            ItemStack s = inventory.getItem(i);
            if (!s.isEmpty()) list.add(s);
        }
        return list;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.transformers.energon_processor");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new EnergonProcessorMenu(id, playerInv, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("BlueMb", blueMb);
        tag.putInt("RedMb", redMb);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("PowerTime", powerTime);
        tag.putInt("MaxPowerTime", maxPowerTime);
        tag.putInt("FillTime", fillTime);
        NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < CONTAINER_SIZE; i++) items.set(i, inventory.getItem(i));
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        blueMb = tag.getInt("BlueMb");
        redMb = tag.getInt("RedMb");
        burnTime = tag.getInt("BurnTime");
        powerTime = tag.getInt("PowerTime");
        maxPowerTime = Math.max(1, tag.getInt("MaxPowerTime"));
        fillTime = tag.getInt("FillTime");
        NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int i = 0; i < CONTAINER_SIZE; i++) inventory.setItem(i, items.get(i));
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
