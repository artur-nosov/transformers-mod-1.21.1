package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableBlock;
import com.craft.transformers.assembly.AssemblyTableBlockEntity;
import com.craft.transformers.client.model.AssemblyTableModel;
import com.craft.transformers.client.model.CloudtrapVehicleModel;
import com.craft.transformers.client.model.CrystalModel;
import com.craft.transformers.client.model.DisplayStationModel;
import com.craft.transformers.client.model.FlamethrowerModel;
import com.craft.transformers.client.model.ITransformerSuitModel;
import com.craft.transformers.client.model.PurgeVehicleModel;
import com.craft.transformers.client.model.SkystrikeVehicleModel;
import com.craft.transformers.client.model.SubwooferVehicleModel;
import com.craft.transformers.client.model.TransformiumSeedModel;
import com.craft.transformers.client.model.VurpVehicleModel;
import com.craft.transformers.client.model.WardenVehicleModel;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.transformer.ArmorColorData;
import com.craft.transformers.transformer.DisplayVehicleItem;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import com.craft.transformers.workshop.DisplayPedestalBlock;
import com.craft.transformers.workshop.DisplayPedestalBlockEntity;
import com.craft.transformers.workshop.DisplayStationBlock;
import com.craft.transformers.workshop.DisplayStationBlockEntity;
import com.craft.transformers.workshop.TransformiumSeedBlockEntity;
import com.craft.transformers.workshop.TransformiumSeedEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class WorkshopRenderers {

    private static ResourceLocation tileTex(String path) {
        return ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/tiles/" + path);
    }

    public static class DisplayStationRenderer implements BlockEntityRenderer<DisplayStationBlockEntity> {
        private static final ResourceLocation BASE = tileTex("display_station.png");
        private static final ResourceLocation LAMP = tileTex("display_station_lamp.png");

        private final DisplayStationModel stationModel = new DisplayStationModel();

        public DisplayStationRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(DisplayStationBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            if (be.getBlockState().getValue(DisplayStationBlock.PART) != 0) {
                return;
            }
            Direction facing = be.getBlockState().getValue(DisplayStationBlock.FACING);

            // 1. Render 3D Display Station frame + glowing lamp
            poseStack.pushPose();
            poseStack.translate(0.5F, 1.5F, 0.5F);
            poseStack.scale(1.0F, -1.0F, -1.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(facing.toYRot()));

            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            stationModel.renderStation(poseStack, baseC, light, overlay);

            VertexConsumer lampC = buf.getBuffer(RenderType.entityTranslucentEmissive(LAMP));
            stationModel.renderStation(poseStack, lampC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();

            // 2. Render stored Transformer armor pieces / full suit on the platform
            if (be.hasAnyArmor()) {
                float progress = Mth.lerp(partialTick, be.prevPreviewProgress, be.previewProgress);
                float age = be.animTicks + partialTick;
                TransformerType fullType = be.getFullSetType();

                poseStack.pushPose();
                poseStack.translate(0.5F, 0.14F, 0.5F);
                poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
                poseStack.scale(-0.90F, -0.90F, 0.90F);
                float liftY = (fullType != null && fullType.isJet()) ? progress * 0.45F : progress * 0.05F;
                poseStack.translate(0.0F, -1.501F + liftY, 0.0F);

                ItemStackHandler inv = be.getInventory();
                if (fullType != null) {
                    ITransformerSuitModel model = CloudtrapPlayerRenderer.SUIT_MODELS.get(fullType);
                    model.setStealthForce(false);
                    ArmorColorData colorData = findStationColor(inv);
                    if (fullType.supportsDyeing() && colorData != null) {
                        renderStationPass(model, fullType.getBaseTexture(), 0xFFFFFFFF, poseStack, buf, light, overlay, progress, age);
                        renderStationPass(model, fullType.getPrimaryTexture(), colorData.getPrimaryArgb(), poseStack, buf, light, overlay, progress, age);
                        renderStationPass(model, fullType.getSecondaryTexture(), colorData.getSecondaryArgb(), poseStack, buf, light, overlay, progress, age);
                    } else {
                        renderStationPass(model, fullType.getTexture(), 0xFFFFFFFF, poseStack, buf, light, overlay, progress, age);
                    }
                } else {
                    for (int i = 0; i < 4; i++) {
                        ItemStack pieceStack = inv.getStackInSlot(i);
                        TransformerType pieceType = TransformerArmorItem.getPieceType(pieceStack);
                        if (pieceType != null) {
                            ITransformerSuitModel model = CloudtrapPlayerRenderer.SUIT_MODELS.get(pieceType);
                            EquipmentSlot eqSlot = DisplayStationBlockEntity.ARMOR_SLOTS[i];
                            ArmorColorData pieceColor = pieceStack.get(ModDataComponents.ARMOR_COLOR.get());
                            if (pieceType.supportsDyeing() && pieceColor != null) {
                                CloudtrapPlayerRenderer.renderSinglePiecePass(model, pieceType.getBaseTexture(), 0xFFFFFFFF,
                                        eqSlot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
                                CloudtrapPlayerRenderer.renderSinglePiecePass(model, pieceType.getPrimaryTexture(), pieceColor.getPrimaryArgb(),
                                        eqSlot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
                                CloudtrapPlayerRenderer.renderSinglePiecePass(model, pieceType.getSecondaryTexture(), pieceColor.getSecondaryArgb(),
                                        eqSlot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
                            } else {
                                CloudtrapPlayerRenderer.renderSinglePiecePass(model, pieceType.getTexture(), 0xFFFFFFFF,
                                        eqSlot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
                            }
                        }
                    }
                }
                poseStack.popPose();
            }
        }

        private static ArmorColorData findStationColor(ItemStackHandler inv) {
            for (int slotIdx : new int[]{1, 0, 2, 3}) {
                ArmorColorData d = inv.getStackInSlot(slotIdx).get(ModDataComponents.ARMOR_COLOR.get());
                if (d != null) return d;
            }
            return null;
        }

        private static void renderStationPass(
                ITransformerSuitModel model, ResourceLocation texture, int argbColor,
                PoseStack poseStack, MultiBufferSource buf, int light, int overlay, float progress, float age
        ) {
            VertexConsumer armorC = buf.getBuffer(RenderType.entityCutoutNoCull(texture));
            model.animateAndRenderFullSuit(
                    poseStack, armorC, light, overlay, argbColor,
                    progress, 0.0F, 0.0F, age, 0.0F, 0.0F, true, false, 0.0, false, 0.0F
            );
        }

        @Override
        public AABB getRenderBoundingBox(DisplayStationBlockEntity be) {
            return new AABB(be.getBlockPos()).expandTowards(0.0, 1.5, 0.0).inflate(0.5);
        }
    }

    public static class DisplayPedestalRenderer implements BlockEntityRenderer<DisplayPedestalBlockEntity> {
        private static final ResourceLocation FLAMETHROWER_TEX =
                ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/flame_thrower.png");
        private static final ResourceLocation CRYSTAL_TEX =
                ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/block/energon_crystal.png");
        private static final ResourceLocation SEED_TEX = tileTex("transformium_seed.png");
        private static final ResourceLocation SEED_LIGHTS = tileTex("transformium_seed_lights.png");

        private final FlamethrowerModel flamethrowerModel = new FlamethrowerModel();
        private final CrystalModel crystalModel = new CrystalModel();
        private final TransformiumSeedModel seedModel = new TransformiumSeedModel();
        private final CloudtrapVehicleModel cloudtrapVehicle = new CloudtrapVehicleModel();
        private final SkystrikeVehicleModel skystrikeVehicle = new SkystrikeVehicleModel();
        private final PurgeVehicleModel purgeVehicle = new PurgeVehicleModel();
        private final SubwooferVehicleModel subwooferVehicle = new SubwooferVehicleModel();
        private final VurpVehicleModel vurpVehicle = new VurpVehicleModel();
        private final WardenVehicleModel wardenVehicle = new WardenVehicleModel();

        public DisplayPedestalRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(DisplayPedestalBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            ItemStack display = be.getDisplayItem();
            if (display.isEmpty()) return;

            float time = be.spinTicks + partialTick;
            float bob = Mth.sin(time * 0.06F) * 0.04F;
            Direction facing = be.getBlockState().getValue(DisplayPedestalBlock.FACING);

            poseStack.pushPose();
            poseStack.translate(0.5F, 0.88F + bob, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + time * 1.4F));

            if (display.is(ModItems.FLAME_THROWER.get())) {
                poseStack.scale(0.6F, -0.6F, -0.6F);
                poseStack.translate(0.0F, -0.25F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(15.0F));
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(FLAMETHROWER_TEX));
                flamethrowerModel.renderAll(poseStack, vc, light, overlay);
            } else if (display.is(ModItems.SKYSTRIKES_CROSSBOW.get())) {
                poseStack.scale(0.6F, -0.6F, -0.6F);
                poseStack.translate(0.0F, -0.25F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(
                        ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/skystrikes_crossbow.png")));
                TransformersItemRenderer.getInstance().crossbowModel.renderAll(poseStack, vc, light, overlay);
            } else if (display.is(ModItems.PURGES_KATANA.get())) {
                poseStack.scale(0.65F, -0.65F, -0.65F);
                poseStack.translate(0.0F, -0.35F, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(15.0F));
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(
                        ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/purge/purge.png")));
                TransformersItemRenderer.getInstance().katanaModel.renderAll(poseStack, vc, light, overlay);
            } else if (display.is(ModItems.BASS_BLASTER.get())) {
                poseStack.scale(0.65F, -0.65F, -0.65F);
                poseStack.translate(0.0F, -0.25F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(
                        ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/bass_blaster.png")));
                TransformersItemRenderer.getInstance().bassBlasterModel.renderAll(poseStack, vc, light, overlay);
            } else if (display.is(ModItems.VURPS_SNIPER.get())) {
                poseStack.scale(0.6F, -0.6F, -0.6F);
                poseStack.translate(0.0F, -0.25F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(
                        ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/models/weapons/sniper.png")));
                TransformersItemRenderer.getInstance().sniperModel.renderAll(poseStack, vc, light, overlay);
            } else if (display.is(ModBlocks.ENERGON_CRYSTAL.get().asItem())
                    || display.is(ModBlocks.RED_ENERGON_CRYSTAL.get().asItem())) {
                int argb = display.is(ModBlocks.RED_ENERGON_CRYSTAL.get().asItem()) ? 0xD8FF2222 : 0xD80090FF;
                poseStack.scale(0.7F, -0.7F, -0.7F);
                poseStack.translate(0.0F, -1.5F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(CRYSTAL_TEX));
                crystalModel.renderCrystal(poseStack, vc, LightTexture.FULL_BRIGHT, overlay, argb);
            } else if (display.is(ModBlocks.TRANSFORMIUM_SEED.get().asItem())) {
                poseStack.scale(0.65F, -0.65F, -0.65F);
                poseStack.translate(0.0F, -0.45F, 0.0F);
                VertexConsumer baseC = buf.getBuffer(RenderType.entityCutoutNoCull(SEED_TEX));
                seedModel.renderSeed(0.0F, poseStack, baseC, light, overlay);
                VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(SEED_LIGHTS));
                seedModel.renderSeed(0.0F, poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            } else if (display.getItem() instanceof DisplayVehicleItem dvi) {
                TransformerType vType = dvi.getTransformerType();
                poseStack.translate(0.0F, 0.10F, 0.0F);
                poseStack.scale(0.55F, -0.55F, -0.55F);
                poseStack.translate(0.0F, -1.25F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(vType.getTexture()));
                switch (vType) {
                    case CLOUDTRAP -> cloudtrapVehicle.renderJet(poseStack, vc, light, overlay, 0xFFFFFFFF);
                    case SKYSTRIKE -> skystrikeVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
                    case PURGE -> purgeVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
                    case SUBWOOFER -> subwooferVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
                    case VURP -> vurpVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
                    case WARDEN -> wardenVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
                }
            } else {
                poseStack.scale(0.85F, 0.85F, 0.85F);
                Minecraft.getInstance().getItemRenderer().renderStatic(
                        display,
                        ItemDisplayContext.GROUND,
                        light,
                        overlay,
                        poseStack,
                        buf,
                        be.getLevel(),
                        0
                );
            }

            poseStack.popPose();
        }
    }

    public static class TransformiumSeedBlockRenderer implements BlockEntityRenderer<TransformiumSeedBlockEntity> {
        private static final ResourceLocation BASE = tileTex("transformium_seed.png");
        private static final ResourceLocation LIGHTS = tileTex("transformium_seed_lights.png");
        private final TransformiumSeedModel model = new TransformiumSeedModel();

        public TransformiumSeedBlockRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(TransformiumSeedBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.scale(1.0F, -1.0F, -1.0F);

            VertexConsumer baseC = buf.getBuffer(RenderType.entityCutoutNoCull(BASE));
            model.renderSeed(0.0F, poseStack, baseC, light, overlay);

            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderSeed(0.0F, poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();
        }
    }

    public static class TransformiumSeedEntityRenderer extends EntityRenderer<TransformiumSeedEntity> {
        private static final ResourceLocation BASE = tileTex("transformium_seed.png");
        private static final ResourceLocation LIGHTS = tileTex("transformium_seed_lights.png");
        private final TransformiumSeedModel model = new TransformiumSeedModel();

        public TransformiumSeedEntityRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.shadowRadius = 0.0F;
        }

        @Override
        public void render(TransformiumSeedEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light) {
            float ticks = entity.getSeedTicks() + partialTick;
            float openProgress = Mth.clamp(ticks / 50.0F, 0.0F, 1.0F);

            poseStack.pushPose();
            poseStack.scale(1.0F, -1.0F, -1.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(ticks * 4.5F));

            VertexConsumer baseC = buf.getBuffer(RenderType.entityCutoutNoCull(BASE));
            model.renderSeed(openProgress, poseStack, baseC, light, OverlayTexture.NO_OVERLAY);

            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderSeed(openProgress, poseStack, lightC, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();

            super.render(entity, entityYaw, partialTick, poseStack, buf, light);
        }

        @Override
        public ResourceLocation getTextureLocation(TransformiumSeedEntity entity) {
            return BASE;
        }
    }

    public static class AssemblyTableRenderer implements BlockEntityRenderer<AssemblyTableBlockEntity> {
        private static final ResourceLocation BASE = tileTex("assembly_table.png");
        private static final ResourceLocation LIGHTS = tileTex("assembly_table_lights.png");
        private final AssemblyTableModel model = new AssemblyTableModel();

        public AssemblyTableRenderer(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(AssemblyTableBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
            Direction facing = be.getBlockState().getValue(AssemblyTableBlock.FACING);

            poseStack.pushPose();
            poseStack.translate(0.5F, 1.5F, 0.5F);
            poseStack.scale(1.0F, -1.0F, -1.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(facing.toYRot()));

            VertexConsumer baseC = buf.getBuffer(RenderType.entityTranslucent(BASE));
            model.renderTable(poseStack, baseC, light, overlay);

            VertexConsumer lightC = buf.getBuffer(RenderType.entityTranslucentEmissive(LIGHTS));
            model.renderTable(poseStack, lightC, LightTexture.FULL_BRIGHT, overlay);
            poseStack.popPose();
        }
    }

    private WorkshopRenderers() {}
}
