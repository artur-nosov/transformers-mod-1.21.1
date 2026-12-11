package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.BassChargeModel;
import com.craft.transformers.client.model.MissileModel;
import com.craft.transformers.transformer.BassChargeEntity;
import com.craft.transformers.transformer.EnergonLaserEntity;
import com.craft.transformers.transformer.TankShellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class TransformerProjectileRenderers {

    public static class TankShellRenderer extends EntityRenderer<TankShellEntity> {
        private static final ResourceLocation SHELL_TEXTURE =
                ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/tank_shell.png");
        private final MissileModel model = new MissileModel();

        public TankShellRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(TankShellEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buf, int packedLight) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) - 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            poseStack.scale(0.85F, 0.85F, 0.85F);

            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(SHELL_TEXTURE));
            model.renderMissile(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            super.render(entity, entityYaw, partialTick, poseStack, buf, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(TankShellEntity entity) {
            return SHELL_TEXTURE;
        }
    }

    public static class EnergonLaserRenderer extends EntityRenderer<EnergonLaserEntity> {
        private static final ResourceLocation WHITE_TEX =
                ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/laser.png");

        public EnergonLaserRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(EnergonLaserEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buf, int packedLight) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) - 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));

            int rgb = entity.getRgbColor();
            float r = ((rgb >> 16) & 0xFF) / 255.0F;
            float g = ((rgb >> 8) & 0xFF) / 255.0F;
            float b = (rgb & 0xFF) / 255.0F;

            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
            PoseStack.Pose pose = poseStack.last();
            Matrix4f mat = pose.pose();

            float halfLen = entity.isPiercing() ? 0.85F : 0.55F;
            float halfW = entity.isPiercing() ? 0.09F : 0.07F;

            // Crossed glowing laser planes along X axis
            drawQuad(vc, mat, pose, -halfLen, -halfW, 0, halfLen, halfW, 0, r, g, b, 0.95F);
            drawQuad(vc, mat, pose, -halfLen, 0, -halfW, halfLen, 0, halfW, r, g, b, 0.95F);

            poseStack.popPose();
            super.render(entity, entityYaw, partialTick, poseStack, buf, packedLight);
        }

        private static void drawQuad(
                VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                float x1, float y1, float z1, float x2, float y2, float z2,
                float r, float g, float b, float a
        ) {
            vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            vc.addVertex(mat, x2, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            vc.addVertex(mat, x1, y2, z2).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);

            // Reverse winding so laser beam is visible from all angles
            vc.addVertex(mat, x1, y2, z2).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
            vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
            vc.addVertex(mat, x2, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
            vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, -1, 0);
        }

        @Override
        public ResourceLocation getTextureLocation(EnergonLaserEntity entity) {
            return WHITE_TEX;
        }
    }

    public static class BassChargeRenderer extends EntityRenderer<BassChargeEntity> {
        private static final ResourceLocation WHITE_TEX =
                ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/laser.png");
        private final BassChargeModel model = new BassChargeModel();

        public BassChargeRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(BassChargeEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buf, int packedLight) {
            float age = entity.tickCount + partialTick;
            float scale = 0.25F + age * 0.14F;
            float alpha = Mth.clamp((20.0F - age) / 20.0F, 0.05F, 1.0F);
            int argb = ((int) (alpha * 255.0F) << 24) | 0x7091FF;

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
            poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
            poseStack.scale(scale, scale, scale);

            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
            model.renderAll(poseStack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb);
            poseStack.popPose();
            super.render(entity, entityYaw, partialTick, poseStack, buf, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(BassChargeEntity entity) {
            return WHITE_TEX;
        }
    }

    private TransformerProjectileRenderers() {}
}
