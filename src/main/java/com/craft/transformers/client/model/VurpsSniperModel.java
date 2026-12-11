package com.craft.transformers.client.model;

import com.craft.transformers.client.model.legacy.LegacyModelBase;
import com.craft.transformers.client.model.legacy.LegacyModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public class VurpsSniperModel extends LegacyModelBase {
    public LegacyModelRenderer middlePiece;
    public LegacyModelRenderer handle;
    public LegacyModelRenderer backPiece1;
    public LegacyModelRenderer backPiece2;
    public LegacyModelRenderer bottomPiece1;
    public LegacyModelRenderer upperPiece1;
    public LegacyModelRenderer bottomPiece2;
    public LegacyModelRenderer muzzle;
    public LegacyModelRenderer scopeholda;
    public LegacyModelRenderer bodypart2;
    public LegacyModelRenderer barrellower;
    public LegacyModelRenderer barrel;
    public LegacyModelRenderer monitorA;
    public LegacyModelRenderer monitorB;
    public LegacyModelRenderer scope;
    public LegacyModelRenderer scopeholdB;
    public LegacyModelRenderer ammo;

    public VurpsSniperModel() {
        textureWidth = 64;
        textureHeight = 32;
        backPiece2 = new LegacyModelRenderer(this, 11, 0);
        backPiece2.setRotationPoint(0.0F, -1.4F, 8.0F);
        backPiece2.addBox(-0.5F, -1.0F, -0.5F, 1, 3, 2, 0.0F);
        bodypart2 = new LegacyModelRenderer(this, 11, 17);
        bodypart2.setRotationPoint(0.0F, -0.6F, -4.8F);
        bodypart2.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 4, 0.0F);
        setRotateAngle(bodypart2, 0.0F, 0.0F, 0.7853981633974483F);
        monitorA = new LegacyModelRenderer(this, 12, 11);
        monitorA.setRotationPoint(0.0F, -4.05F, -1.4F);
        monitorA.addBox(-1.0F, 0.0F, 0.0F, 2, 2, 3, 0.0F);
        muzzle = new LegacyModelRenderer(this, 26, 0);
        muzzle.setRotationPoint(0.0F, -1.5F, -2.0F);
        muzzle.addBox(-1.0F, -1.0F, -11.0F, 2, 3, 2, 0.0F);
        scopeholdB = new LegacyModelRenderer(this, 24, 5);
        scopeholdB.setRotationPoint(1.5F, -2.0F, 3.0F);
        scopeholdB.addBox(-0.5F, -1.5F, -6.0F, 1, 1, 1, 0.0F);
        setRotateAngle(scopeholdB, 0.0F, 0.0F, -0.6981317007977318F);
        bottomPiece1 = new LegacyModelRenderer(this, 0, 17);
        bottomPiece1.setRotationPoint(-1.0F, -0.3F, 0.0F);
        bottomPiece1.addBox(-0.5F, -0.5F, -9.0F, 1, 1, 9, 0.0F);
        setRotateAngle(bottomPiece1, 0.0F, 0.0F, 1.0471975511965976F);
        scope = new LegacyModelRenderer(this, 24, 8);
        scope.setRotationPoint(1.5F, -2.0F, 3.0F);
        scope.addBox(-0.5F, -0.5F, -7.0F, 1, 1, 7, 0.0F);
        setRotateAngle(scope, 0.0F, 0.0F, -0.6981317007977318F);
        barrellower = new LegacyModelRenderer(this, 11, 5);
        barrellower.setRotationPoint(0.0F, -1.5F, -2.0F);
        barrellower.addBox(-0.5F, 0.8F, -10.0F, 1, 1, 11, 0.0F);
        upperPiece1 = new LegacyModelRenderer(this, 42, 17);
        upperPiece1.setRotationPoint(0.0F, -2.0F, 0.0F);
        upperPiece1.addBox(-0.5F, -0.5F, -9.0F, 1, 1, 9, 0.0F);
        scopeholda = new LegacyModelRenderer(this, 24, 5);
        scopeholda.setRotationPoint(1.5F, -2.0F, 3.0F);
        scopeholda.addBox(-0.5F, -1.5F, -3.0F, 1, 1, 1, 0.0F);
        setRotateAngle(scopeholda, 0.0F, 0.0F, -0.6981317007977318F);
        ammo = new LegacyModelRenderer(this, 0, 16);
        ammo.setRotationPoint(0.0F, 0.3F, -3.0F);
        ammo.addBox(-0.5F, -0.7F, 0.0F, 1, 3, 2, 0.0F);
        setRotateAngle(ammo, -0.2617993877991494F, 0.0F, 0.0F);
        barrel = new LegacyModelRenderer(this, 6, 0);
        barrel.setRotationPoint(0.0F, -1.5F, -3.0F);
        barrel.addBox(-0.5F, -0.5F, -11.0F, 1, 1, 16, 0.0F);
        monitorB = new LegacyModelRenderer(this, 0, 11);
        monitorB.setRotationPoint(0.0F, -4.3F, -4.2F);
        monitorB.addBox(-1.0F, 0.0F, 0.0F, 2, 2, 3, 0.0F);
        setRotateAngle(monitorB, -0.08936085770210968F, 0.0F, 0.0F);
        middlePiece = new LegacyModelRenderer(this, 0, 0);
        middlePiece.setRotationPoint(0.0F, -1.0F, 5.0F);
        middlePiece.addBox(-1.0F, -1.0F, -7.0F, 2, 2, 7, 0.0F);
        bottomPiece2 = new LegacyModelRenderer(this, 0, 17);
        bottomPiece2.setRotationPoint(1.0F, -0.3F, 0.0F);
        bottomPiece2.addBox(-0.5F, -0.5F, -9.0F, 1, 1, 9, 0.0F);
        setRotateAngle(bottomPiece2, 0.0F, 0.0F, -1.0471975511965976F);
        handle = new LegacyModelRenderer(this, 0, 0);
        handle.setRotationPoint(0.0F, -0.45F, 3.0F);
        handle.addBox(-0.5F, 0.0F, -1.0F, 1, 3, 2, 0.0F);
        setRotateAngle(handle, 0.4553564018453205F, 0.0F, 0.0F);
        backPiece1 = new LegacyModelRenderer(this, 14, 2);
        backPiece1.setRotationPoint(0.0F, -1.4F, 5.0F);
        backPiece1.addBox(-0.5F, -0.5F, -0.5F, 1, 1, 3, 0.0F);

        setInitPose();
    }

    public void renderAll(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        setToInitPose();
        float f5 = 0.0625F;
        backPiece2.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        bodypart2.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        monitorA.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        muzzle.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        scopeholdB.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        bottomPiece1.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        scope.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        barrellower.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        upperPiece1.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        scopeholda.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        ammo.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        barrel.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        monitorB.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        middlePiece.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        bottomPiece2.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        handle.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
        backPiece1.render(poseStack, consumer, light, overlay, 0xFFFFFFFF, f5);
    }
}
