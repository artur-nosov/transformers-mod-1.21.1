package com.craft.transformers.client.model.legacy;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Drop-in modern 1.21.1 PoseStack/VertexConsumer replacement for 1.7.10 ModelBase + MowzieModelBase.
 */
public class LegacyModelBase {
    public static final float PI = (float) Math.PI;

    public int textureWidth = 64;
    public int textureHeight = 32;
    protected final List<LegacyModelRenderer> parts = new ArrayList<>();

    public void addPart(LegacyModelRenderer part) {
        parts.add(part);
    }

    protected void setInitPose() {
        for (LegacyModelRenderer part : parts) {
            part.setInitValuesToCurrentPose();
        }
    }

    public void setToInitPose() {
        for (LegacyModelRenderer part : parts) {
            part.setCurrentPoseToInitValues();
        }
    }

    public void setRotateAngle(LegacyModelRenderer model, float x, float y, float z) {
        model.rotateAngleX = x;
        model.rotateAngleY = y;
        model.rotateAngleZ = z;
    }

    public void faceTarget(LegacyModelRenderer box, float divider, float netHeadYawDeg, float headPitchDeg) {
        box.rotateAngleY += (netHeadYawDeg / (180.0F / PI)) / divider;
        box.rotateAngleX += (headPitchDeg / (180.0F / PI)) / divider;
    }

    public void walk(LegacyModelRenderer box, float speed, float degree, boolean invert, float offset, float weight, float f, float f1) {
        int inv = invert ? -1 : 1;
        box.rotateAngleX += Mth.cos(f * speed + offset) * degree * inv * f1 + weight * f1;
    }

    public void flap(LegacyModelRenderer box, float speed, float degree, boolean invert, float offset, float weight, float f, float f1) {
        int inv = invert ? -1 : 1;
        box.rotateAngleZ += Mth.cos(f * speed + offset) * degree * inv * f1 + weight * f1;
    }

    public void swing(LegacyModelRenderer box, float speed, float degree, boolean invert, float offset, float weight, float f, float f1) {
        int inv = invert ? -1 : 1;
        box.rotateAngleY += Mth.cos(f * speed + offset) * degree * inv * f1 + weight * f1;
    }

    public void bob(LegacyModelRenderer box, float speed, float degree, boolean bounce, float f, float f1) {
        float bob = bounce
                ? -Mth.abs(Mth.sin(f * speed) * f1 * degree)
                : (Mth.sin(f * speed) * f1 * degree - f1 * degree);
        box.rotationPointY += bob;
    }

    protected void rotateTo(LegacyModelRenderer rotating, LegacyModelRenderer to, float progress) {
        rotating.rotateAngleX += (to.rotateAngleX - rotating.rotateAngleX) * progress;
        rotating.rotateAngleY += (to.rotateAngleY - rotating.rotateAngleY) * progress;
        rotating.rotateAngleZ += (to.rotateAngleZ - rotating.rotateAngleZ) * progress;

        rotating.offsetX += (to.offsetX - rotating.offsetX) * progress;
        rotating.offsetY += (to.offsetY - rotating.offsetY) * progress;
        rotating.offsetZ += (to.offsetZ - rotating.offsetZ) * progress;

        rotating.rotationPointX += (to.rotationPointX - rotating.rotationPointX) * progress;
        rotating.rotationPointY += (to.rotationPointY - rotating.rotationPointY) * progress;
        rotating.rotationPointZ += (to.rotationPointZ - rotating.rotationPointZ) * progress;
    }
}
