package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/**
 * 3D Transformium Seed model ported from 1.7.10 ModelTransformiumSeed.
 */
public class TransformiumSeedModel extends LegacyModelBase {
    public LegacyModelRenderer shape1;
    public LegacyModelRenderer shape2;
    public LegacyModelRenderer shape3;
    public LegacyModelRenderer shape4;
    public LegacyModelRenderer shape5;
    public LegacyModelRenderer shape6;
    public LegacyModelRenderer shape7;
    public LegacyModelRenderer wingA;
    public LegacyModelRenderer wingB;
    public LegacyModelRenderer wingC;
    public LegacyModelRenderer wingD;
    public LegacyModelRenderer antenna;

    public TransformiumSeedModel() {
        textureWidth = 64;
        textureHeight = 32;

        shape1 = new LegacyModelRenderer(this, 0, 0);
        shape1.setRotationPoint(0.0F, 4.0F, 0.0F);
        shape1.addBox(-1.0F, 0.0F, -1.0F, 2, 1, 2, 0.0F);

        shape2 = new LegacyModelRenderer(this, 0, 3);
        shape2.setRotationPoint(0.0F, 5.0F, 0.0F);
        shape2.addBox(-1.5F, 0.0F, -1.5F, 3, 6, 3, 0.0F);

        shape5 = new LegacyModelRenderer(this, 0, 19);
        shape5.setRotationPoint(0.0F, 6.0F, 0.0F);
        shape5.addBox(-2.0F, 0.0F, -2.0F, 4, 1, 4, 0.0F);

        antenna = new LegacyModelRenderer(this, 14, 7);
        antenna.setRotationPoint(0.0F, 12.5F, 0.0F);
        antenna.addBox(-0.5F, 0.0F, -0.5F, 1, 4, 1, 0.0F);

        shape6 = new LegacyModelRenderer(this, 8, 8);
        shape6.setRotationPoint(0.0F, 14.0F, 0.0F);
        shape6.addBox(-0.5F, -0.5F, -2.0F, 1, 2, 4, 0.0F);
        setRotateAngle(shape6, 0.0F, 1.5707963267948966F, 0.0F);

        shape7 = new LegacyModelRenderer(this, 8, 8);
        shape7.setRotationPoint(0.0F, 14.0F, 0.0F);
        shape7.addBox(-0.5F, -0.5F, -2.0F, 1, 2, 4, 0.0F);

        wingA = new LegacyModelRenderer(this, 12, 0);
        wingA.setRotationPoint(0.0F, 14.0F, -1.5F);
        wingA.addBox(-1.0F, -5.0F, -0.5F, 2, 6, 1, 0.0F);
        setRotateAngle(wingA, 0.06981317007977318F, 0.0F, 0.0F);

        wingB = new LegacyModelRenderer(this, 18, 0);
        wingB.setRotationPoint(-1.5F, 14.0F, 0.0F);
        wingB.addBox(-0.5F, -5.0F, -1.0F, 1, 6, 2, 0.0F);
        setRotateAngle(wingB, 0.0F, 0.0F, -0.06981317007977318F);

        shape4 = new LegacyModelRenderer(this, 0, 19);
        shape4.setRotationPoint(0.0F, 8.0F, 0.0F);
        shape4.addBox(-2.0F, 0.0F, -2.0F, 4, 1, 4, 0.0F);

        shape3 = new LegacyModelRenderer(this, 0, 12);
        shape3.setRotationPoint(0.0F, 11.0F, 0.0F);
        shape3.addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2, 0.0F);

        wingC = new LegacyModelRenderer(this, 24, 0);
        wingC.setRotationPoint(0.0F, 14.0F, 1.5F);
        wingC.addBox(-1.0F, -5.0F, -0.5F, 2, 6, 1, 0.0F);
        setRotateAngle(wingC, -0.06981317007977318F, 0.0F, 0.0F);

        wingD = new LegacyModelRenderer(this, 30, 0);
        wingD.setRotationPoint(1.5F, 14.0F, 0.0F);
        wingD.addBox(-0.5F, -5.0F, -1.0F, 1, 6, 2, 0.0F);
        setRotateAngle(wingD, 0.0F, 0.0F, 0.06981317007977318F);

        setInitPose();
    }

    public void renderSeed(float openProgress, PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        setToInitPose();
        float t = Mth.clamp(openProgress, 0.0F, 1.0F);
        float inv = 1.0F - t;
        float wingAngle = 0.06981317F * inv + (float) (Math.PI / 2.0) * t;

        setRotateAngle(wingA, wingAngle, 0.0F, 0.0F);
        setRotateAngle(wingB, 0.0F, 0.0F, -wingAngle);
        setRotateAngle(wingC, -wingAngle, 0.0F, 0.0F);
        setRotateAngle(wingD, 0.0F, 0.0F, wingAngle);
        antenna.setRotationPoint(0.0F, 12.5F + t * 3.5F, 0.0F);

        poseStack.pushPose();
        poseStack.translate(0.0F, -0.85F, 0.0F);
        poseStack.scale(1.3F, 1.3F, 1.3F);

        float scale = 0.0625F;
        shape1.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        shape2.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        shape5.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        antenna.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        shape6.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        shape7.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        wingA.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        wingB.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        shape4.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        shape3.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        wingC.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);
        wingD.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, scale);

        poseStack.popPose();
    }
}
