package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.ControlPanelModel;
import com.craft.transformers.groundbridge.DataCoreType;
import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlock;
import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import com.craft.transformers.groundbridge.GroundBridgeError;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class GroundBridgeControlPanelRenderer implements BlockEntityRenderer<GroundBridgeControlPanelBlockEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/tiles/ground_bridge_control_panel.png");
    private static final ResourceLocation LIGHTS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/tiles/ground_bridge_control_panel_lights.png");

    private final ControlPanelModel model = new ControlPanelModel();

    public GroundBridgeControlPanelRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            GroundBridgeControlPanelBlockEntity tile,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        BlockState state = tile.getBlockState();
        if (!state.hasProperty(GroundBridgeControlPanelBlock.PART)
                || state.getValue(GroundBridgeControlPanelBlock.PART) != GroundBridgeControlPanelBlock.PanelPart.LEFT) {
            return;
        }

        Direction facing = state.getValue(GroundBridgeControlPanelBlock.FACING);

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(facing.toYRot()));
        poseStack.translate(0.5F, 0.0F, 0.0F);

        // Base 3D panel mesh
        VertexConsumer baseConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEXTURE));
        model.renderPanel(tile, partialTick, poseStack, baseConsumer, packedLight, packedOverlay);

        // Emissive glowing lights & holographic screen layer
        VertexConsumer lightsConsumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS_TEXTURE));
        model.renderPanel(tile, partialTick, poseStack, lightsConsumer, LightTexture.FULL_BRIGHT, packedOverlay);

        // Holographic destination & status readout directly on the 3D screen!
        renderHoloScreenText(tile, poseStack, bufferSource);

        poseStack.popPose();
    }

    private void renderHoloScreenText(
            GroundBridgeControlPanelBlockEntity tile,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        Font font = Minecraft.getInstance().font;
        poseStack.pushPose();
        model.table1.postRender(poseStack, 0.0625F);
        model.table2.postRender(poseStack, 0.0625F);
        model.screen1.postRender(poseStack, 0.0625F);
        model.screen2.postRender(poseStack, 0.0625F);
        poseStack.translate(0.05F, 0.04F, -0.004F);
        float textScale = 0.0038F;
        poseStack.scale(textScale, textScale, -textScale);

        BlockPos target = tile.getTargetPos();
        String yStr = tile.hasUpgrade(DataCoreType.LEVELER)
                ? (target.getY() + "->" + tile.getModifiedDestY())
                : Integer.toString(target.getY());
        String dimName = tile.getDestDimension().location().getPath();

        drawHoloLine(font, Component.translatable("ground_bridge.destination").getString(), 0, 0x5FEEEE, poseStack, bufferSource);
        drawHoloLine(font, target.getX() + ", " + yStr + ", " + target.getZ(), 11, 0xFFFFFF, poseStack, bufferSource);
        drawHoloLine(font, "Dim: " + dimName, 22, 0xA8F0E0, poseStack, bufferSource);

        GroundBridgeError err = tile.getActiveError();
        if (tile.isPortalActive()) {
            drawHoloLine(font, Component.translatable("ground_bridge.status.active").getString(), 36, 0x35F29B, poseStack, bufferSource);
        } else if (err != GroundBridgeError.NONE) {
            String errMsg = Component.translatable(err.getTranslationKey(), 24).getString();
            if (errMsg.length() > 34) {
                errMsg = errMsg.substring(0, 34) + "...";
            }
            drawHoloLine(font, errMsg, 36, 0xFF5555, poseStack, bufferSource);
        } else {
            drawHoloLine(font, Component.translatable("ground_bridge.status.ready").getString(), 36, 0x5FEEEE, poseStack, bufferSource);
        }

        poseStack.popPose();
    }

    private static void drawHoloLine(
            Font font,
            String text,
            int yPx,
            int color,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        font.drawInBatch(
                text,
                0.0F,
                yPx,
                color,
                false,
                poseStack.last().pose(),
                bufferSource,
                Font.DisplayMode.NORMAL,
                0,
                LightTexture.FULL_BRIGHT
        );
    }

    @Override
    public AABB getRenderBoundingBox(GroundBridgeControlPanelBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(2.5);
    }
}
