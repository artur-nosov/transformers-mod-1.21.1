package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public class BassChargeModel extends LegacyModelBase {
    public LegacyModelRenderer shape1;
    public LegacyModelRenderer shape2;
    public LegacyModelRenderer shape3;
    public LegacyModelRenderer shape4;
    public LegacyModelRenderer shape5;
    public LegacyModelRenderer shape6;
    public LegacyModelRenderer shape7;
    public LegacyModelRenderer shape8;

    public BassChargeModel() {
        textureWidth = 16;
        textureHeight = 8;
        shape5 = new LegacyModelRenderer(this, 0, 0);
        shape5.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape5.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape5, 0.0F, 0.0F, 3.141592653589793F);
        shape4 = new LegacyModelRenderer(this, 0, 0);
        shape4.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape4.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape4, 0.0F, 0.0F, 2.356194490192345F);
        shape2 = new LegacyModelRenderer(this, 0, 0);
        shape2.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape2.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape2, 0.0F, 0.0F, 0.7853981633974483F);
        shape7 = new LegacyModelRenderer(this, 0, 0);
        shape7.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape7.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape7, 0.0F, 0.0F, 4.71238898038469F);
        shape6 = new LegacyModelRenderer(this, 0, 0);
        shape6.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape6.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape6, 0.0F, 0.0F, 3.9269908169872414F);
        shape3 = new LegacyModelRenderer(this, 0, 0);
        shape3.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape3.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape3, 0.0F, 0.0F, 1.5707963267948966F);
        shape1 = new LegacyModelRenderer(this, 0, 0);
        shape1.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape1.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        shape8 = new LegacyModelRenderer(this, 0, 0);
        shape8.setRotationPoint(0.0F, 0.0F, 0.0F);
        shape8.addBox(-2.5F, -6.0F, -0.5F, 5, 1, 1, 0.0F);
        setRotateAngle(shape8, 0.0F, 0.0F, 5.497787143782138F);
        shape1.addChild(shape5);
        shape1.addChild(shape4);
        shape1.addChild(shape2);
        shape1.addChild(shape7);
        shape1.addChild(shape6);
        shape1.addChild(shape3);
        shape1.addChild(shape8);

        setInitPose();
    }

    public void renderAll(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int argbColor) {
        setToInitPose();
        shape1.render(poseStack, consumer, light, overlay, argbColor, 0.0625F);
    }
}
