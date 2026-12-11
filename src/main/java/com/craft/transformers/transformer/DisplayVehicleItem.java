package com.craft.transformers.transformer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Miniature 3D transformer vehicle item placed on a Display Pedestal.
 */
public class DisplayVehicleItem extends Item {
    private final TransformerType transformerType;

    public DisplayVehicleItem(TransformerType transformerType, Properties properties) {
        super(properties);
        this.transformerType = transformerType;
    }

    public TransformerType getTransformerType() {
        return transformerType;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.display_vehicle").withStyle(ChatFormatting.GRAY));
    }
}
