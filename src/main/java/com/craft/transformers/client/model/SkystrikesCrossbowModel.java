package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public class SkystrikesCrossbowModel extends LegacyModelBase {
    public LegacyModelRenderer handle;
    public LegacyModelRenderer bottomEdge1;
    public LegacyModelRenderer bottomEdge2;
    public LegacyModelRenderer upperEdge1;
    public LegacyModelRenderer upperEdge2;
    public LegacyModelRenderer missile1;
    public LegacyModelRenderer missile2;
    public LegacyModelRenderer missile3;
    public LegacyModelRenderer missile4;
    public LegacyModelRenderer missile5;
    public LegacyModelRenderer missile6;
    public LegacyModelRenderer missile7;

    public SkystrikesCrossbowModel() {
        textureWidth = 64;
        textureHeight = 64;

        handle = new LegacyModelRenderer(this, 0, 0);
        handle.addBox(-1F, -1F, -9F, 2, 2, 15);
        handle.setRotationPoint(0F, -1F, 0F);
        handle.mirror = true;
        setRotateAngle(handle, 0F, 0F, 0F);

        bottomEdge1 = new LegacyModelRenderer(this, 19, 7);
        bottomEdge1.addBox(-1F, 0F, -1F, 2, 5, 2);
        bottomEdge1.setRotationPoint(0F, -0.4F, -8F);
        bottomEdge1.mirror = true;
        setRotateAngle(bottomEdge1, 0.4014257F, 0F, 0F);

        bottomEdge2 = new LegacyModelRenderer(this, 19, 7);
        bottomEdge2.addBox(-1F, 0F, -1F, 2, 5, 2);
        bottomEdge2.setRotationPoint(0F, 3.8F, -6.5F);
        bottomEdge2.mirror = true;
        setRotateAngle(bottomEdge2, 1.047198F, 0F, 0F);

        upperEdge1 = new LegacyModelRenderer(this, 19, 0);
        upperEdge1.addBox(-1F, -5F, -1F, 2, 5, 2);
        upperEdge1.setRotationPoint(0F, -1.6F, -8F);
        upperEdge1.mirror = true;
        setRotateAngle(upperEdge1, -0.4014257F, 0F, 0F);

        upperEdge2 = new LegacyModelRenderer(this, 27, 7);
        upperEdge2.addBox(-1F, -5F, -1F, 2, 5, 2);
        upperEdge2.setRotationPoint(0F, -5.8F, -6.5F);
        upperEdge2.mirror = true;
        setRotateAngle(upperEdge2, -1.047198F, 0F, 0F);

        missile1 = new LegacyModelRenderer(this, 0, 0);
        missile1.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile1.setRotationPoint(-1.5F, -1F, -1F);
        missile1.mirror = true;

        missile2 = new LegacyModelRenderer(this, 0, 0);
        missile2.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile2.setRotationPoint(1.5F, -1F, -1F);
        missile2.mirror = true;

        missile3 = new LegacyModelRenderer(this, 0, 0);
        missile3.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile3.setRotationPoint(0F, -1F, -5F);
        missile3.mirror = true;

        missile4 = new LegacyModelRenderer(this, 0, 0);
        missile4.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile4.setRotationPoint(0F, 2F, -4F);
        missile4.mirror = true;

        missile5 = new LegacyModelRenderer(this, 0, 0);
        missile5.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile5.setRotationPoint(0F, 5F, -2F);
        missile5.mirror = true;

        missile6 = new LegacyModelRenderer(this, 0, 0);
        missile6.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile6.setRotationPoint(0F, -4F, -4F);
        missile6.mirror = true;

        missile7 = new LegacyModelRenderer(this, 0, 0);
        missile7.addBox(-0.5F, -0.5F, -6F, 1, 1, 6);
        missile7.setRotationPoint(0F, -7F, -2F);
        missile7.mirror = true;

        for (LegacyModelRenderer child : new LegacyModelRenderer[]{
                bottomEdge1, bottomEdge2, upperEdge1, upperEdge2,
                missile1, missile2, missile3, missile4, missile5, missile6, missile7
        }) {
            child.rotationPointX -= handle.rotationPointX;
            child.rotationPointY -= handle.rotationPointY;
            child.rotationPointZ -= handle.rotationPointZ;
            handle.addChild(child);
        }

        setInitPose();
    }

    public void renderAll(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        renderAll(true, poseStack, consumer, light, overlay);
    }

    public void renderAll(boolean blueMode, PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        setToInitPose();
        handle.rotateAngleZ = blueMode ? (PI / 2.0F) : 0.0F;
        handle.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, 0.0625F);
    }
}
