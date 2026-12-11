package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.CrystalModel;
import com.craft.transformers.groundbridge.EnergonCrystalBlock;
import com.craft.transformers.groundbridge.EnergonCrystalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public class EnergonCrystalRenderer implements BlockEntityRenderer<EnergonCrystalBlockEntity> {
    private static final ResourceLocation WHITE_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/misc/white.png");

    private final CrystalModel model = new CrystalModel();

    public EnergonCrystalRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            EnergonCrystalBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof EnergonCrystalBlock crystalBlock)) {
            return;
        }

        Direction facing = state.getValue(EnergonCrystalBlock.FACING);
        int argb = (0xA8 << 24) | (crystalBlock.getColorRgb() & 0x00FFFFFF);

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(1.0F, -1.0F, -1.0F);

        switch (facing) {
            case UP -> poseStack.translate(0.0F, -1.0F, 0.0F);
            case DOWN -> {
                poseStack.translate(0.0F, 1.0F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
            }
            case NORTH -> {
                poseStack.translate(0.0F, 0.125F, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(55.0F));
                poseStack.translate(0.0F, -1.0F, 0.36F);
            }
            case SOUTH -> {
                poseStack.translate(0.0F, 0.125F, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(55.0F));
                poseStack.translate(0.0F, -1.0F, 0.36F);
            }
            case WEST -> {
                poseStack.translate(0.0F, 0.125F, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(55.0F));
                poseStack.translate(0.0F, -1.0F, 0.36F);
            }
            case EAST -> {
                poseStack.translate(0.0F, 0.125F, 0.0F);
                poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(55.0F));
                poseStack.translate(0.0F, -1.0F, 0.36F);
            }
        }

        // Translucent luminous glowing Energon crystal (matches 1.7.10 RenderCrystal!)
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
        model.renderCrystal(poseStack, consumer, LightTexture.FULL_BRIGHT, packedOverlay, argb);

        poseStack.popPose();
    }
}
