package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModArmorMaterials;
import com.craft.transformers.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nullable;
import java.util.List;

public class TransformerArmorItem extends ArmorItem {
    private final TransformerType transformerType;

    public TransformerArmorItem(TransformerType transformerType, Type type, Properties properties) {
        super(ModArmorMaterials.CLOUDTRAP, type, properties);
        this.transformerType = transformerType;
    }

    public TransformerType getTransformerType() {
        return transformerType;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (Boolean.TRUE.equals(stack.get(ModDataComponents.ARMOR_REINFORCED.get()))) {
            tooltip.add(Component.translatable("tooltip.transformers.armor_reinforced").withStyle(ChatFormatting.AQUA));
        }
    }

    @Nullable
    public static TransformerType getPieceType(ItemStack stack) {
        if (stack.getItem() instanceof TransformerArmorItem armor) {
            return armor.getTransformerType();
        }
        return null;
    }

    @Nullable
    public static TransformerType getFullSetType(LivingEntity entity) {
        if (entity == null || (entity instanceof Player p && p.getInventory() == null)) {
            return null;
        }
        TransformerType head = getPieceType(entity.getItemBySlot(EquipmentSlot.HEAD));
        if (head == null) return null;
        if (getPieceType(entity.getItemBySlot(EquipmentSlot.CHEST)) != head) return null;
        if (getPieceType(entity.getItemBySlot(EquipmentSlot.LEGS)) != head) return null;
        if (getPieceType(entity.getItemBySlot(EquipmentSlot.FEET)) != head) return null;
        return head;
    }

    public static boolean hasAnyPiece(LivingEntity entity) {
        if (entity == null || (entity instanceof Player p && p.getInventory() == null)) {
            return false;
        }
        return getPieceType(entity.getItemBySlot(EquipmentSlot.HEAD)) != null
                || getPieceType(entity.getItemBySlot(EquipmentSlot.CHEST)) != null
                || getPieceType(entity.getItemBySlot(EquipmentSlot.LEGS)) != null
                || getPieceType(entity.getItemBySlot(EquipmentSlot.FEET)) != null;
    }
}
