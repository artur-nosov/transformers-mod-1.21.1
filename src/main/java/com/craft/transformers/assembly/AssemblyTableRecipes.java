package com.craft.transformers.assembly;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * All 58 authentic 1.7.10 5x5 + 3-Dye Assembly Table recipes ported verbatim from TFRecipes.java.
 */
public final class AssemblyTableRecipes {
    public static final int[] DYE_SLOTS = {0, 4, 20};
    public static final int CORNER_UNUSED = 24;

    public static final class AssemblyRecipe {
        private final Supplier<ItemStack> resultSupplier;
        private final List<Supplier<ItemStack>> dyeSuppliers;
        private final String[] pattern;
        private final Object[] keyBindings;

        private ItemStack cachedResult;
        private List<ItemStack> cachedDyes;
        private ItemStack[] cachedGrid; // always length 25 (trimmed or full 5x5)
        private int trimWidth;
        private int trimHeight;
        private ItemStack[] trimmedGrid;

        AssemblyRecipe(Supplier<ItemStack> resultSupplier, List<Supplier<ItemStack>> dyeSuppliers, String[] pattern, Object[] keyBindings) {
            this.resultSupplier = resultSupplier;
            this.dyeSuppliers = dyeSuppliers;
            this.pattern = pattern;
            this.keyBindings = keyBindings;
        }

        private void ensureBuilt() {
            if (cachedGrid != null) return;
            cachedResult = resultSupplier.get();
            cachedDyes = new ArrayList<>(dyeSuppliers.size());
            for (Supplier<ItemStack> ds : dyeSuppliers) {
                cachedDyes.add(ds.get());
            }

            Map<Character, ItemStack> keyMap = new HashMap<>();
            for (int i = 0; i < keyBindings.length; i += 2) {
                char ch = (Character) keyBindings[i];
                Object val = keyBindings[i + 1];
                keyMap.put(ch, resolveStack(val));
            }

            cachedGrid = new ItemStack[25];
            for (int i = 0; i < 25; i++) cachedGrid[i] = ItemStack.EMPTY;

            int minX = 5, maxX = -1, minY = 5, maxY = -1;
            for (int row = 0; row < 5; row++) {
                String line = row < pattern.length ? pattern[row] : "     ";
                for (int col = 0; col < 5; col++) {
                    char ch = col < line.length() ? line.charAt(col) : ' ';
                    if (ch != ' ') {
                        ItemStack req = keyMap.getOrDefault(ch, ItemStack.EMPTY).copy();
                        cachedGrid[row * 5 + col] = req;
                        if (!req.isEmpty()) {
                            minX = Math.min(minX, col);
                            maxX = Math.max(maxX, col);
                            minY = Math.min(minY, row);
                            maxY = Math.max(maxY, row);
                        }
                    }
                }
            }

            if (maxX < minX || maxY < minY) {
                trimWidth = 1;
                trimHeight = 1;
                trimmedGrid = new ItemStack[]{ItemStack.EMPTY};
            } else {
                trimWidth = maxX - minX + 1;
                trimHeight = maxY - minY + 1;
                trimmedGrid = new ItemStack[trimWidth * trimHeight];
                for (int y = 0; y < trimHeight; y++) {
                    for (int x = 0; x < trimWidth; x++) {
                        trimmedGrid[y * trimWidth + x] = cachedGrid[(minY + y) * 5 + (minX + x)];
                    }
                }
            }
        }

        public ItemStack getResult() { ensureBuilt(); return cachedResult.copy(); }
        public List<ItemStack> getRequiredDyes() { ensureBuilt(); return cachedDyes; }
        public ItemStack[] getFullGrid25() { ensureBuilt(); return cachedGrid; }

        Optional<int[]> match(Container matrix) {
            ensureBuilt();

            // 1. Match dyes order-independently across DYE_SLOTS {0, 4, 20}
            int[] consume = new int[25];
            boolean[] dyeSlotMatched = new boolean[DYE_SLOTS.length];
            for (ItemStack reqDye : cachedDyes) {
                boolean found = false;
                for (int d = 0; d < DYE_SLOTS.length; d++) {
                    if (dyeSlotMatched[d]) continue;
                    int slotIdx = DYE_SLOTS[d];
                    ItemStack inSlot = matrix.getItem(slotIdx);
                    if (!inSlot.isEmpty() && inSlot.is(reqDye.getItem()) && inSlot.getCount() >= reqDye.getCount()) {
                        dyeSlotMatched[d] = true;
                        consume[slotIdx] = reqDye.getCount();
                        found = true;
                        break;
                    }
                }
                if (!found) return Optional.empty();
            }
            for (int d = 0; d < DYE_SLOTS.length; d++) {
                if (!dyeSlotMatched[d] && !matrix.getItem(DYE_SLOTS[d]).isEmpty()) {
                    return Optional.empty();
                }
            }

            // 2. Match trimmed pattern across valid grid offsets (skipping dye/corner indices 0,4,20,24)
            for (int ox = 0; ox <= 5 - trimWidth; ox++) {
                for (int oy = 0; oy <= 5 - trimHeight; oy++) {
                    if (matchesAtOffset(matrix, ox, oy, consume)) {
                        return Optional.of(consume);
                    }
                }
            }
            return Optional.empty();
        }

        private boolean matchesAtOffset(Container matrix, int ox, int oy, int[] consumeOut) {
            int[] tempConsume = new int[25];
            for (int r = 0; r < 5; r++) {
                for (int c = 0; c < 5; c++) {
                    int idx = r * 5 + c;
                    if (idx == 0 || idx == 4 || idx == 20 || idx == 24) continue;

                    ItemStack req = ItemStack.EMPTY;
                    int lx = c - ox;
                    int ly = r - oy;
                    if (lx >= 0 && ly >= 0 && lx < trimWidth && ly < trimHeight) {
                        req = trimmedGrid[ly * trimWidth + lx];
                    }

                    ItemStack inSlot = matrix.getItem(idx);
                    if (req.isEmpty()) {
                        if (!inSlot.isEmpty()) return false;
                    } else {
                        if (inSlot.isEmpty() || !inSlot.is(req.getItem()) || inSlot.getCount() < req.getCount()) {
                            return false;
                        }
                        tempConsume[idx] = req.getCount();
                    }
                }
            }
            for (int r = 0; r < 5; r++) {
                for (int c = 0; c < 5; c++) {
                    int idx = r * 5 + c;
                    if (idx != 0 && idx != 4 && idx != 20 && idx != 24) {
                        consumeOut[idx] = tempConsume[idx];
                    }
                }
            }
            return true;
        }
    }

    public record AssemblyMatch(AssemblyRecipe recipe, int[] consumeCounts) {}

    private static final List<AssemblyRecipe> RECIPES = new ArrayList<>();

    static {
        // --- Ground Bridge & Data Cores ---
        addStack(() -> new ItemStack(ModBlocks.GROUND_BRIDGE_FRAME.get()), dyes(),
                new String[]{"     ", " SES ", " E1E ", " SES ", "     "},
                'S', ModItems.IRON_SUPPORT, 'E', ModItems.ENERGON_DUST, '1', ModItems.BASIC_CIRCUIT);

        addStack(() -> new ItemStack(ModBlocks.GROUND_BRIDGE_CONTROL_PANEL.get()), dyes(),
                new String[]{" PPP ", "IW3WI", "SCOCS", "FF3FF", "     "},
                'P', ModItems.LCD_PANEL, 'I', Items.IRON_INGOT, 'W', ModItems.REFINED_ALLOY_WIRE,
                '3', ModItems.ADVANCED_CIRCUIT, 'S', ModItems.IRON_SUPPORT, 'C', ModItems.ENERGY_CONVERTER,
                'O', ModItems.SINGULARITY, 'F', ModBlocks.GROUND_BRIDGE_FRAME);

        addStack(() -> new ItemStack(ModItems.SPACE_BRIDGE_CORE.get()), dyes(),
                new String[]{"     ", " F3F ", " EOE ", " F3F ", "     "},
                'F', ModItems.RANGE_CORE, '3', ModItems.ADVANCED_CIRCUIT, 'E', ModItems.ENERGON_DUST, 'O', ModItems.SINGULARITY);

        addStack(() -> new ItemStack(ModItems.LEVELER_CORE.get()), dyes(),
                new String[]{"     ", " F2F ", " EOE ", " F2F ", "     "},
                'F', ModBlocks.GROUND_BRIDGE_FRAME, '2', ModItems.IMPROVED_CIRCUIT, 'E', ModItems.ENERGON_DUST, 'O', Items.COMPARATOR);

        addStack(() -> new ItemStack(ModItems.RANGE_CORE.get()), dyes(),
                new String[]{"     ", " F2F ", " EOE ", " F2F ", "     "},
                'F', ModBlocks.GROUND_BRIDGE_FRAME, '2', ModItems.IMPROVED_CIRCUIT, 'E', ModItems.ENERGON_DUST, 'O', Items.ENDER_PEARL);

        addStack(() -> new ItemStack(ModItems.GROUND_BRIDGE_REMOTE.get()), dyes(),
                new String[]{" PPP ", " QRQ ", " 3W3 ", " III ", "     "},
                'P', ModItems.LCD_PANEL, 'Q', Items.QUARTZ, 'R', Items.REDSTONE,
                '3', ModItems.ADVANCED_CIRCUIT, 'W', ModItems.REFINED_ALLOY_WIRE, 'I', Items.IRON_INGOT);

        // --- Core Mechanical Sub-Parts ---
        add(ModItems.OPTIC_SENSOR, dyes(),
                new String[]{"     ", " DT  ", " TT  ", "   R ", "     "},
                'D', Items.DIAMOND, 'T', ModItems.TRANSFORMIUM_ALLOY_NUGGET, 'R', Items.REDSTONE);

        add(ModItems.PROTOFORM_HEAD, dyes(Items.GRAY_DYE, 3),
                new String[]{"     ", " TTT ", " OTO ", " TRT ", "  T  "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'O', ModItems.OPTIC_SENSOR, 'R', Items.REDSTONE);

        add(ModItems.WHEEL, dyes(Items.BLACK_DYE, 3),
                new String[]{"     ", " LLL ", " LIL ", " LLL ", "     "},
                'L', Items.LEATHER, 'I', Items.IRON_INGOT);

        // --- Skystrike Armor Sub-Parts ---
        add(ModItems.SKYSTRIKES_WING, dyes(Items.GRAY_DYE, 5, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"     ", " TTT ", " TTT ", "  TT ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SKYSTRIKES_SHOULDER_PAD, dyes(Items.GRAY_DYE, 3),
                new String[]{"     ", " TTT ", "    T", "     ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SKYSTRIKES_GAUNTLET, dyes(Items.GRAY_DYE, 2, Items.WHITE_DYE, 2, Items.RED_DYE, 1),
                new String[]{"   T ", "  TT ", "  TT ", "  T  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SKYSTRIKE_TORSO_BASE, dyes(Items.WHITE_DYE, 7, Items.RED_DYE, 6, Items.GRAY_DYE, 1),
                new String[]{"     ", "TTTTT", " TTT ", "  T  ", " TTT "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SKYSTRIKES_GREAVE, dyes(Items.GRAY_DYE, 3, Items.WHITE_DYE, 2, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"  T  ", "  TT ", "  TT ", "  TT ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        // --- Purge Armor Sub-Parts ---
        add(ModItems.TANK_TURRET_BASE, dyes(ModItems.BEIGE_DYE, 2),
                new String[]{"     ", "     ", " IBI ", "     ", "     "},
                'I', Items.IRON_INGOT, 'B', Blocks.IRON_BLOCK);

        add(ModItems.TANK_BARREL, dyes(ModItems.BEIGE_DYE, 1),
                new String[]{"     ", "     ", " III ", "     ", "     "},
                'I', Items.IRON_INGOT);

        add(ModItems.TANK_TURRET, dyes(),
                new String[]{"     ", "     ", " BT  ", "     ", "     "},
                'B', ModItems.TANK_BARREL, 'T', ModItems.TANK_TURRET_BASE);

        add(ModItems.TANK_TRACK, dyes(Items.GRAY_DYE, 5, ModItems.BEIGE_DYE, 2, ModItems.DARK_RED_DYE, 1),
                new String[]{"     ", "LLLLL", "LIIIL", " LLL ", "     "},
                'L', Items.LEATHER, 'I', Items.IRON_INGOT);

        add(ModItems.PURGES_PAULDRON, dyes(ModItems.BEIGE_DYE, 3, Items.PURPLE_DYE, 1),
                new String[]{"     ", " TTT ", "   T ", "   T ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.PURGES_GAUNTLET, dyes(ModItems.BEIGE_DYE, 2, ModItems.DARK_RED_DYE, 1),
                new String[]{"   T ", "  TT ", "  TT ", "  T  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.PURGE_TORSO_BASE, dyes(ModItems.BEIGE_DYE, 9, ModItems.DARK_RED_DYE, 4, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"     ", "TTTTT", " TTT ", "  T  ", " TTT "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.PURGES_GREAVE, dyes(ModItems.BEIGE_DYE, 4, ModItems.DARK_RED_DYE, 2),
                new String[]{"  T  ", "  TT ", "  TT ", "  TT ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        // --- Vurp Armor Sub-Parts ---
        add(ModItems.VURPS_SHOULDER_PAD, dyes(Items.LIGHT_GRAY_DYE, 2, Items.PURPLE_DYE, 1),
                new String[]{"     ", "  TT ", "  TT ", "     ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.VURPS_GAUNTLET, dyes(Items.LIGHT_GRAY_DYE, 2, Items.GRAY_DYE, 1),
                new String[]{"   T ", "  TG ", "  TG ", "  T  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'G', Items.BLACK_STAINED_GLASS_PANE);

        add(ModItems.VURP_TORSO_BASE, dyes(Items.LIGHT_GRAY_DYE, 12, Items.BLACK_DYE, 1, ModItems.PALE_GREEN_DYE, 1),
                new String[]{"     ", "TTTTT", " TTT ", "  T  ", " TTT "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.VURPS_GREAVE, dyes(Items.LIGHT_GRAY_DYE, 4, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"  T  ", "  TTW", "  TT ", "  TT ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'W', ModItems.WHEEL);

        add(ModItems.VURPS_FACEMASK, dyes(),
                new String[]{"     ", " GGG ", " GGG ", " GGG ", "     "},
                'G', Items.LIME_STAINED_GLASS_PANE);

        // --- Subwoofer Armor Sub-Parts ---
        add(ModItems.SUBWOOFERS_SHOULDER_PAD, dyes(Items.BLUE_DYE, 2, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"     ", "  TT ", "  TT ", "     ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SUBWOOFERS_GAUNTLET, dyes(Items.BLUE_DYE, 2, Items.YELLOW_DYE, 1, Items.GRAY_DYE, 1),
                new String[]{"   T ", "  TT ", "  TT ", "  T  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SUBWOOFER_TORSO_BASE, dyes(Items.BLUE_DYE, 11, Items.YELLOW_DYE, 1, Items.LIGHT_GRAY_DYE, 1),
                new String[]{"     ", "TTGTT", " WTW ", "  T  ", " TTT "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'W', ModItems.WHEEL, 'G', Items.LIGHT_BLUE_STAINED_GLASS);

        add(ModItems.SUBWOOFERS_GREAVE, dyes(Items.BLUE_DYE, 4, Items.YELLOW_DYE, 1),
                new String[]{"  T  ", "  TT ", "  TT ", "  TT ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.SUBWOOFERS_VISOR, dyes(),
                new String[]{"     ", "     ", " GGG ", "     ", "     "},
                'G', Items.LIGHT_BLUE_STAINED_GLASS_PANE);

        // --- Cloudtrap Armor Sub-Parts ---
        add(ModItems.CLOUDTRAPS_WING, dyes(Items.GRAY_DYE, 4, ModItems.PALE_BROWN_DYE, 2),
                new String[]{" TTT ", "   TT", "  T T", " T  T", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.CLOUDTRAPS_PAULDRON, dyes(Items.GRAY_DYE, 2, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"     ", " TTT ", "  TT ", "     ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.CLOUDTRAPS_GAUNTLET, dyes(Items.GRAY_DYE, 2, ModItems.PALE_BROWN_DYE, 1, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"   T ", "  TT ", "  TT ", "  T  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.CLOUDTRAP_TORSO_BASE, dyes(Items.GRAY_DYE, 9, ModItems.PALE_BROWN_DYE, 3, Items.PURPLE_DYE, 1),
                new String[]{"     ", "TTTTT", " TGT ", "  T  ", " TTT "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'G', Items.LIME_STAINED_GLASS);

        add(ModItems.CLOUDTRAPS_GREAVE, dyes(Items.GRAY_DYE, 4, ModItems.DARK_GRAY_DYE, 1),
                new String[]{"  T  ", "  TTT", "  TTE", "  TT ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'E', ModItems.JET_THRUSTER);

        add(ModItems.CLOUDTRAPS_VISOR, dyes(),
                new String[]{"     ", " G G ", " GGG ", "     ", "     "},
                'G', Items.LIME_STAINED_GLASS_PANE);

        // --- Final Transformer Armor Sets (20 recipes) ---
        // Skystrike
        add(ModItems.SKYSTRIKE_HEAD, dyes(Items.GRAY_DYE, 3, Items.WHITE_DYE, 2, Items.RED_DYE, 1),
                new String[]{"     ", " TTT ", " THT ", "  T  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'H', ModItems.PROTOFORM_HEAD);

        add(ModItems.SKYSTRIKE_TORSO, dyes(),
                new String[]{"     ", " W W ", " SBS ", " G G ", "     "},
                'W', ModItems.SKYSTRIKES_WING, 'S', ModItems.SKYSTRIKES_SHOULDER_PAD, 'B', ModItems.SKYSTRIKE_TORSO_BASE, 'G', ModItems.SKYSTRIKES_GAUNTLET);

        add(ModItems.SKYSTRIKE_LEGS, dyes(Items.WHITE_DYE, 2, Items.GRAY_DYE, 2),
                new String[]{"     ", "     ", " R R ", " G G ", "     "},
                'R', ModItems.TRANSFORMIUM_ALLOY_ROD, 'G', ModItems.SKYSTRIKES_GREAVE);

        add(ModItems.SKYSTRIKE_FEET, dyes(Items.GRAY_DYE, 2, Items.WHITE_DYE, 2, Items.RED_DYE, 2),
                new String[]{"     ", "     ", "     ", " TTE ", "     "},
                'T', stack(ModItems.TRANSFORMIUM_ALLOY, 2), 'E', stack(ModItems.JET_THRUSTER, 2));

        // Purge
        add(ModItems.PURGE_HEAD, dyes(ModItems.DARK_GRAY_DYE, 4),
                new String[]{" GNG ", " TGT ", " THT ", " T T ", "     "},
                'G', Items.GOLD_INGOT, 'N', Items.GOLD_NUGGET, 'T', ModItems.TRANSFORMIUM_ALLOY, 'H', ModItems.PROTOFORM_HEAD);

        add(ModItems.PURGE_TORSO, dyes(),
                new String[]{"     ", " WOW ", " PBP ", " G G ", "     "},
                'W', ModItems.TANK_TRACK, 'O', ModItems.TANK_TURRET, 'P', ModItems.PURGES_PAULDRON, 'B', ModItems.PURGE_TORSO_BASE, 'G', ModItems.PURGES_GAUNTLET);

        add(ModItems.PURGE_LEGS, dyes(ModItems.DARK_GRAY_DYE, 4),
                new String[]{"     ", "     ", " R R ", " G G ", "     "},
                'R', ModItems.TRANSFORMIUM_ALLOY_ROD, 'G', ModItems.PURGES_GREAVE);

        add(ModItems.PURGE_FEET, dyes(Items.BLACK_DYE, 4, Items.LIGHT_GRAY_DYE, 3),
                new String[]{"     ", "     ", "     ", " TTT ", "     "},
                'T', stack(ModItems.TRANSFORMIUM_ALLOY, 2));

        // Vurp
        add(ModItems.VURP_HEAD, dyes(Items.LIGHT_GRAY_DYE, 4, Items.BLACK_DYE, 1),
                new String[]{"     ", " TTT ", " THT ", "  F  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'H', ModItems.PROTOFORM_HEAD, 'F', ModItems.VURPS_FACEMASK);

        add(ModItems.VURP_TORSO, dyes(),
                new String[]{"     ", " W W ", " SBS ", " G G ", "     "},
                'W', ModItems.WHEEL, 'S', ModItems.VURPS_SHOULDER_PAD, 'B', ModItems.VURP_TORSO_BASE, 'G', ModItems.VURPS_GAUNTLET);

        add(ModItems.VURP_LEGS, dyes(ModItems.PALE_GREEN_DYE, 4),
                new String[]{"     ", "     ", " R R ", " G G ", "     "},
                'R', ModItems.TRANSFORMIUM_ALLOY_ROD, 'G', ModItems.VURPS_GREAVE);

        add(ModItems.VURP_FEET, dyes(Items.BLACK_DYE, 5),
                new String[]{"     ", "     ", "     ", " TTT ", "     "},
                'T', stack(ModItems.TRANSFORMIUM_ALLOY, 2));

        // Subwoofer
        add(ModItems.SUBWOOFER_HEAD, dyes(Items.BLUE_DYE, 4, Items.YELLOW_DYE, 1, Items.LIGHT_GRAY_DYE, 1),
                new String[]{"     ", " TTT ", " THT ", "  V  ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'H', ModItems.PROTOFORM_HEAD, 'V', ModItems.SUBWOOFERS_VISOR);

        add(ModItems.SUBWOOFER_TORSO, dyes(),
                new String[]{"     ", "     ", " SBS ", " G G ", "     "},
                'S', ModItems.SUBWOOFERS_SHOULDER_PAD, 'B', ModItems.SUBWOOFER_TORSO_BASE, 'G', ModItems.SUBWOOFERS_GAUNTLET);

        add(ModItems.SUBWOOFER_LEGS, dyes(Items.LIGHT_GRAY_DYE, 4),
                new String[]{"     ", "     ", " R R ", " G G ", "     "},
                'R', ModItems.TRANSFORMIUM_ALLOY_ROD, 'G', ModItems.SUBWOOFERS_GREAVE);

        add(ModItems.SUBWOOFER_FEET, dyes(Items.LIGHT_GRAY_DYE, 5),
                new String[]{"     ", "     ", "     ", " TTW ", "     "},
                'T', stack(ModItems.TRANSFORMIUM_ALLOY, 2), 'W', stack(ModItems.WHEEL, 2));

        // Cloudtrap
        add(ModItems.CLOUDTRAP_HEAD, dyes(Items.BLACK_DYE, 3, ModItems.DARK_GRAY_DYE, 2, Items.GRAY_DYE, 1),
                new String[]{"     ", " TTT ", " THT ", " BVB ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY, 'H', ModItems.PROTOFORM_HEAD, 'V', ModItems.CLOUDTRAPS_VISOR, 'B', Blocks.IRON_BLOCK);

        add(ModItems.CLOUDTRAP_TORSO, dyes(),
                new String[]{"     ", " W W ", " PBP ", " G G ", "     "},
                'W', ModItems.CLOUDTRAPS_WING, 'P', ModItems.CLOUDTRAPS_PAULDRON, 'B', ModItems.CLOUDTRAP_TORSO_BASE, 'G', ModItems.CLOUDTRAPS_GAUNTLET);

        add(ModItems.CLOUDTRAP_LEGS, dyes(Items.GRAY_DYE, 3, ModItems.PALE_BROWN_DYE, 1),
                new String[]{"     ", "     ", " R R ", " G G ", "     "},
                'R', ModItems.TRANSFORMIUM_ALLOY_ROD, 'G', ModItems.CLOUDTRAPS_GREAVE);

        add(ModItems.CLOUDTRAP_FEET, dyes(Items.GRAY_DYE, 3, ModItems.PALE_BROWN_DYE, 2),
                new String[]{"     ", "     ", "     ", " TTT ", "     "},
                'T', stack(ModItems.TRANSFORMIUM_ALLOY, 2));

        // --- Bonus: Warden Prime (4 elite Singularity recipes) ---
        add(ModItems.WARDEN_HEAD, dyes(Items.PURPLE_DYE, 5, Items.BLACK_DYE, 3, Items.YELLOW_DYE, 2),
                new String[]{" R R ", " RCR ", " SHT ", " RTR ", "     "},
                'R', ModItems.REFINED_FLUX_ALLOY,
                'C', ModItems.ADVANCED_CIRCUIT,
                'S', ModItems.SINGULARITY,
                'H', ModItems.PROTOFORM_HEAD,
                'T', ModItems.TRANSFORMIUM_ALLOY);

        add(ModItems.WARDEN_TORSO, dyes(Items.PURPLE_DYE, 8, Items.BLACK_DYE, 5, Items.YELLOW_DYE, 2),
                new String[]{" J J ", " RSR ", " TCT ", " RRR ", "  T  "},
                'J', ModItems.JET_THRUSTER,
                'R', ModItems.REFINED_FLUX_ALLOY,
                'S', ModItems.SINGULARITY,
                'T', ModItems.TRANSFORMIUM_ALLOY,
                'C', ModItems.ADVANCED_CIRCUIT);

        add(ModItems.WARDEN_LEGS, dyes(Items.PURPLE_DYE, 5, Items.BLACK_DYE, 4),
                new String[]{" RRR ", " D D ", " D D ", " J J ", "     "},
                'R', ModItems.REFINED_FLUX_ALLOY,
                'D', ModItems.TRANSFORMIUM_ALLOY_ROD,
                'J', ModItems.JET_THRUSTER);

        add(ModItems.WARDEN_FEET, dyes(Items.PURPLE_DYE, 4, Items.BLACK_DYE, 3, Items.YELLOW_DYE, 1),
                new String[]{"     ", "     ", " T T ", " RJR ", "     "},
                'T', ModItems.TRANSFORMIUM_ALLOY,
                'R', ModItems.REFINED_FLUX_ALLOY,
                'J', ModItems.JET_THRUSTER);
    }

    private static List<Supplier<ItemStack>> dyes(Object... pairs) {
        List<Supplier<ItemStack>> list = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            Object itemObj = pairs[i];
            int count = (Integer) pairs[i + 1];
            list.add(() -> {
                ItemStack s = resolveStack(itemObj);
                s.setCount(count);
                return s;
            });
        }
        return list;
    }

    private static Supplier<ItemStack> stack(Supplier<? extends Item> item, int count) {
        return () -> new ItemStack(item.get(), count);
    }

    @SuppressWarnings("unchecked")
    private static ItemStack resolveStack(Object val) {
        if (val instanceof Supplier<?> sup) {
            Object got = sup.get();
            if (got instanceof ItemStack st) return st.copy();
            if (got instanceof Block b) return new ItemStack(b);
            if (got instanceof Item it) return new ItemStack(it);
        }
        if (val instanceof ItemStack st) return st.copy();
        if (val instanceof Block b) return new ItemStack(b);
        if (val instanceof Item it) return new ItemStack(it);
        return ItemStack.EMPTY;
    }

    private static void addStack(Supplier<ItemStack> result, List<Supplier<ItemStack>> dyes, String[] pattern, Object... bindings) {
        RECIPES.add(new AssemblyRecipe(result, dyes, pattern, bindings));
    }

    private static void add(Supplier<? extends Item> resultItem, List<Supplier<ItemStack>> dyes, String[] pattern, Object... bindings) {
        RECIPES.add(new AssemblyRecipe(() -> new ItemStack(resultItem.get()), dyes, pattern, bindings));
    }

    public static Optional<AssemblyMatch> findMatch(Container matrix) {
        for (AssemblyRecipe recipe : RECIPES) {
            Optional<int[]> matched = recipe.match(matrix);
            if (matched.isPresent()) {
                return Optional.of(new AssemblyMatch(recipe, matched.get()));
            }
        }
        return Optional.empty();
    }

    public static List<AssemblyRecipe> getAllRecipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    private AssemblyTableRecipes() {}
}
