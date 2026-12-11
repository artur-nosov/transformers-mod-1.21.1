package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.energy.IEnergonReceiver;
import com.craft.transformers.energy.IEnergonTransmitter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Renders FiskFille's glowing animated wireless Energon laser beams (cyan outer aura + pulsing white-cyan core)
 * between any IEnergonTransmitter and its linked IEnergonReceiver blocks.
 */
public final class EnergonBeamRenderer {
    private static final ResourceLocation WHITE_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/misc/white.png");

    public static void renderBeams(
            BlockEntity sourceBe,
            IEnergonTransmitter transmitter,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        Level level = sourceBe.getLevel();
        if (level == null || !transmitter.isTransmittingBeams()) {
            return;
        }

        BlockPos srcPos = sourceBe.getBlockPos();
        Vec3 srcOffset = transmitter.getEnergyOutputOffset(partialTick);
        Vec3 localStart = new Vec3(0.5 + srcOffset.x, 0.5 + srcOffset.y, 0.5 + srcOffset.z);

        float time = (level.getGameTime() % 24000L) + partialTick;
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));

        for (BlockPos targetPos : transmitter.getActiveBeamTargets()) {
            BlockEntity targetBe = level.getBlockEntity(targetPos);
            if (!(targetBe instanceof IEnergonReceiver receiver)) {
                continue;
            }
            Vec3 dstOffset = receiver.getEnergyInputOffset();
            Vec3 localEnd = new Vec3(
                    (targetPos.getX() - srcPos.getX()) + 0.5 + dstOffset.x,
                    (targetPos.getY() - srcPos.getY()) + 0.5 + dstOffset.y,
                    (targetPos.getZ() - srcPos.getZ()) + 0.5 + dstOffset.z
            );

            drawPulsingLaser(poseStack, consumer, localStart, localEnd, time);
        }
    }

    private static void drawPulsingLaser(
            PoseStack poseStack,
            VertexConsumer consumer,
            Vec3 start,
            Vec3 end,
            float time
    ) {
        Vec3 diff = end.subtract(start);
        double length = diff.length();
        if (length < 0.05) return;

        Vec3 dir = diff.scale(1.0 / length);
        Vec3 upRef = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 sideA = dir.cross(upRef).normalize();
        Vec3 sideB = dir.cross(sideA).normalize();

        Matrix4f mat = poseStack.last().pose();
        int segments = Math.clamp((int) Math.ceil(length * 3.0), 4, 48);

        for (int i = 0; i < segments; i++) {
            double t0 = (double) i / segments;
            double t1 = (double) (i + 1) / segments;
            Vec3 p0 = start.add(diff.scale(t0));
            Vec3 p1 = start.add(diff.scale(t1));

            // Traveling energy wave pulsing from transmitter toward receiver!
            float wave = 0.5F + 0.5F * Mth.sin((float) (t0 * length * 2.4 - time * 0.45F));
            float outerHalfW = 0.045F + wave * 0.022F;
            float innerHalfW = 0.020F + wave * 0.010F;

            // Classic FiskFille Energon beam palette: 0x57ABAF outer glow + 0x7BF2F8 inner core
            int outerArgb = argb(0x78 + (int) (wave * 40), 0x57, 0xC8, 0xD8);
            int innerArgb = argb(0xD8, 0x9F, 0xF8, 0xFF);

            emitRibbonQuad(consumer, mat, poseStack, p0, p1, sideA, outerHalfW, outerArgb);
            emitRibbonQuad(consumer, mat, poseStack, p0, p1, sideB, outerHalfW, outerArgb);
            emitRibbonQuad(consumer, mat, poseStack, p0, p1, sideA, innerHalfW, innerArgb);
            emitRibbonQuad(consumer, mat, poseStack, p0, p1, sideB, innerHalfW, innerArgb);
        }
    }

    private static void emitRibbonQuad(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack poseStack,
            Vec3 p0,
            Vec3 p1,
            Vec3 side,
            float halfW,
            int argb
    ) {
        float sx = (float) (side.x * halfW);
        float sy = (float) (side.y * halfW);
        float sz = (float) (side.z * halfW);

        float x0 = (float) p0.x, y0 = (float) p0.y, z0 = (float) p0.z;
        float x1 = (float) p1.x, y1 = (float) p1.y, z1 = (float) p1.z;

        // Front side
        putVert(consumer, mat, poseStack, x0 - sx, y0 - sy, z0 - sz, argb);
        putVert(consumer, mat, poseStack, x0 + sx, y0 + sy, z0 + sz, argb);
        putVert(consumer, mat, poseStack, x1 + sx, y1 + sy, z1 + sz, argb);
        putVert(consumer, mat, poseStack, x1 - sx, y1 - sy, z1 - sz, argb);
        // Back side so beam is always visible from every viewing angle
        putVert(consumer, mat, poseStack, x1 - sx, y1 - sy, z1 - sz, argb);
        putVert(consumer, mat, poseStack, x1 + sx, y1 + sy, z1 + sz, argb);
        putVert(consumer, mat, poseStack, x0 + sx, y0 + sy, z0 + sz, argb);
        putVert(consumer, mat, poseStack, x0 - sx, y0 - sy, z0 - sz, argb);
    }

    private static void putVert(VertexConsumer consumer, Matrix4f mat, PoseStack poseStack, float x, float y, float z, int argb) {
        consumer.addVertex(mat, x, y, z)
                .setColor(argb)
                .setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(poseStack.last(), 0.0F, 1.0F, 0.0F);
    }

    private static int argb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private EnergonBeamRenderer() {}
}
