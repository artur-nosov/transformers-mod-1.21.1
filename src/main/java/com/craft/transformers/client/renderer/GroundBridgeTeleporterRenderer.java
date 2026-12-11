package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.groundbridge.GroundBridgeTeleporterBlock;
import com.craft.transformers.groundbridge.GroundBridgeTeleporterBlockEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/**
 * Pixel-faithful 1.21.1 port of FiskFille's 1.7.10 RenderGroundBridgeTeleporter + PortalShader (portal.fsh).
 * Uses the original 3-ring indented funnel cone (radius 2 -> 1 -> 0.25 -> 0, scale 1.9, zOffset 0.6)
 * rendered through a custom 1.21.1 Core Shader that uses portal_effect.png as a DUDV ripple distortion map.
 */
public class GroundBridgeTeleporterRenderer implements BlockEntityRenderer<GroundBridgeTeleporterBlockEntity> {
    private static final ResourceLocation PORTAL_EFFECT =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/misc/portal_effect.png");

    @Nullable
    public static ShaderInstance portalShader;

    private static final class PortalRenderTypes extends RenderStateShard {
        private PortalRenderTypes() {
            super("", () -> {}, () -> {});
        }

        static final RenderType GROUND_BRIDGE_PORTAL = RenderType.create(
                "transformers_ground_bridge_portal",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> portalShader))
                        .setTextureState(new TextureStateShard(PORTAL_EFFECT, true, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false)
        );
    }

    public GroundBridgeTeleporterRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            GroundBridgeTeleporterBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (portalShader == null) {
            return;
        }
        BlockState state = blockEntity.getBlockState();
        if (!state.hasProperty(GroundBridgeTeleporterBlock.CENTER) || !state.getValue(GroundBridgeTeleporterBlock.CENTER)) {
            return;
        }

        float openScale = blockEntity.getOpenScale(partialTick);
        if (openScale <= 0.005F) {
            return;
        }

        boolean isSpaceBridge = state.getValue(GroundBridgeTeleporterBlock.SPACE_BRIDGE);
        float time = blockEntity.getTicks() + partialTick;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F * blockEntity.getFacingIndex()));
        poseStack.scale(openScale, openScale, 1.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * 2.0F));

        // Exact 1.7.10 parameters: zOffset = 0.6F, scale = 1.9F
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.translate(0.0F, 0.0F, 0.6F);
        poseStack.scale(1.9F, 1.9F, 1.0F);

        VertexConsumer consumer = bufferSource.getBuffer(PortalRenderTypes.GROUND_BRIDGE_PORTAL);
        drawFunnelMesh(poseStack.last().pose(), consumer, isSpaceBridge);

        poseStack.popPose();
    }

    private void drawFunnelMesh(Matrix4f mat, VertexConsumer consumer, boolean spaceBridge) {
        int corners = 45;
        float angleStep = (float) (Math.PI * 2.0 / corners);
        float spaceFlag = spaceBridge ? 1.0F : 0.0F;

        // Exact 1.7.10 3-ring funnel dimensions from RenderGroundBridgeTeleporter.drawPortal
        float[] outerRadii = {2.0F, 1.0F, 0.25F};
        float[] innerRadii = {1.0F, 0.25F, 0.0F};
        float[] dents = {-1.0F, -0.5F, 0.0F};

        float offset = 0.0F;
        for (int ring = 0; ring < 3; ring++) {
            float rOuter = outerRadii[ring];
            float rInner = innerRadii[ring];
            float zOuter = offset;
            float zInner = offset + dents[ring];

            // Encode local Z in [0.0, -2.0] into vertex color R channel [0..1] for fragment shader
            float zOuterEnc = Mth.clamp(-zOuter / 2.0F, 0.0F, 1.0F);
            float zInnerEnc = Mth.clamp(-zInner / 2.0F, 0.0F, 1.0F);

            for (int c = 0; c < corners; c++) {
                float a0 = c * angleStep;
                float a1 = (c + 1) * angleStep;

                float x0Out = -Mth.sin(a0) * rOuter;
                float y0Out = Mth.cos(a0) * rOuter;
                float x1Out = -Mth.sin(a1) * rOuter;
                float y1Out = Mth.cos(a1) * rOuter;

                float x0In = -Mth.sin(a0) * rInner;
                float y0In = Mth.cos(a0) * rInner;
                float x1In = -Mth.sin(a1) * rInner;
                float y1In = Mth.cos(a1) * rInner;

                // Pass exact local (x, y) in UV0 and encoded localZ + spaceBridgeFlag in Color
                consumer.addVertex(mat, x0Out, y0Out, zOuter)
                        .setUv(x0Out, y0Out)
                        .setColor(zOuterEnc, spaceFlag, 0.0F, 1.0F);
                consumer.addVertex(mat, x1Out, y1Out, zOuter)
                        .setUv(x1Out, y1Out)
                        .setColor(zOuterEnc, spaceFlag, 0.0F, 1.0F);
                consumer.addVertex(mat, x1In, y1In, zInner)
                        .setUv(x1In, y1In)
                        .setColor(zInnerEnc, spaceFlag, 0.0F, 1.0F);
                consumer.addVertex(mat, x0In, y0In, zInner)
                        .setUv(x0In, y0In)
                        .setColor(zInnerEnc, spaceFlag, 0.0F, 1.0F);
            }
            offset += dents[ring];
        }
    }

    @Override
    public boolean shouldRenderOffScreen(GroundBridgeTeleporterBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(GroundBridgeTeleporterBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(4.5);
    }
}
