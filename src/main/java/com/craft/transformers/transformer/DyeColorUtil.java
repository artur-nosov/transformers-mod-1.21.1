package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModItems;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public final class DyeColorUtil {
    public static final int[][] PRESET_SCHEMES = {
            {0xD62828, 0x1D4ED8}, // Optimus Red / Blue
            {0xFACC15, 0x1E293B}, // Bumblebee Yellow / Charcoal
            {0xCBD5E1, 0x7E22CE}, // Megatron Silver / Purple
            {0x18181B, 0x06B6D4}, // Nemesis Black / Teal
            {0xF59E0B, 0x38BDF8}, // Cybertron Gold / Cyan
            {0x22C55E, 0x0F172A}  // Emerald / Obsidian
    };

    @Nullable
    public static Integer getRgbForDye(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof DyeItem vanillaDye) {
            return vanillaDye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF;
        }
        if (stack.is(ModItems.DARK_RED_DYE.get())) return 0x7F1D1D;
        if (stack.is(ModItems.BEIGE_DYE.get())) return 0xD6C29F;
        if (stack.is(ModItems.DARK_GRAY_DYE.get())) return 0x374151;
        if (stack.is(ModItems.PALE_GREEN_DYE.get())) return 0x86EFAC;
        if (stack.is(ModItems.PALE_BROWN_DYE.get())) return 0xA89078;
        return null;
    }

    private DyeColorUtil() {}
}
