package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.EnergonProcessorModel;
import com.craft.transformers.client.model.EnergyColumnModel;
import com.craft.transformers.client.model.IsoCondenserModel;
import com.craft.transformers.client.model.RelayTorchModel;
import com.craft.transformers.client.model.RelayTowerModel;
import com.craft.transformers.client.model.TransmitterModel;
import com.craft.transformers.energy.EnergonFluidTankBlockEntity;
import com.craft.transformers.energy.EnergonProcessorBlock;
import com.craft.transformers.energy.EnergonProcessorBlockEntity;
import com.craft.transformers.energy.EnergonTransmitterBlock;
import com.craft.transformers.energy.EnergonTransmitterBlockEntity;
import com.craft.transformers.energy.EnergyColumnBlock;
import com.craft.transformers.energy.EnergyColumnBlockEntity;
import com.craft.transformers.energy.IsoCondenserBlock;
import com.craft.transformers.energy.IsoCondenserBlockEntity;
import com.craft.transformers.energy.RelayTorchBlock;
import com.craft.transformers.energy.RelayTorchBlockEntity;
import com.craft.transformers.energy.RelayTowerBlock;
import com.craft.transformers.energy.RelayTowerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

public final class EnergonMachineRenderers {

    private static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/tiles/" + path);
    }

    private static void setupModelTransform(PoseStack poseStack, Direction facing) {
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(facing.toYRot()));
    }

    public static class ProcessorRenderer implements BlockEntityRenderer<EnergonProcessorBlockEntity> {
        private static final ResourceLocation BASE = tex("energon_processor.png");
        private static final ResourceLocation LIGHTS = tex("energon_processor_lights.png");
        private final EnergonProcessorModel model = new EnergonProcessorModel();

        public ProcessorRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(EnergonProcessorBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            Direction facing = be.getBlockState().getValue(EnergonProcessorBlock.FACING);
            float animTimer = Mth.lerp(partialTick, be.prevAnimTimer, be.animTimer);
            float burnTime = be.getBurnTime() > 0 ? (be.animBurnTicks + partialTick) : 0.0F;

            poseStack.pushPose();
            setupModelTransform(poseStack, facing);
            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderMachine(animTimer, burnTime, poseStack, baseC, light, overlay);
            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderMachine(animTimer, burnTime, poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();
        }
    }

    public static class TransmitterRenderer implements BlockEntityRenderer<EnergonTransmitterBlockEntity> {
        private static final ResourceLocation BASE = tex("transmitter.png");
        private static final ResourceLocation LIGHTS = tex("transmitter_lights.png");
        private final TransmitterModel model = new TransmitterModel();

        public TransmitterRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(EnergonTransmitterBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            if (be.getBlockState().getValue(EnergonTransmitterBlock.PART) != 0) return;
            Direction facing = be.getBlockState().getValue(EnergonTransmitterBlock.FACING);
            float time = be.animationTicks + partialTick;

            poseStack.pushPose();
            setupModelTransform(poseStack, facing);
            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderMachine(time, poseStack, baseC, light, overlay);
            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderMachine(time, poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();

            EnergonBeamRenderer.renderBeams(be, be, partialTick, poseStack, buf);
        }

        @Override
        public boolean shouldRenderOffScreen(EnergonTransmitterBlockEntity be) { return true; }

        @Override
        public int getViewDistance() { return 128; }

        @Override
        public AABB getRenderBoundingBox(EnergonTransmitterBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(EnergonTransmitterBlockEntity.RANGE + 2);
        }
    }

    public static class RelayTowerRenderer implements BlockEntityRenderer<RelayTowerBlockEntity> {
        private static final ResourceLocation BASE = tex("relay_tower.png");
        private static final ResourceLocation LIGHTS = tex("relay_tower_lights.png");
        private final RelayTowerModel model = new RelayTowerModel();

        public RelayTowerRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(RelayTowerBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            if (be.getBlockState().getValue(RelayTowerBlock.PART) != 0) return;
            Direction facing = be.getBlockState().getValue(RelayTowerBlock.FACING);

            poseStack.pushPose();
            setupModelTransform(poseStack, facing);
            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderMachine(poseStack, baseC, light, overlay);
            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderMachine(poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();

            EnergonBeamRenderer.renderBeams(be, be, partialTick, poseStack, buf);
        }

        @Override
        public boolean shouldRenderOffScreen(RelayTowerBlockEntity be) { return true; }

        @Override
        public int getViewDistance() { return 128; }

        @Override
        public AABB getRenderBoundingBox(RelayTowerBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(RelayTowerBlockEntity.RANGE + 2);
        }
    }

    public static class EnergyColumnRenderer implements BlockEntityRenderer<EnergyColumnBlockEntity> {
        private static final ResourceLocation BASE = tex("energy_column.png");
        private static final ResourceLocation LIGHTS = tex("energy_column_lights.png");
        private final EnergyColumnModel model = new EnergyColumnModel();

        public EnergyColumnRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(EnergyColumnBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            if (be.getBlockState().getValue(EnergyColumnBlock.PART) != 0) return;
            Direction facing = be.getBlockState().getValue(EnergyColumnBlock.FACING);

            poseStack.pushPose();
            setupModelTransform(poseStack, facing);
            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderMachine(poseStack, baseC, light, overlay);
            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderMachine(poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();

            EnergonBeamRenderer.renderBeams(be, be, partialTick, poseStack, buf);
        }

        @Override
        public boolean shouldRenderOffScreen(EnergyColumnBlockEntity be) { return true; }

        @Override
        public int getViewDistance() { return 128; }

        @Override
        public AABB getRenderBoundingBox(EnergyColumnBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(EnergyColumnBlockEntity.RANGE + 2);
        }
    }

    public static class IsoCondenserRenderer implements BlockEntityRenderer<IsoCondenserBlockEntity> {
        private static final ResourceLocation BASE = tex("isotopic_condenser.png");
        private static final ResourceLocation LIGHTS = tex("isotopic_condenser_lights.png");
        private final IsoCondenserModel model = new IsoCondenserModel();

        public IsoCondenserRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(IsoCondenserBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            Direction facing = be.getBlockState().getValue(IsoCondenserBlock.FACING);
            float time = be.animationTicks + partialTick;

            poseStack.pushPose();
            setupModelTransform(poseStack, facing);
            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderMachine(time, poseStack, baseC, light, overlay);
            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderMachine(time, poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();

            EnergonBeamRenderer.renderBeams(be, be, partialTick, poseStack, buf);
        }

        @Override
        public boolean shouldRenderOffScreen(IsoCondenserBlockEntity be) { return true; }

        @Override
        public int getViewDistance() { return 128; }

        @Override
        public AABB getRenderBoundingBox(IsoCondenserBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(IsoCondenserBlockEntity.RANGE + 2);
        }
    }

    public static class FluidTankRenderer implements BlockEntityRenderer<EnergonFluidTankBlockEntity> {
        private static final ResourceLocation FLUID_TEX =
                ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/block/energon_crystal.png");

        public FluidTankRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(EnergonFluidTankBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            int total = be.totalMb();
            if (total <= 0) return;

            float ratio = Mth.clamp((float) total / EnergonFluidTankBlockEntity.CAPACITY, 0.02F, 1.0F);
            float y0 = 0.08F;
            float y1 = 0.08F + 0.84F * ratio;
            float x0 = 0.13F;
            float x1 = 0.87F;
            float z0 = 0.13F;
            float z1 = 0.87F;
            int argb = (215 << 24) | (be.getBlendedRgb() & 0xFFFFFF);

            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(FLUID_TEX));
            PoseStack.Pose pose = poseStack.last();
            Matrix4f m = pose.pose();

            // Top (+Y)
            quad(vc, pose, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, argb, overlay);
            // Bottom (-Y)
            quad(vc, pose, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, argb, overlay);
            // North (-Z)
            quad(vc, pose, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, argb, overlay);
            // South (+Z)
            quad(vc, pose, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, argb, overlay);
            // West (-X)
            quad(vc, pose, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, argb, overlay);
            // East (+X)
            quad(vc, pose, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, argb, overlay);
        }

        private static void quad(
                VertexConsumer vc, PoseStack.Pose pose, Matrix4f m,
                float x0, float y0, float z0,
                float x1, float y1, float z1,
                float x2, float y2, float z2,
                float x3, float y3, float z3,
                float nx, float ny, float nz,
                int argb, int overlay
        ) {
            int fullBright = LightTexture.FULL_BRIGHT;
            vc.addVertex(m, x0, y0, z0).setColor(argb).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(fullBright).setNormal(pose, nx, ny, nz);
            vc.addVertex(m, x1, y1, z1).setColor(argb).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(fullBright).setNormal(pose, nx, ny, nz);
            vc.addVertex(m, x2, y2, z2).setColor(argb).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(fullBright).setNormal(pose, nx, ny, nz);
            vc.addVertex(m, x3, y3, z3).setColor(argb).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(fullBright).setNormal(pose, nx, ny, nz);
        }
    }

    public static class RelayTorchRenderer implements BlockEntityRenderer<RelayTorchBlockEntity> {
        private static final ResourceLocation BASE = tex("relay_torch.png");
        private static final ResourceLocation LIGHTS = tex("relay_torch_lights.png");
        private final RelayTorchModel model = new RelayTorchModel();

        public RelayTorchRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(RelayTorchBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            Direction facing = be.getBlockState().getValue(RelayTorchBlock.FACING);

            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.mulPose(facing.getRotation());
            poseStack.translate(0.0F, 1.0F, 0.0F);
            poseStack.scale(1.0F, -1.0F, -1.0F);

            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderTorch(poseStack, baseC, light, overlay);
            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderTorch(poseStack, lightC, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();

            EnergonBeamRenderer.renderBeams(be, be, partialTick, poseStack, buf);
        }

        @Override
        public boolean shouldRenderOffScreen(RelayTorchBlockEntity be) { return true; }

        @Override
        public int getViewDistance() { return 128; }

        @Override
        public AABB getRenderBoundingBox(RelayTorchBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(RelayTorchBlockEntity.RANGE + 2);
        }
    }

    private EnergonMachineRenderers() {}
}
