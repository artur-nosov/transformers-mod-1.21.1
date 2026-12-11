package com.craft.transformers.workshop;

import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.energy.EnergonFuelCanisterItem;
import com.craft.transformers.energy.IEnergonReceiver;
import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Optional;

public class AlloyCrucibleBlockEntity extends BlockEntity implements IEnergonReceiver, MenuProvider {
    public static final int SLOT_OUTPUT = 3;
    public static final int SLOT_CHARGE = 4;
    public static final int INVENTORY_SIZE = 5;
    public static final int MAX_ENERGY = 32_000;
    public static final int ENERGY_PER_TICK = 2;
    public static final int VANILLA_SMELT_TIME = 150;

    public enum SmeltingMode {
        ALLOY, FURNACE, BOTH;

        public SmeltingMode next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private final ItemStackHandler inventory = new ItemStackHandler(INVENTORY_SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int energy = 0;
    private int smeltTime = 0;
    private int smeltTimeMax = VANILLA_SMELT_TIME;
    private SmeltingMode mode = SmeltingMode.BOTH;

    public AlloyCrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALLOY_CRUCIBLE.get(), pos, state);
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        boolean dirty = false;

        // Drain optional charge slot (slot 4: canisters or Energon dust/shards/crystals/cubes)
        if (energy < MAX_ENERGY) {
            int added = chargeFromSlot();
            if (added > 0) {
                dirty = true;
            }
        }

        Optional<ActiveRecipe> recipeOpt = findActiveRecipe(level);
        if (recipeOpt.isPresent() && energy >= ENERGY_PER_TICK && canInsertOutput(recipeOpt.get().result)) {
            ActiveRecipe active = recipeOpt.get();
            smeltTimeMax = active.smeltTime;
            energy -= ENERGY_PER_TICK;
            smeltTime++;
            dirty = true;

            if (smeltTime >= smeltTimeMax) {
                smeltTime = 0;
                executeCraft(active);
            }
        } else if (smeltTime > 0) {
            smeltTime = 0;
            dirty = true;
        }

        boolean shouldPowered = energy > 0;
        boolean shouldActive = smeltTime > 0;
        if (state.getValue(AlloyCrucibleBlock.POWERED) != shouldPowered
                || state.getValue(AlloyCrucibleBlock.ACTIVE) != shouldActive) {
            level.setBlock(pos, state
                    .setValue(AlloyCrucibleBlock.POWERED, shouldPowered)
                    .setValue(AlloyCrucibleBlock.ACTIVE, shouldActive), Block.UPDATE_ALL);
        }

        if (dirty) {
            setChanged();
        }
    }

    private int chargeFromSlot() {
        ItemStack stack = inventory.getStackInSlot(SLOT_CHARGE);
        if (stack.isEmpty()) return 0;

        int space = MAX_ENERGY - energy;
        if (space <= 0) return 0;

        if (stack.getItem() instanceof PowerCanisterItem) {
            int stored = PowerCanisterItem.getStored(stack);
            int drain = Math.min(Math.min(200, space), stored);
            if (drain > 0) {
                energy += drain;
                PowerCanisterItem.setStored(stack, stored - drain);
                return drain;
            }
            return 0;
        }

        if (stack.getItem() instanceof EnergonFuelCanisterItem canister) {
            if (canister.isCreative()) {
                int add = Math.min(200, space);
                energy += add;
                return add;
            }
            EnergonFluidData fluid = EnergonFuelCanisterItem.getFluid(stack);
            if (!fluid.isEmpty()) {
                int maxMb = Math.max(1, Math.min(20, space / 5));
                int drain = Math.min(fluid.totalMb(), maxMb);
                if (drain > 0) {
                    int add = Math.min(space, Math.round(drain * fluid.getEnergyPerMb()));
                    energy += add;
                    EnergonFuelCanisterItem.setFluid(stack, fluid.withDrained(drain));
                    return add;
                }
            }
            return 0;
        }

        int value = getChargeItemValue(stack);
        if (value > 0 && space >= Math.min(value, 200)) {
            int add = Math.min(space, value);
            energy += add;
            stack.shrink(1);
            inventory.setStackInSlot(SLOT_CHARGE, stack);
            return add;
        }
        return 0;
    }

    public static int getChargeItemValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.getItem() instanceof PowerCanisterItem) return 1;
        if (stack.getItem() instanceof EnergonFuelCanisterItem) return 1;
        if (stack.is(ModItems.ENERGON_DUST.get())) return 400;
        if (stack.is(ModItems.ENERGON_CRYSTAL_SHARD.get())) return 1200;
        if (stack.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) return 2400;
        if (stack.is(ModBlocks.ENERGON_CRYSTAL.get().asItem())) return 4000;
        if (stack.is(ModBlocks.RED_ENERGON_CRYSTAL.get().asItem())) return 8000;
        if (stack.is(ModBlocks.ENERGON_CUBE.get().asItem())) return 3600;
        if (stack.is(ModBlocks.RED_ENERGON_CUBE.get().asItem())) return 7200;
        return 0;
    }

    private record ActiveRecipe(ItemStack result, int smeltTime, int[] consumePerSlot) {}

    private Optional<ActiveRecipe> findActiveRecipe(Level level) {
        if (mode != SmeltingMode.FURNACE) {
            Optional<AlloyRecipes.AlloyMatch> alloy = AlloyRecipes.findMatch(inventory);
            if (alloy.isPresent()) {
                AlloyRecipes.AlloyMatch m = alloy.get();
                return Optional.of(new ActiveRecipe(m.result(), m.smeltTime(), m.consumePerSlot()));
            }
        }

        if (mode != SmeltingMode.ALLOY) {
            for (int slot = 0; slot < 3; slot++) {
                ItemStack in = inventory.getStackInSlot(slot);
                if (!in.isEmpty()) {
                    SingleRecipeInput input = new SingleRecipeInput(in);
                    Optional<RecipeHolder<SmeltingRecipe>> holder = level.getRecipeManager()
                            .getRecipeFor(RecipeType.SMELTING, input, level);
                    if (holder.isPresent()) {
                        ItemStack res = holder.get().value().assemble(input, level.registryAccess());
                        if (!res.isEmpty() && canInsertOutput(res)) {
                            int[] consume = new int[3];
                            consume[slot] = 1;
                            return Optional.of(new ActiveRecipe(res, VANILLA_SMELT_TIME, consume));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    private boolean canInsertOutput(ItemStack result) {
        if (result.isEmpty()) return false;
        ItemStack current = inventory.getStackInSlot(SLOT_OUTPUT);
        if (current.isEmpty()) return true;
        if (!ItemStack.isSameItemSameComponents(current, result)) return false;
        return current.getCount() + result.getCount() <= current.getMaxStackSize();
    }

    private void executeCraft(ActiveRecipe recipe) {
        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) {
            inventory.setStackInSlot(SLOT_OUTPUT, recipe.result.copy());
        } else {
            out.grow(recipe.result.getCount());
            inventory.setStackInSlot(SLOT_OUTPUT, out);
        }

        for (int i = 0; i < 3; i++) {
            int take = recipe.consumePerSlot[i];
            if (take > 0) {
                ItemStack s = inventory.getStackInSlot(i);
                s.shrink(take);
                inventory.setStackInSlot(i, s.isEmpty() ? ItemStack.EMPTY : s);
            }
        }
    }

    public void cycleMode() {
        this.mode = this.mode.next();
        this.smeltTime = 0;
        setChanged();
    }

    public ItemStackHandler getInventory() { return inventory; }
    public int getSmeltTime() { return smeltTime; }
    public int getSmeltTimeMax() { return Math.max(1, smeltTimeMax); }
    public SmeltingMode getMode() { return mode; }

    // IEnergonReceiver
    @Override
    public int receiveEnergon(int maxReceive, boolean simulate) {
        int accept = Math.min(Math.max(0, maxReceive), MAX_ENERGY - energy);
        if (!simulate && accept > 0) {
            energy += accept;
            setChanged();
        }
        return accept;
    }

    @Override
    public int getEnergonStored() {
        return energy;
    }

    @Override
    public int getMaxEnergonStored() {
        return MAX_ENERGY;
    }

    @Override
    public Vec3 getEnergyInputOffset() {
        return new Vec3(0.0, 0.5, 0.0);
    }

    // MenuProvider
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.transformers.alloy_crucible");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new AlloyCrucibleMenu(id, playerInv, this);
    }

    // NBT
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inv", inventory.serializeNBT(registries));
        tag.putInt("Energy", energy);
        tag.putInt("SmeltTime", smeltTime);
        tag.putInt("SmeltTimeMax", smeltTimeMax);
        tag.putInt("Mode", mode.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inv")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inv"));
        }
        energy = tag.getInt("Energy");
        smeltTime = tag.getInt("SmeltTime");
        smeltTimeMax = Math.max(1, tag.getInt("SmeltTimeMax"));
        int m = tag.getInt("Mode");
        mode = SmeltingMode.values()[Math.floorMod(m, SmeltingMode.values().length)];
    }
}
