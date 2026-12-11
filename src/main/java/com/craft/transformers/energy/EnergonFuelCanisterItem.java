package com.craft.transformers.energy;

import com.craft.transformers.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class EnergonFuelCanisterItem extends Item {
    public static final int CAPACITY = 2000;
    private final boolean creative;

    public EnergonFuelCanisterItem(boolean creative, Properties properties) {
        super(properties);
        this.creative = creative;
    }

    public boolean isCreative() {
        return creative;
    }

    public static EnergonFluidData getFluid(ItemStack stack) {
        if (stack.getItem() instanceof EnergonFuelCanisterItem item && item.isCreative()) {
            return new EnergonFluidData(CAPACITY, 0, CAPACITY);
        }
        return stack.getOrDefault(ModDataComponents.ENERGON_FLUID.get(), EnergonFluidData.EMPTY);
    }

    public static void setFluid(ItemStack stack, EnergonFluidData data) {
        if (stack.getItem() instanceof EnergonFuelCanisterItem item && item.isCreative()) {
            return;
        }
        stack.set(ModDataComponents.ENERGON_FLUID.get(), data);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !creative && !getFluid(stack).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getFluid(stack).fillRatio());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return getFluid(stack).getBlendedRgb();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (creative) {
            tooltip.add(Component.translatable("tooltip.transformers.canister.creative").withStyle(ChatFormatting.LIGHT_PURPLE));
            return;
        }
        EnergonFluidData fluid = getFluid(stack);
        if (fluid.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.transformers.canister.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal(fluid.totalMb() + " / " + fluid.capacity() + " mB").withStyle(ChatFormatting.AQUA));
            if (fluid.blueMb() > 0) {
                int pct = Math.round(100.0F * fluid.blueMb() / fluid.totalMb());
                tooltip.add(Component.translatable("tooltip.transformers.energon_blue", pct).withStyle(ChatFormatting.BLUE));
            }
            if (fluid.redMb() > 0) {
                int pct = Math.round(100.0F * fluid.redMb() / fluid.totalMb());
                tooltip.add(Component.translatable("tooltip.transformers.energon_red", pct).withStyle(ChatFormatting.RED));
            }
        }
    }
}
