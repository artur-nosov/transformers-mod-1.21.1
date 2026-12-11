package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public class EnergonProcessorModel extends LegacyModelBase {
    public LegacyModelRenderer shape1;
    public LegacyModelRenderer shape2;
    public LegacyModelRenderer shape2_1;
    public LegacyModelRenderer shape2_2;
    public LegacyModelRenderer shape1_1;
    public LegacyModelRenderer shape7;
    public LegacyModelRenderer shape12;
    public LegacyModelRenderer shape1_2;
    public LegacyModelRenderer shape14;
    public LegacyModelRenderer shape14_1;
    public LegacyModelRenderer shape16;
    public LegacyModelRenderer shape16_1;
    public LegacyModelRenderer shape20;
    public LegacyModelRenderer shape20_1;
    public LegacyModelRenderer rotatingrod_top;
    public LegacyModelRenderer shape2_3;
    public LegacyModelRenderer rotatechamber_base;
    public LegacyModelRenderer shape27;
    public LegacyModelRenderer shape27_1;
    public LegacyModelRenderer shape27_2;
    public LegacyModelRenderer shape27_3;
    public LegacyModelRenderer flap1;
    public LegacyModelRenderer flap2;
    public LegacyModelRenderer shape31;
    public LegacyModelRenderer rotatechamber_1;
    public LegacyModelRenderer rotatechamber_2;
    public LegacyModelRenderer rotatechamber_3;

    public EnergonProcessorModel() {
        textureWidth = 64;
        textureHeight = 64;
        flap1 = new LegacyModelRenderer(this, 43, 50);
        flap1.setRotationPoint(0.0F, -9.0F, 0.0F);
        flap1.addBox(-1.5F, -0.2F, 0.2F, 3, 7, 1, 0.0F);
        shape14 = new LegacyModelRenderer(this, 0, 26);
        shape14.setRotationPoint(-5.0F, 12.6F, 6.0F);
        shape14.addBox(-10.0F, 0.0F, 0.0F, 10, 2, 5, 0.0F);
        setRotateAngle(shape14, 0.6457718232379019F, 3.141592653589793F, 0.0F);
        shape27 = new LegacyModelRenderer(this, 0, 0);
        shape27.setRotationPoint(3.0F, 12.6F, -5.0F);
        shape27.addBox(0.0F, 0.0F, -1.0F, 1, 1, 1, 0.0F);
        shape27_1 = new LegacyModelRenderer(this, 0, 0);
        shape27_1.setRotationPoint(3.0F, 12.6F, 5.0F);
        shape27_1.addBox(0.0F, 0.0F, 0.0F, 1, 1, 1, 0.0F);
        shape12 = new LegacyModelRenderer(this, 0, 52);
        shape12.setRotationPoint(0.0F, 10.3F, 0.0F);
        shape12.addBox(-1.5F, 0.0F, -1.5F, 3, 8, 3, 0.0F);
        shape2_1 = new LegacyModelRenderer(this, 36, 32);
        shape2_1.setRotationPoint(0.0F, 14.0F, 0.0F);
        shape2_1.addBox(8.0F, -0.4F, -1.0F, 2, 11, 2, 0.0F);
        setRotateAngle(shape2_1, -0.017453292519943295F, 0.7853981633974483F, -0.017453292519943295F);
        shape1 = new LegacyModelRenderer(this, 0, 50);
        shape1.setRotationPoint(-6.5F, 23.0F, -6.5F);
        shape1.addBox(0.0F, 0.0F, 0.0F, 13, 1, 13, 0.0F);
        shape20 = new LegacyModelRenderer(this, 0, 18);
        shape20.setRotationPoint(1.0F, 10.0F, -2.0F);
        shape20.addBox(1.0F, -5.0F, 0.0F, 2, 4, 4, 0.0F);
        setRotateAngle(shape20, 0.0F, 0.0F, 0.7330382858376184F);
        rotatechamber_base = new LegacyModelRenderer(this, 0, 11);
        rotatechamber_base.setRotationPoint(0.0F, 14.9F, 0.0F);
        rotatechamber_base.addBox(-6.0F, 0.0F, -2.0F, 12, 3, 4, 0.0F);
        shape20_1 = new LegacyModelRenderer(this, 0, 18);
        shape20_1.setRotationPoint(-1.0F, 10.0F, -2.0F);
        shape20_1.addBox(-3.0F, -5.0F, 0.0F, 2, 4, 4, 0.0F);
        setRotateAngle(shape20_1, 0.0F, 0.0F, -0.7330382858376184F);
        rotatechamber_2 = new LegacyModelRenderer(this, 0, 11);
        rotatechamber_2.setRotationPoint(0.0F, 0.0F, 0.0F);
        rotatechamber_2.addBox(-6.0F, 0.0F, -2.0F, 12, 3, 4, 0.0F);
        setRotateAngle(rotatechamber_2, 0.0F, 1.5707963267948966F, 0.0F);
        shape14_1 = new LegacyModelRenderer(this, 0, 26);
        shape14_1.setRotationPoint(-5.0F, 12.6F, -6.0F);
        shape14_1.addBox(0.0F, 0.0F, 0.0F, 10, 2, 5, 0.0F);
        setRotateAngle(shape14_1, 0.6457718232379019F, 0.0F, 0.0F);
        shape7 = new LegacyModelRenderer(this, 0, 33);
        shape7.setRotationPoint(-6.0F, 18.5F, -6.0F);
        shape7.addBox(0.0F, 0.0F, 0.0F, 12, 5, 12, 0.0F);
        shape27_2 = new LegacyModelRenderer(this, 0, 0);
        shape27_2.setRotationPoint(-3.0F, 12.6F, 5.0F);
        shape27_2.addBox(-1.0F, 0.0F, 0.0F, 1, 1, 1, 0.0F);
        shape1_2 = new LegacyModelRenderer(this, 0, 50);
        shape1_2.setRotationPoint(-6.5F, 13.6F, -6.5F);
        shape1_2.addBox(0.0F, 0.0F, 0.0F, 13, 1, 13, 0.0F);
        shape1_1 = new LegacyModelRenderer(this, 0, 50);
        shape1_1.setRotationPoint(-6.5F, 18.0F, -6.5F);
        shape1_1.addBox(0.0F, 0.0F, 0.0F, 13, 1, 13, 0.0F);
        rotatechamber_3 = new LegacyModelRenderer(this, 0, 11);
        rotatechamber_3.setRotationPoint(0.0F, 0.0F, 0.0F);
        rotatechamber_3.addBox(-6.0F, 0.0F, -2.0F, 12, 3, 4, 0.0F);
        setRotateAngle(rotatechamber_3, 0.0F, -0.7853981633974483F, 0.0F);
        shape2_2 = new LegacyModelRenderer(this, 36, 32);
        shape2_2.setRotationPoint(0.0F, 14.0F, 0.0F);
        shape2_2.addBox(8.0F, -0.4F, -1.0F, 2, 11, 2, 0.0F);
        setRotateAngle(shape2_2, 0.017453292519943295F, 2.356194490192345F, 0.017453292519943295F);
        shape31 = new LegacyModelRenderer(this, 0, 33);
        shape31.setRotationPoint(0.0F, -10.0F, 0.0F);
        shape31.addBox(-1.0F, 0.0F, -1.0F, 2, 2, 2, 0.0F);
        flap2 = new LegacyModelRenderer(this, 43, 50);
        flap2.setRotationPoint(0.0F, -9.0F, 0.0F);
        flap2.addBox(-1.5F, -0.2F, 0.2F, 3, 7, 1, 0.0F);
        setRotateAngle(flap2, 0.0F, -3.141592653589793F, 0.0F);
        shape16_1 = new LegacyModelRenderer(this, 0, 37);
        shape16_1.setRotationPoint(-4.0F, 10.2F, -2.0F);
        shape16_1.addBox(-1.0F, 0.0F, 0.0F, 1, 4, 4, 0.0F);
        setRotateAngle(shape16_1, 0.0F, 0.0F, 0.33161255787892263F);
        rotatingrod_top = new LegacyModelRenderer(this, 39, 53);
        rotatingrod_top.setRotationPoint(0.0F, 11.0F, 0.0F);
        rotatingrod_top.addBox(-0.5F, -9.0F, -0.5F, 1, 9, 1, 0.0F);
        shape27_3 = new LegacyModelRenderer(this, 0, 0);
        shape27_3.setRotationPoint(-3.0F, 12.6F, -5.0F);
        shape27_3.addBox(-1.0F, 0.0F, -1.0F, 1, 1, 1, 0.0F);
        shape16 = new LegacyModelRenderer(this, 0, 37);
        shape16.mirror = true;
        shape16.setRotationPoint(4.0F, 10.2F, -2.0F);
        shape16.addBox(0.0F, 0.0F, 0.0F, 1, 4, 4, 0.0F);
        setRotateAngle(shape16, 0.0F, 0.0F, -0.33161255787892263F);
        rotatechamber_1 = new LegacyModelRenderer(this, 0, 11);
        rotatechamber_1.setRotationPoint(0.0F, 0.0F, 0.0F);
        rotatechamber_1.addBox(-6.0F, 0.0F, -2.0F, 12, 3, 4, 0.0F);
        setRotateAngle(rotatechamber_1, 0.0F, 0.7853981633974483F, 0.0F);
        shape2 = new LegacyModelRenderer(this, 36, 32);
        shape2.setRotationPoint(0.0F, 14.0F, 0.0F);
        shape2.addBox(8.0F, -0.4F, -1.0F, 2, 11, 2, 0.0F);
        setRotateAngle(shape2, -0.017453292519943295F, -2.356194490192345F, 0.017453292519943295F);
        shape2_3 = new LegacyModelRenderer(this, 36, 32);
        shape2_3.setRotationPoint(0.0F, 14.0F, 0.0F);
        shape2_3.addBox(8.0F, -0.4F, -1.0F, 2, 11, 2, 0.0F);
        setRotateAngle(shape2_3, 0.017453292519943295F, -0.7853981633974483F, -0.017453292519943295F);
        rotatingrod_top.addChild(flap1);
        rotatechamber_base.addChild(rotatechamber_2);
        rotatechamber_base.addChild(rotatechamber_3);
        rotatingrod_top.addChild(shape31);
        rotatingrod_top.addChild(flap2);
        rotatechamber_base.addChild(rotatechamber_1);

        setInitPose();
    }

    public void renderMachine(float animTimer, float animBurnTime, PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        setToInitPose();
        rotatingrod_top.rotateAngleY = animBurnTime * animTimer * 0.25F + animTimer * 4.0F;
        rotatingrod_top.rotationPointY = 11.0F + animTimer * 4.0F;
        flap1.rotateAngleX = (PI / 2.0F) * animTimer * 0.9F;
        flap2.rotateAngleX = (PI / 2.0F) * animTimer * 0.9F;
        rotatechamber_base.rotateAngleY = -animBurnTime * animTimer * 0.15F - animTimer * 4.0F;

        LegacyModelRenderer[] roots = {
                shape14, shape27, shape27_1, shape12, shape2_1, shape1, shape20,
                rotatechamber_base, shape20_1, shape14_1, shape7, shape27_2,
                shape1_2, shape1_1, shape2_2, shape16_1, rotatingrod_top,
                shape27_3, shape16, shape2, shape2_3
        };
        for (LegacyModelRenderer r : roots) {
            r.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, 0.0625F);
        }
    }
}