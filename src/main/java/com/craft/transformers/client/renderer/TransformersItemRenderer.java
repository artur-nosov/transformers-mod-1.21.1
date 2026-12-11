package com.craft.transformers.client.renderer;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.model.AssemblyTableModel;
import com.craft.transformers.client.model.BassBlasterModel;
import com.craft.transformers.client.model.CloudtrapVehicleModel;
import com.craft.transformers.client.model.ControlPanelModel;
import com.craft.transformers.client.model.CrystalModel;
import com.craft.transformers.client.model.DisplayStationModel;
import com.craft.transformers.client.model.EnergonProcessorModel;
import com.craft.transformers.client.model.EnergyColumnModel;
import com.craft.transformers.client.model.FlamethrowerModel;
import com.craft.transformers.client.model.ITransformerSuitModel;
import com.craft.transformers.client.model.IsoCondenserModel;
import com.craft.transformers.client.model.PowerCanisterModel;
import com.craft.transformers.client.model.PurgeVehicleModel;
import com.craft.transformers.client.model.PurgesKatanaModel;
import com.craft.transformers.client.model.RelayTorchModel;
import com.craft.transformers.client.model.RelayTowerModel;
import com.craft.transformers.client.model.SkystrikeVehicleModel;
import com.craft.transformers.client.model.SkystrikesCrossbowModel;
import com.craft.transformers.client.model.SubwooferVehicleModel;
import com.craft.transformers.client.model.TransformiumSeedModel;
import com.craft.transformers.client.model.TransmitterModel;
import com.craft.transformers.client.model.VurpVehicleModel;
import com.craft.transformers.client.model.VurpsSniperModel;
import com.craft.transformers.client.model.WardenVehicleModel;
import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.groundbridge.DataCoreItem;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.transformer.ArmorColorData;
import com.craft.transformers.transformer.DisplayVehicleItem;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Custom 3D item renderer for Transformer armor, weapons, display vehicles, power canisters,
 * data cores, crystals, and machines.
 */
public final class TransformersItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static TransformersItemRenderer instance;

    private static final ResourceLocation FLAMETHROWER_TEX = modTex("textures/models/weapons/flame_thrower.png");
    private static final ResourceLocation CROSSBOW_TEX = modTex("textures/models/weapons/skystrikes_crossbow.png");
    private static final ResourceLocation KATANA_TEX = modTex("textures/models/purge/purge.png");
    private static final ResourceLocation BASS_BLASTER_TEX = modTex("textures/models/weapons/bass_blaster.png");
    private static final ResourceLocation SNIPER_TEX = modTex("textures/models/weapons/sniper.png");

    private static final ResourceLocation CANISTER_IRON_TEX = tileTex("power_canister_iron.png");
    private static final ResourceLocation CANISTER_GOLD_TEX = tileTex("power_canister_gold.png");
    private static final ResourceLocation CANISTER_DIAMOND_TEX = tileTex("power_canister_diamond.png");
    private static final ResourceLocation CANISTER_EMERALD_TEX = tileTex("power_canister_emerald.png");

    private static final ResourceLocation DATA_CORE_BASE = modTex("textures/item/data_core.png");
    private static final ResourceLocation DATA_CORE_OVERLAY = modTex("textures/item/data_core_overlay.png");
    private static final ResourceLocation CRYSTAL_TEX = modTex("textures/block/energon_crystal.png");

    // Weapons (public for pedestal reuse)
    public final FlamethrowerModel flamethrowerModel = new FlamethrowerModel();
    public final PurgesKatanaModel katanaModel = new PurgesKatanaModel();
    public final SkystrikesCrossbowModel crossbowModel = new SkystrikesCrossbowModel();
    public final BassBlasterModel bassBlasterModel = new BassBlasterModel();
    public final VurpsSniperModel sniperModel = new VurpsSniperModel();
    private final PowerCanisterModel powerCanisterModel = new PowerCanisterModel();

    // Vehicles
    private final CloudtrapVehicleModel cloudtrapVehicle = new CloudtrapVehicleModel();
    private final SkystrikeVehicleModel skystrikeVehicle = new SkystrikeVehicleModel();
    private final PurgeVehicleModel purgeVehicle = new PurgeVehicleModel();
    private final SubwooferVehicleModel subwooferVehicle = new SubwooferVehicleModel();
    private final VurpVehicleModel vurpVehicle = new VurpVehicleModel();
    private final WardenVehicleModel wardenVehicle = new WardenVehicleModel();

    // Machines & Crystals
    private final DisplayStationModel displayStationModel = new DisplayStationModel();
    private final AssemblyTableModel assemblyTableModel = new AssemblyTableModel();
    private final EnergonProcessorModel processorModel = new EnergonProcessorModel();
    private final TransmitterModel transmitterModel = new TransmitterModel();
    private final RelayTowerModel relayTowerModel = new RelayTowerModel();
    private final RelayTorchModel relayTorchModel = new RelayTorchModel();
    private final EnergyColumnModel energyColumnModel = new EnergyColumnModel();
    private final IsoCondenserModel isoCondenserModel = new IsoCondenserModel();
    private final ControlPanelModel controlPanelModel = new ControlPanelModel();
    private final TransformiumSeedModel seedModel = new TransformiumSeedModel();
    private final CrystalModel crystalModel = new CrystalModel();

    private TransformersItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static TransformersItemRenderer getInstance() {
        if (instance == null) {
            instance = new TransformersItemRenderer();
        }
        return instance;
    }

    private static ResourceLocation modTex(String path) {
        return ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, path);
    }

    private static ResourceLocation tileTex(String name) {
        return modTex("textures/models/tiles/" + name);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
        Item item = stack.getItem();

        if (item instanceof TransformerArmorItem armor) {
            renderArmorItem(stack, armor, poseStack, buf, light, overlay);
            return;
        }
        if (item instanceof DisplayVehicleItem dvi) {
            renderDisplayVehicleItem(dvi.getTransformerType(), poseStack, buf, light, overlay);
            return;
        }
        if (item instanceof PowerCanisterItem) {
            renderPowerCanisterItem(stack, poseStack, buf, light, overlay);
            return;
        }
        if (item instanceof DataCoreItem coreItem) {
            renderDataCoreItem(coreItem.getCoreType().getColor(), poseStack, buf, light, overlay);
            return;
        }

        // Weapons
        if (item == ModItems.FLAME_THROWER.get()) {
            renderWeapon(stack, ctx, poseStack, buf, light, overlay, 0);
        } else if (item == ModItems.SKYSTRIKES_CROSSBOW.get()) {
            renderWeapon(stack, ctx, poseStack, buf, light, overlay, 1);
        } else if (item == ModItems.PURGES_KATANA.get()) {
            renderWeapon(stack, ctx, poseStack, buf, light, overlay, 2);
        } else if (item == ModItems.BASS_BLASTER.get()) {
            renderWeapon(stack, ctx, poseStack, buf, light, overlay, 3);
        } else if (item == ModItems.VURPS_SNIPER.get()) {
            renderWeapon(stack, ctx, poseStack, buf, light, overlay, 4);
        }
        // Machines & Crystals
        else if (item == ModBlocks.DISPLAY_STATION.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.50F, 0.50F,
                    tileTex("display_station.png"), tileTex("display_station_lamp.png"),
                    vc -> displayStationModel.renderStation(poseStack, vc, light, overlay),
                    vc -> displayStationModel.renderStation(poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.ASSEMBLY_TABLE.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.56F, 1.0F,
                    tileTex("assembly_table.png"), tileTex("assembly_table_lights.png"),
                    vc -> assemblyTableModel.renderTable(poseStack, vc, light, overlay),
                    vc -> assemblyTableModel.renderTable(poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.ENERGON_PROCESSOR.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.88F, 1.0F,
                    tileTex("energon_processor.png"), tileTex("energon_processor_lights.png"),
                    vc -> processorModel.renderMachine(0.0F, 0.0F, poseStack, vc, light, overlay),
                    vc -> processorModel.renderMachine(0.0F, 0.0F, poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.ENERGON_TRANSMITTER.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.88F, 1.0F,
                    tileTex("transmitter.png"), tileTex("transmitter_lights.png"),
                    vc -> transmitterModel.renderMachine(0.0F, poseStack, vc, light, overlay),
                    vc -> transmitterModel.renderMachine(0.0F, poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.ENERGY_RELAY.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.50F, 0.50F,
                    tileTex("relay_tower.png"), tileTex("relay_tower_lights.png"),
                    vc -> relayTowerModel.renderMachine(poseStack, vc, light, overlay),
                    vc -> relayTowerModel.renderMachine(poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.RELAY_TORCH.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 1.15F, 1.12F,
                    tileTex("relay_torch.png"), tileTex("relay_torch_lights.png"),
                    vc -> relayTorchModel.renderTorch(poseStack, vc, light, overlay),
                    vc -> relayTorchModel.renderTorch(poseStack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        } else if (item == ModBlocks.ENERGY_COLUMN.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.50F, 0.50F,
                    tileTex("energy_column.png"), tileTex("energy_column_lights.png"),
                    vc -> energyColumnModel.renderMachine(poseStack, vc, light, overlay),
                    vc -> energyColumnModel.renderMachine(poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.ISOTOPIC_CONDENSER.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.85F, 1.0F,
                    tileTex("isotopic_condenser.png"), tileTex("isotopic_condenser_lights.png"),
                    vc -> isoCondenserModel.renderMachine(0.0F, poseStack, vc, light, overlay),
                    vc -> isoCondenserModel.renderMachine(0.0F, poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.GROUND_BRIDGE_CONTROL_PANEL.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.58F, 0.65F,
                    tileTex("ground_bridge_control_panel.png"), tileTex("ground_bridge_control_panel_lights.png"),
                    vc -> controlPanelModel.renderPanel(null, 0.0F, poseStack, vc, light, overlay),
                    vc -> controlPanelModel.renderPanel(null, 0.0F, poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.TRANSFORMIUM_SEED.get().asItem()) {
            renderLitMachine(poseStack, buf, light, overlay, 0.85F, 0.0F,
                    tileTex("transformium_seed.png"), tileTex("transformium_seed_lights.png"),
                    vc -> seedModel.renderSeed(0.0F, poseStack, vc, light, overlay),
                    vc -> seedModel.renderSeed(0.0F, poseStack, vc, LightTexture.FULL_BRIGHT, overlay));
        } else if (item == ModBlocks.ENERGON_CRYSTAL.get().asItem()
                || item == ModBlocks.RED_ENERGON_CRYSTAL.get().asItem()) {
            boolean red = item == ModBlocks.RED_ENERGON_CRYSTAL.get().asItem();
            int argb = red ? 0xD8FF2222 : 0xD80090FF;
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.scale(0.95F, -0.95F, -0.95F);
            poseStack.translate(0.0F, -1.12F, 0.0F);
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(CRYSTAL_TEX));
            crystalModel.renderCrystal(poseStack, vc, LightTexture.FULL_BRIGHT, overlay, argb);
            poseStack.popPose();
        }
    }

    private void renderArmorItem(ItemStack stack, TransformerArmorItem armor, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
        TransformerType type = armor.getTransformerType();
        ITransformerSuitModel model = CloudtrapPlayerRenderer.SUIT_MODELS.get(type);
        if (model == null) return;

        EquipmentSlot slot = armor.getEquipmentSlot();
        ArmorColorData colorData = stack.get(ModDataComponents.ARMOR_COLOR.get());

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        float sc;
        float offsetYModel;
        switch (slot) {
            case HEAD -> { sc = 1.65F; offsetYModel = 0.14F; }
            case CHEST -> { sc = 0.88F; offsetYModel = -0.34F; }
            case LEGS -> { sc = 1.05F; offsetYModel = -0.36F; }
            case FEET -> { sc = 1.35F; offsetYModel = -0.45F; }
            default -> { sc = 1.0F; offsetYModel = 0.0F; }
        }
        poseStack.scale(-sc, -sc, sc);
        poseStack.translate(0.0F, offsetYModel, 0.0F);

        if (type.supportsDyeing() && colorData != null) {
            CloudtrapPlayerRenderer.renderSinglePiecePass(model, type.getBaseTexture(), 0xFFFFFFFF,
                    slot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
            CloudtrapPlayerRenderer.renderSinglePiecePass(model, type.getPrimaryTexture(), colorData.getPrimaryArgb(),
                    slot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
            CloudtrapPlayerRenderer.renderSinglePiecePass(model, type.getSecondaryTexture(), colorData.getSecondaryArgb(),
                    slot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
        } else {
            CloudtrapPlayerRenderer.renderSinglePiecePass(model, type.getTexture(), 0xFFFFFFFF,
                    slot, poseStack, buf, light, overlay, 0.0F, 0.0F, 0.0F, 0.0F, false);
        }
        poseStack.popPose();
    }

    private void renderDisplayVehicleItem(TransformerType vType, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.42F, 0.5F);
        poseStack.scale(0.62F, -0.62F, -0.62F);
        poseStack.translate(0.0F, -1.22F, 0.0F);

        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(vType.getTexture()));
        switch (vType) {
            case CLOUDTRAP -> cloudtrapVehicle.renderJet(poseStack, vc, light, overlay, 0xFFFFFFFF);
            case SKYSTRIKE -> skystrikeVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
            case PURGE -> purgeVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
            case SUBWOOFER -> subwooferVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
            case VURP -> vurpVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
            case WARDEN -> wardenVehicle.renderVehicle(0.0F, 0.0F, poseStack, vc, light, overlay, 0xFFFFFFFF);
        }
        poseStack.popPose();
    }

    private void renderWeapon(ItemStack stack, ItemDisplayContext ctx, PoseStack poseStack, MultiBufferSource buf, int light, int overlay, int weaponId) {
        boolean firstPerson = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        boolean ground = ctx == ItemDisplayContext.GROUND;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);

        float scale = ground ? 0.65F : (firstPerson ? 1.25F : 0.95F);
        if (weaponId == 1) { // Crossbow
            scale = ground ? 0.60F : (firstPerson ? 1.0F : 0.85F);
        } else if (weaponId == 2) { // Katana
            scale = ground ? 0.72F : (firstPerson ? 1.15F : 1.0F);
        } else if (weaponId == 4) { // Sniper
            scale = ground ? 0.58F : (firstPerson ? 1.15F : 0.90F);
        }

        poseStack.scale(-scale, -scale, scale);

        switch (weaponId) {
            case 0 -> { // Flamethrower: barrel along +X in model -> rotate -90 Y so it points -Z forward
                poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
                poseStack.translate(-0.12F, 0.05F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(FLAMETHROWER_TEX));
                flamethrowerModel.renderAll(poseStack, vc, light, overlay);
            }
            case 1 -> { // Crossbow: points -Z
                poseStack.translate(0.0F, 0.08F, 0.10F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(CROSSBOW_TEX));
                boolean blueMode = stack.getOrDefault(ModDataComponents.CROSSBOW_BLUE_MODE.get(), true);
                crossbowModel.renderAll(blueMode, poseStack, vc, light, overlay);
            }
            case 2 -> { // Purge's Katana: blade up (-Y -> +Y)
                poseStack.translate(0.0F, -0.05F, 0.0F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(KATANA_TEX));
                katanaModel.renderAll(poseStack, vc, light, overlay);
            }
            case 3 -> { // Bass Blaster: points -Z
                poseStack.translate(0.0F, 0.0F, 0.08F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(BASS_BLASTER_TEX));
                bassBlasterModel.renderAll(poseStack, vc, light, overlay);
            }
            case 4 -> { // Vurp's Sniper: points -Z
                poseStack.translate(0.0F, 0.08F, 0.05F);
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(SNIPER_TEX));
                sniperModel.renderAll(poseStack, vc, light, overlay);
            }
        }
        poseStack.popPose();
    }

    private void renderPowerCanisterItem(ItemStack stack, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
        ResourceLocation tex = CANISTER_IRON_TEX;
        Item item = stack.getItem();
        if (item == ModItems.POWER_CANISTER_GOLD.get()) tex = CANISTER_GOLD_TEX;
        else if (item == ModItems.POWER_CANISTER_DIAMOND.get()) tex = CANISTER_DIAMOND_TEX;
        else if (item == ModItems.POWER_CANISTER_EMERALD.get()) tex = CANISTER_EMERALD_TEX;

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(1.20F, -1.20F, -1.20F);
        poseStack.translate(0.0F, 0.3125F, 0.0F);

        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(tex));
        powerCanisterModel.renderAll(poseStack, vc, light, overlay);
        poseStack.popPose();

        int stored = PowerCanisterItem.getStored(stack);
        if (stored > 0 && item instanceof PowerCanisterItem pci) {
            float ratio = Mth.clamp((float) stored / pci.getCapacity(), 0.1F, 1.0F);
            float h = 0.08F + 0.56F * ratio;
            VertexConsumer glow = buf.getBuffer(RenderType.entityTranslucentEmissive(CRYSTAL_TEX));
            drawCube(poseStack, glow, 0.41F, 0.16F, 0.41F, 0.59F, 0.16F + h, 0.59F,
                    0xD800E5FF, LightTexture.FULL_BRIGHT, overlay);
        }
    }

    private void renderDataCoreItem(int rgbColor, PoseStack poseStack, MultiBufferSource buf, int light, int overlay) {
        VertexConsumer baseVc = buf.getBuffer(RenderType.entityCutoutNoCull(DATA_CORE_BASE));
        drawCube(poseStack, baseVc, 0.12F, 0.12F, 0.12F, 0.88F, 0.88F, 0.88F,
                0xFFFFFFFF, light, overlay);

        VertexConsumer glowVc = buf.getBuffer(RenderType.entityTranslucentEmissive(DATA_CORE_OVERLAY));
        drawCube(poseStack, glowVc, 0.118F, 0.118F, 0.118F, 0.882F, 0.882F, 0.882F,
                0xFF000000 | (rgbColor & 0xFFFFFF), LightTexture.FULL_BRIGHT, overlay);
    }

    @FunctionalInterface
    private interface ConsumerDraw {
        void draw(VertexConsumer vc);
    }

    private static void renderLitMachine(
            PoseStack poseStack, MultiBufferSource buf, int light, int overlay,
            float scale, float centerYModel,
            ResourceLocation baseTex, ResourceLocation lightTex,
            ConsumerDraw drawBase, ConsumerDraw drawLights
    ) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.scale(scale, -scale, -scale);
        poseStack.translate(0.0F, -centerYModel, 0.0F);

        VertexConsumer baseVc = buf.getBuffer(RenderType.entityTranslucent(baseTex));
        drawBase.draw(baseVc);

        VertexConsumer lightVc = buf.getBuffer(RenderType.entityTranslucentEmissive(lightTex));
        drawLights.draw(lightVc);
        poseStack.popPose();
    }

    private static void drawCube(
            PoseStack poseStack, VertexConsumer vc,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int argb, int light, int overlay
    ) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        quad(vc, pose, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, argb, light, overlay);
        quad(vc, pose, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, argb, light, overlay);
        quad(vc, pose, m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, argb, light, overlay);
        quad(vc, pose, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, argb, light, overlay);
        quad(vc, pose, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, argb, light, overlay);
        quad(vc, pose, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, argb, light, overlay);
    }

    private static void quad(
            VertexConsumer vc, PoseStack.Pose pose, Matrix4f m,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int argb, int light, int overlay
    ) {
        vc.addVertex(m, x0, y0, z0).setColor(argb).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(argb).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(argb).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(argb).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
