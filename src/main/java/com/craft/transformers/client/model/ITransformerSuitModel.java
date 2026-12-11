package com.craft.transformers.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.entity.EquipmentSlot;

public interface ITransformerSuitModel {
    void animateAndRenderFullSuit(
            PoseStack poseStack,
            VertexConsumer consumer,
            int light,
            int overlay,
            int color,
            float progress,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYawDeg,
            float headPitchDeg,
            boolean onGround,
            boolean sneaking,
            double motionY,
            boolean aimingWeapon,
            float bankOrTurnRad
    );

    void renderSingleSlotPiece(
            EquipmentSlot slot,
            PoseStack poseStack,
            VertexConsumer consumer,
            int light,
            int overlay,
            float limbSwing,
            float limbSwingAmount,
            float netHeadYawDeg,
            float headPitchDeg,
            boolean sneaking
    );

    default void setStealthForce(boolean active) {}
}
