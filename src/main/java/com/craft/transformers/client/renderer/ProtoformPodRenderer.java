package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.TransformiumSeedModel;
import com.craft.transformers.meteor.ProtoformPodEntity;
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

/**
 * Renders the descending Cybertronian Protoform Pod as a tumbling glowing capsule.
 */
public class ProtoformPodRenderer extends EntityRenderer<ProtoformPodEntity> {
    private static final ResourceLocation BASE_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/tiles/transformium_seed.png");
    private static final ResourceLocation LIGHTS_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/tiles/transformium_seed_lights.png");

    private final TransformiumSeedModel model = new TransformiumSeedModel();

    public ProtoformPodRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.7F;
    }

    @Override
    public void render(ProtoformPodEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light) {
        float time = entity.tickCount + partialTick;

        poseStack.pushPose();
        poseStack.translate(0.0F, -0.35F, 0.0F);
        poseStack.scale(1.65F, -1.65F, -1.65F);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 9.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(time * 4.5F));

        VertexConsumer baseC = buf.getBuffer(RenderType.entityCutoutNoCull(BASE_TEX));
        model.renderSeed(0.0F, poseStack, baseC, light, OverlayTexture.NO_OVERLAY);

        VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS_TEX));
        model.renderSeed(0.0F, poseStack, lightC, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ProtoformPodEntity entity) {
        return BASE_TEX;
    }
}
