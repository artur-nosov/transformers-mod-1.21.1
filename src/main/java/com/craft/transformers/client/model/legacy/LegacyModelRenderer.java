package com.craft.transformers.client.model.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Modern 1.21.1 PoseStack + VertexConsumer renderer preserving exact 1.7.10 ModelBox UV unwrapping,
 * mirror winding, rotationPoint / rotateAngle / offset hierarchy, and Mowzie initPose support.
 */
public class LegacyModelRenderer {
    public static int colorOverride = 0xFFFFFFFF;
    private final LegacyModelBase base;
    private int texOffX;
    private int texOffY;
    public float textureWidth;
    public float textureHeight;

    public boolean mirror = false;
    public boolean showModel = true;
    public boolean isHidden = false;

    public float rotationPointX;
    public float rotationPointY;
    public float rotationPointZ;

    public float rotateAngleX;
    public float rotateAngleY;
    public float rotateAngleZ;

    public float offsetX;
    public float offsetY;
    public float offsetZ;

    public float scaleX = 1.0F;
    public float scaleY = 1.0F;
    public float scaleZ = 1.0F;

    public float initRotateAngleX;
    public float initRotateAngleY;
    public float initRotateAngleZ;
    public float initRotationPointX;
    public float initRotationPointY;
    public float initRotationPointZ;
    public float initOffsetX;
    public float initOffsetY;
    public float initOffsetZ;
    private boolean hasInitPose = false;

    private final List<Box> cubeList = new ArrayList<>();
    public final List<LegacyModelRenderer> childModels = new ArrayList<>();

    public LegacyModelRenderer(LegacyModelBase base, int texOffX, int texOffY) {
        this.base = base;
        this.texOffX = texOffX;
        this.texOffY = texOffY;
        this.textureWidth = base.textureWidth;
        this.textureHeight = base.textureHeight;
        base.addPart(this);
    }

    public LegacyModelRenderer(LegacyModelBase base, boolean ignoredBreakable, int texOffX, int texOffY) {
        this(base, texOffX, texOffY);
    }

    public LegacyModelRenderer setTextureSize(int w, int h) {
        // Note: ModelFlamethrower called setTextureSize(512, 512) AFTER addBox(), so in 1.7.10 addBox
        // had already baked quads using base.textureWidth (64x64)! Keeping baked quads matches 1.7.10!
        this.textureWidth = w;
        this.textureHeight = h;
        return this;
    }

    public void setRotationPoint(float x, float y, float z) {
        this.rotationPointX = x;
        this.rotationPointY = y;
        this.rotationPointZ = z;
    }

    public LegacyModelRenderer addBox(float offX, float offY, float offZ, int width, int height, int depth) {
        return addBox(offX, offY, offZ, width, height, depth, 0.0F);
    }

    public LegacyModelRenderer addBox(float offX, float offY, float offZ, int width, int height, int depth, float delta) {
        cubeList.add(new Box(texOffX, texOffY, offX, offY, offZ, width, height, depth, delta, base.textureWidth, base.textureHeight, mirror));
        return this;
    }

    public void addChild(LegacyModelRenderer child) {
        childModels.add(child);
    }

    public void setInitValuesToCurrentPose() {
        initRotateAngleX = rotateAngleX;
        initRotateAngleY = rotateAngleY;
        initRotateAngleZ = rotateAngleZ;
        initRotationPointX = rotationPointX;
        initRotationPointY = rotationPointY;
        initRotationPointZ = rotationPointZ;
        initOffsetX = offsetX;
        initOffsetY = offsetY;
        initOffsetZ = offsetZ;
        hasInitPose = true;
    }

    public void setCurrentPoseToInitValues() {
        if (hasInitPose) {
            rotateAngleX = initRotateAngleX;
            rotateAngleY = initRotateAngleY;
            rotateAngleZ = initRotateAngleZ;
            rotationPointX = initRotationPointX;
            rotationPointY = initRotationPointY;
            rotationPointZ = initRotationPointZ;
            offsetX = initOffsetX;
            offsetY = initOffsetY;
            offsetZ = initOffsetZ;
        }
    }

    public void postRender(PoseStack poseStack, float scale) {
        poseStack.translate(offsetX, offsetY, offsetZ);
        poseStack.translate(rotationPointX * scale, rotationPointY * scale, rotationPointZ * scale);
        if (rotateAngleZ != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotation(rotateAngleZ));
        }
        if (rotateAngleY != 0.0F) {
            poseStack.mulPose(Axis.YP.rotation(rotateAngleY));
        }
        if (rotateAngleX != 0.0F) {
            poseStack.mulPose(Axis.XP.rotation(rotateAngleX));
        }
        if (scaleX != 1.0F || scaleY != 1.0F || scaleZ != 1.0F) {
            poseStack.scale(scaleX, scaleY, scaleZ);
        }
    }

    public void render(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, int argbColor, float scale) {
        if (isHidden || !showModel) {
            return;
        }

        poseStack.pushPose();
        postRender(poseStack, scale);

        int effectiveColor = (argbColor == 0xFFFFFFFF) ? colorOverride : argbColor;
        PoseStack.Pose last = poseStack.last();
        for (Box box : cubeList) {
            box.render(last, consumer, packedLight, packedOverlay, effectiveColor, scale);
        }

        for (LegacyModelRenderer child : childModels) {
            child.render(poseStack, consumer, packedLight, packedOverlay, effectiveColor, scale);
        }

        poseStack.popPose();
    }

    private static final class Vert {
        final float x, y, z, u, v;

        Vert(float x, float y, float z, float u, float v) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.u = u;
            this.v = v;
        }

        Vert withUV(float u, float v) {
            return new Vert(x, y, z, u, v);
        }
    }

    private static final class Quad {
        final Vert[] verts;
        final float nx, ny, nz;

        Quad(Vert[] rawVerts, int u1, int v1, int u2, int v2, float texW, float texH, boolean mirror) {
            float epsU = 0.0F;
            float epsV = 0.0F;
            Vert[] mapped = new Vert[]{
                    rawVerts[0].withUV(u2 / texW - epsU, v1 / texH + epsV),
                    rawVerts[1].withUV(u1 / texW + epsU, v1 / texH + epsV),
                    rawVerts[2].withUV(u1 / texW + epsU, v2 / texH - epsV),
                    rawVerts[3].withUV(u2 / texW - epsU, v2 / texH - epsV)
            };
            if (mirror) {
                this.verts = new Vert[]{mapped[3], mapped[2], mapped[1], mapped[0]};
            } else {
                this.verts = mapped;
            }

            Vector3f e1 = new Vector3f(verts[1].x - verts[0].x, verts[1].y - verts[0].y, verts[1].z - verts[0].z);
            Vector3f e2 = new Vector3f(verts[2].x - verts[1].x, verts[2].y - verts[1].y, verts[2].z - verts[1].z);
            Vector3f cross = e2.cross(e1);
            if (cross.lengthSquared() > 1.0E-6F) {
                cross.normalize();
            } else {
                cross.set(0.0F, 1.0F, 0.0F);
            }
            this.nx = cross.x;
            this.ny = cross.y;
            this.nz = cross.z;
        }
    }

    private static final class Box {
        private final Quad[] quads = new Quad[6];

        Box(int u, int v, float x, float y, float z, int dx, int dy, int dz, float delta, float texW, float texH, boolean mirror) {
            float x2 = x + dx;
            float y2 = y + dy;
            float z2 = z + dz;
            x -= delta;
            y -= delta;
            z -= delta;
            x2 += delta;
            y2 += delta;
            z2 += delta;
            if (mirror) {
                float tmp = x2;
                x2 = x;
                x = tmp;
            }

            Vert v7 = new Vert(x, y, z, 0, 0);
            Vert v0 = new Vert(x2, y, z, 0, 8);
            Vert v1 = new Vert(x2, y2, z, 8, 8);
            Vert v2 = new Vert(x, y2, z, 8, 0);
            Vert v3 = new Vert(x, y, z2, 0, 0);
            Vert v4 = new Vert(x2, y, z2, 0, 8);
            Vert v5 = new Vert(x2, y2, z2, 8, 8);
            Vert v6 = new Vert(x, y2, z2, 8, 0);

            quads[0] = new Quad(new Vert[]{v4, v0, v1, v5}, u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy, texW, texH, mirror);
            quads[1] = new Quad(new Vert[]{v7, v3, v6, v2}, u, v + dz, u + dz, v + dz + dy, texW, texH, mirror);
            quads[2] = new Quad(new Vert[]{v4, v3, v7, v0}, u + dz, v, u + dz + dx, v + dz, texW, texH, mirror);
            quads[3] = new Quad(new Vert[]{v1, v2, v6, v5}, u + dz + dx, v + dz, u + dz + dx + dx, v, texW, texH, mirror);
            quads[4] = new Quad(new Vert[]{v0, v7, v2, v1}, u + dz, v + dz, u + dz + dx, v + dz + dy, texW, texH, mirror);
            quads[5] = new Quad(new Vert[]{v3, v4, v5, v6}, u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy, texW, texH, mirror);
        }

        void render(PoseStack.Pose pose, VertexConsumer consumer, int light, int overlay, int argb, float scale) {
            for (Quad q : quads) {
                for (Vert vt : q.verts) {
                    consumer.addVertex(pose.pose(), vt.x * scale, vt.y * scale, vt.z * scale)
                            .setColor(argb)
                            .setUv(vt.u, vt.v)
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(pose, q.nx, q.ny, q.nz);
                }
            }
        }
    }
}
