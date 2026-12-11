package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Order-independent 2- or 3-ingredient alloying recipes ported from 1.7.10 AlloyRecipes.
 */
public final class AlloyRecipes {
    public record AlloyMatch(ItemStack result, int smeltTime, int[] consumePerSlot) {}

    private record IngredientReq(Supplier<? extends Item> item, int count) {}

    private record RecipeEntry(List<IngredientReq> ingredients, Supplier<ItemStack> result, int smeltTime) {}

    private static final List<RecipeEntry> RECIPES = new ArrayList<>();

    static {
        // Transformium Fragment + 2x Iron Ingot -> 2x Transformium Alloy
        register(() -> new ItemStack(ModItems.TRANSFORMIUM_ALLOY.get(), 2), 150,
                ModItems.TRANSFORMIUM_FRAGMENT, () -> Items.IRON_INGOT, () -> Items.IRON_INGOT);

        // Transformium Stone + Clay Ball + Nether Quartz -> Transformium Fragment
        register(() -> new ItemStack(ModItems.TRANSFORMIUM_FRAGMENT.get(), 1), 200,
                () -> ModBlocks.TRANSFORMIUM_STONE.get().asItem(), () -> Items.CLAY_BALL, () -> Items.QUARTZ);

        // Iron Ingot + Gold Ingot + Redstone -> Crude Flux Alloy
        register(() -> new ItemStack(ModItems.CRUDE_FLUX_ALLOY.get(), 1), 150,
                () -> Items.IRON_INGOT, () -> Items.GOLD_INGOT, () -> Items.REDSTONE);

        // 2x Crude Flux Alloy + Redstone -> Refined Flux Alloy
        register(() -> new ItemStack(ModItems.REFINED_FLUX_ALLOY.get(), 1), 200,
                ModItems.CRUDE_FLUX_ALLOY, ModItems.CRUDE_FLUX_ALLOY, () -> Items.REDSTONE);

        // Iron Ingot + Energon Dust -> Energon Alloy
        register(() -> new ItemStack(ModItems.ENERGON_ALLOY.get(), 1), 150,
                () -> Items.IRON_INGOT, ModItems.ENERGON_DUST);

        // 2x Energon Dust + Transformium Fragment -> Focusing Crystal
        register(() -> new ItemStack(ModItems.FOCUSING_CRYSTAL.get(), 1), 200,
                ModItems.ENERGON_DUST, ModItems.TRANSFORMIUM_FRAGMENT, ModItems.ENERGON_DUST);

        // 3x Energon Dust -> Energon Crystal Shard
        register(() -> new ItemStack(ModItems.ENERGON_CRYSTAL_SHARD.get(), 1), 120,
                ModItems.ENERGON_DUST, ModItems.ENERGON_DUST, ModItems.ENERGON_DUST);

        // Stone + Ender Pearl -> End Stone
        register(() -> new ItemStack(Blocks.END_STONE, 1), 150,
                () -> Items.STONE, () -> Items.ENDER_PEARL);
    }

    @SafeVarargs
    private static void register(Supplier<ItemStack> result, int smeltTime, Supplier<? extends Item>... items) {
        Map<Supplier<? extends Item>, Integer> grouped = new LinkedHashMap<>();
        for (Supplier<? extends Item> s : items) {
            grouped.merge(s, 1, Integer::sum);
        }
        List<IngredientReq> reqs = new ArrayList<>();
        for (var e : grouped.entrySet()) {
            reqs.add(new IngredientReq(e.getKey(), e.getValue()));
        }
        RECIPES.add(new RecipeEntry(reqs, result, smeltTime));
    }

    public static Optional<AlloyMatch> findMatch(ItemStackHandler inv) {
        for (RecipeEntry entry : RECIPES) {
            int[] remaining = new int[3];
            for (int i = 0; i < 3; i++) {
                remaining[i] = inv.getStackInSlot(i).getCount();
            }
            int[] consume = new int[3];
            boolean matchedAll = true;

            for (IngredientReq req : entry.ingredients()) {
                Item target = req.item().get();
                int needed = req.count();

                // Merge duplicates if two distinct suppliers resolve to the same Item
                for (int slot = 0; slot < 3 && needed > 0; slot++) {
                    ItemStack stack = inv.getStackInSlot(slot);
                    if (!stack.isEmpty() && stack.is(target) && remaining[slot] > 0) {
                        int take = Math.min(remaining[slot], needed);
                        remaining[slot] -= take;
                        consume[slot] += take;
                        needed -= take;
                    }
                }
                if (needed > 0) {
                    matchedAll = false;
                    break;
                }
            }

            if (matchedAll) {
                return Optional.of(new AlloyMatch(entry.result().get(), entry.smeltTime(), consume));
            }
        }
        return Optional.empty();
    }

    private AlloyRecipes() {}
}
