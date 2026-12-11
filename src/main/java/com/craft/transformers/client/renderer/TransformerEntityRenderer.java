package com.craft.transformers.client.renderer;

import com.craft.transformers.client.model.ITransformerSuitModel;
import com.craft.transformers.transformer.TransformerEntity;
import com.craft.transformers.transformer.TransformerType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders NPC Transformer entities using their authentic 3D Robot / Vehicle transforming suit models,
 * including optional live primary/secondary color tinting.
 */
public class TransformerEntityRenderer extends EntityRenderer<TransformerEntity> {
    public TransformerEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.65F;
    }

    @Override
    public void render(TransformerEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buf, int packedLight) {
        TransformerType type = entity.getVariant();
        ITransformerSuitModel model = CloudtrapPlayerRenderer.SUIT_MODELS.get(type);
        if (model == null) return;

        float progress = entity.getTransformProgress(partialTick);
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headYaw - bodyYaw);
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float ageInTicks = entity.tickCount + partialTick;
        float limbSwingAmount = Math.min(1.0F, entity.walkAnimation.speed(partialTick));
        float limbSwing = entity.walkAnimation.position(partialTick);

        if (progress > 0.5F) {
            bodyYaw = headYaw;
            if (type != TransformerType.PURGE) {
                netHeadYaw = 0.0F;
            }
        }
        float bankOrTurnRad = Mth.clamp(-Mth.wrapDegrees(headYaw - Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)) * 0.025F, -0.75F, 0.75F);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        float liftY = type.isJet() ? progress * 0.55F : progress * 0.05F;
        poseStack.translate(0.0F, -1.501F + liftY, 0.0F);

        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
        model.setStealthForce(false);

        boolean onGround = entity.onGround();
        if (type.supportsDyeing() && entity.isDyed()) {
            int prim = entity.getPrimaryRgb() >= 0 ? (0xFF000000 | entity.getPrimaryRgb()) : 0xFFFFFFFF;
            int sec = entity.getSecondaryRgb() >= 0 ? (0xFF000000 | entity.getSecondaryRgb()) : 0xFFFFFFFF;
            renderPass(model, type.getBaseTexture(), 0xFFFFFFFF, poseStack, buf, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGround, bankOrTurnRad);
            renderPass(model, type.getPrimaryTexture(), prim, poseStack, buf, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGround, bankOrTurnRad);
            renderPass(model, type.getSecondaryTexture(), sec, poseStack, buf, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGround, bankOrTurnRad);
        } else {
            renderPass(model, type.getTexture(), 0xFFFFFFFF, poseStack, buf, packedLight, overlay,
                    progress, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, onGround, bankOrTurnRad);
        }
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buf, packedLight);
    }

    private static void renderPass(
            ITransformerSuitModel model, ResourceLocation tex, int argb,
            PoseStack poseStack, MultiBufferSource buf, int packedLight, int overlay,
            float progress, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, boolean onGround, float bankOrTurnRad
    ) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(tex));
        model.animateAndRenderFullSuit(
                poseStack, vc, packedLight, overlay, argb,
                progress, limbSwing, limbSwingAmount, ageInTicks,
                netHeadYaw, headPitch, onGround, false, 0.0, false, bankOrTurnRad
        );
    }

    @Override
    public ResourceLocation getTextureLocation(TransformerEntity entity) {
        return entity.getVariant().getTexture();
    }
}
