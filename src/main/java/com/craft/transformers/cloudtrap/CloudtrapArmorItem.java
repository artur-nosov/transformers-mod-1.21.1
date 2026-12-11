package com.craft.transformers.cloudtrap;

import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import net.minecraft.world.entity.LivingEntity;

public class CloudtrapArmorItem extends TransformerArmorItem {
    public CloudtrapArmorItem(Type type, Properties properties) {
        super(TransformerType.CLOUDTRAP, type, properties);
    }

    public static boolean isWearingFullSet(LivingEntity entity) {
        return TransformerArmorItem.getFullSetType(entity) == TransformerType.CLOUDTRAP;
    }

    public static boolean hasAnyPiece(LivingEntity entity) {
        return TransformerArmorItem.hasAnyPiece(entity);
    }
}
