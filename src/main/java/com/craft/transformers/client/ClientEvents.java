package com.craft.transformers.client;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.client.gui.AlloyCrucibleScreen;
import com.craft.transformers.client.gui.AssemblyTableScreen;
import com.craft.transformers.client.gui.CloudtrapHudOverlay;
import com.craft.transformers.client.gui.DisplayStationScreen;
import com.craft.transformers.client.gui.EnergonProcessorScreen;
import com.craft.transformers.client.gui.EnergonTankScreen;
import com.craft.transformers.client.gui.EnergyColumnScreen;
import com.craft.transformers.client.gui.GroundBridgeScreen;
import com.craft.transformers.client.gui.IsoCondenserScreen;
import com.craft.transformers.client.gui.TransmitterScreen;
import com.craft.transformers.client.renderer.CloudtrapPlayerRenderer;
import com.craft.transformers.client.renderer.EnergonCrystalRenderer;
import com.craft.transformers.client.renderer.EnergonMachineRenderers;
import com.craft.transformers.client.renderer.FlamethrowerFireRenderer;
import com.craft.transformers.client.renderer.GroundBridgeControlPanelRenderer;
import com.craft.transformers.client.renderer.GroundBridgeTeleporterRenderer;
import com.craft.transformers.client.renderer.MissileRenderer;
import com.craft.transformers.client.renderer.ProtoformPodRenderer;
import com.craft.transformers.client.renderer.TransformerProjectileRenderers;
import com.craft.transformers.client.renderer.TransformerEntityRenderer;
import com.craft.transformers.client.renderer.TransformersItemRenderer;
import com.craft.transformers.client.renderer.WorkshopRenderers;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.energy.EnergonFuelCanisterItem;
import com.craft.transformers.network.PlayerTransformPayload;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModEntities;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModMenus;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;

public final class ClientEvents {

    @EventBusSubscriber(modid = TransformersMod.MOD_ID, value = Dist.CLIENT)
    public static final class ModBusEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(
                        ModItems.GROUND_BRIDGE_REMOTE.get(),
                        ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "bound"),
                        (stack, level, entity, seed) ->
                                stack.get(ModDataComponents.STORED_TARGET.get()) != null ? 1.0F : 0.0F
                );
                ItemProperties.register(
                        ModItems.FUEL_CANISTER.get(),
                        ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "fill"),
                        (stack, level, entity, seed) -> {
                            EnergonFluidData fluid = EnergonFuelCanisterItem.getFluid(stack);
                            return fluid.isEmpty() ? 0.0F : (float) fluid.totalMb() / Math.max(1, fluid.capacity());
                        }
                );
            });
            NeoForge.EVENT_BUS.register(CloudtrapPlayerRenderer.class);
            NeoForge.EVENT_BUS.register(GameBusEvents.class);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModBlockEntities.GROUND_BRIDGE_TELEPORTER.get(), GroundBridgeTeleporterRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GROUND_BRIDGE_CONTROL_PANEL.get(), GroundBridgeControlPanelRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ENERGON_CRYSTAL.get(), EnergonCrystalRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ENERGON_PROCESSOR.get(), EnergonMachineRenderers.ProcessorRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ENERGON_TRANSMITTER.get(), EnergonMachineRenderers.TransmitterRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.RELAY_TOWER.get(), EnergonMachineRenderers.RelayTowerRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ENERGY_COLUMN.get(), EnergonMachineRenderers.EnergyColumnRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ISO_CONDENSER.get(), EnergonMachineRenderers.IsoCondenserRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ENERGON_FLUID_TANK.get(), EnergonMachineRenderers.FluidTankRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.RELAY_TORCH.get(), EnergonMachineRenderers.RelayTorchRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY_STATION.get(), WorkshopRenderers.DisplayStationRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY_PEDESTAL.get(), WorkshopRenderers.DisplayPedestalRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.TRANSFORMIUM_SEED.get(), WorkshopRenderers.TransformiumSeedBlockRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.ASSEMBLY_TABLE.get(), WorkshopRenderers.AssemblyTableRenderer::new);
            event.registerEntityRenderer(ModEntities.MISSILE.get(), MissileRenderer::new);
            event.registerEntityRenderer(ModEntities.FLAMETHROWER_FIRE.get(), FlamethrowerFireRenderer::new);
            event.registerEntityRenderer(ModEntities.TRANSFORMIUM_SEED.get(), WorkshopRenderers.TransformiumSeedEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.TANK_SHELL.get(), TransformerProjectileRenderers.TankShellRenderer::new);
            event.registerEntityRenderer(ModEntities.ENERGON_LASER.get(), TransformerProjectileRenderers.EnergonLaserRenderer::new);
            event.registerEntityRenderer(ModEntities.TRANSFORMER.get(), TransformerEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.BASS_CHARGE.get(), TransformerProjectileRenderers.BassChargeRenderer::new);
            event.registerEntityRenderer(ModEntities.PROTOFORM_POD.get(), ProtoformPodRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
            event.register((stack, tintIndex) -> {
                if (tintIndex == 1) {
                    EnergonFluidData fluid = EnergonFuelCanisterItem.getFluid(stack);
                    return 0xFF000000 | (fluid.getBlendedRgb() & 0xFFFFFF);
                }
                return 0xFFFFFFFF;
            }, ModItems.FUEL_CANISTER.get());
        }

        @SubscribeEvent
        public static void onRegisterScreens(RegisterMenuScreensEvent event) {
            event.register(ModMenus.GROUND_BRIDGE_MENU.get(), GroundBridgeScreen::new);
            event.register(ModMenus.ENERGON_PROCESSOR_MENU.get(), EnergonProcessorScreen::new);
            event.register(ModMenus.TRANSMITTER_MENU.get(), TransmitterScreen::new);
            event.register(ModMenus.ALLOY_CRUCIBLE_MENU.get(), AlloyCrucibleScreen::new);
            event.register(ModMenus.ASSEMBLY_TABLE_MENU.get(), AssemblyTableScreen::new);
            event.register(ModMenus.DISPLAY_STATION_MENU.get(), DisplayStationScreen::new);
            event.register(ModMenus.ENERGY_COLUMN_MENU.get(), EnergyColumnScreen::new);
            event.register(ModMenus.ISO_CONDENSER_MENU.get(), IsoCondenserScreen::new);
            event.register(ModMenus.ENERGON_TANK_MENU.get(), EnergonTankScreen::new);
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(ModKeyMappings.TRANSFORM);
            event.register(ModKeyMappings.FIRE_MISSILE);
            event.register(ModKeyMappings.STEALTH_FORCE);
            event.register(ModKeyMappings.ULTIMATE_ABILITY);
            event.register(ModKeyMappings.GESTALT_COMBINE);
        }

        @SubscribeEvent
        public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(
                    VanillaGuiLayers.HOTBAR,
                    ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "cloudtrap_hud"),
                    CloudtrapHudOverlay.INSTANCE
            );
        }

        @SubscribeEvent
        public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "ground_bridge_portal"),
                            DefaultVertexFormat.POSITION_TEX_COLOR
                    ),
                    shader -> GroundBridgeTeleporterRenderer.portalShader = shader
            );
        }

        @SubscribeEvent
        public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
            IClientItemExtensions ext = new IClientItemExtensions() {
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return TransformersItemRenderer.getInstance();
                }
            };
            event.registerItem(ext,
                    // 24 Armor pieces
                    ModItems.CLOUDTRAP_HEAD.get(), ModItems.CLOUDTRAP_TORSO.get(), ModItems.CLOUDTRAP_LEGS.get(), ModItems.CLOUDTRAP_FEET.get(),
                    ModItems.SKYSTRIKE_HEAD.get(), ModItems.SKYSTRIKE_TORSO.get(), ModItems.SKYSTRIKE_LEGS.get(), ModItems.SKYSTRIKE_FEET.get(),
                    ModItems.PURGE_HEAD.get(), ModItems.PURGE_TORSO.get(), ModItems.PURGE_LEGS.get(), ModItems.PURGE_FEET.get(),
                    ModItems.SUBWOOFER_HEAD.get(), ModItems.SUBWOOFER_TORSO.get(), ModItems.SUBWOOFER_LEGS.get(), ModItems.SUBWOOFER_FEET.get(),
                    ModItems.VURP_HEAD.get(), ModItems.VURP_TORSO.get(), ModItems.VURP_LEGS.get(), ModItems.VURP_FEET.get(),
                    ModItems.WARDEN_HEAD.get(), ModItems.WARDEN_TORSO.get(), ModItems.WARDEN_LEGS.get(), ModItems.WARDEN_FEET.get(),
                    // 6 Display Vehicles
                    ModItems.DISPLAY_VEHICLE_CLOUDTRAP.get(), ModItems.DISPLAY_VEHICLE_SKYSTRIKE.get(), ModItems.DISPLAY_VEHICLE_PURGE.get(),
                    ModItems.DISPLAY_VEHICLE_SUBWOOFER.get(), ModItems.DISPLAY_VEHICLE_VURP.get(), ModItems.DISPLAY_VEHICLE_WARDEN.get(),
                    // 5 Weapons
                    ModItems.FLAME_THROWER.get(), ModItems.SKYSTRIKES_CROSSBOW.get(), ModItems.PURGES_KATANA.get(),
                    ModItems.BASS_BLASTER.get(), ModItems.VURPS_SNIPER.get(),
                    // 4 Power Canisters
                    ModItems.POWER_CANISTER_IRON.get(), ModItems.POWER_CANISTER_GOLD.get(),
                    ModItems.POWER_CANISTER_DIAMOND.get(), ModItems.POWER_CANISTER_EMERALD.get(),
                    // 3 Data Cores
                    ModItems.SPACE_BRIDGE_CORE.get(), ModItems.RANGE_CORE.get(), ModItems.LEVELER_CORE.get(),
                    // 12 Machines & Crystals
                    ModBlocks.DISPLAY_STATION.get().asItem(),
                    ModBlocks.ASSEMBLY_TABLE.get().asItem(),
                    ModBlocks.ENERGON_PROCESSOR.get().asItem(),
                    ModBlocks.ENERGON_TRANSMITTER.get().asItem(),
                    ModBlocks.ENERGY_RELAY.get().asItem(),
                    ModBlocks.RELAY_TORCH.get().asItem(),
                    ModBlocks.ENERGY_COLUMN.get().asItem(),
                    ModBlocks.ISOTOPIC_CONDENSER.get().asItem(),
                    ModBlocks.GROUND_BRIDGE_CONTROL_PANEL.get().asItem(),
                    ModBlocks.TRANSFORMIUM_SEED.get().asItem(),
                    ModBlocks.ENERGON_CRYSTAL.get().asItem(),
                    ModBlocks.RED_ENERGON_CRYSTAL.get().asItem()
            );
        }
    }

    public static final class GameBusEvents {
        private static boolean prevJetpacking = false;
        private static boolean prevNitro = false;

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            if (player == null || mc.screen != null) {
                return;
            }

            TransformerType tfType = TransformerArmorItem.getFullSetType(player);
            boolean hasFullSet = tfType != null;
            TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);

            // Transform hotkey (C)
            while (ModKeyMappings.TRANSFORM.consumeClick()) {
                if (hasFullSet && !player.isPassenger()) {
                    PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_TOGGLE_TRANSFORM, true));
                }
            }

            // Fire Vehicle Weapon hotkey (V)
            while (ModKeyMappings.FIRE_MISSILE.consumeClick()) {
                if (hasFullSet && data.isFullyVehicle()) {
                    PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_FIRE_MISSILE, true));
                }
            }

            // Stealth Force toggle hotkey (G)
            while (ModKeyMappings.STEALTH_FORCE.consumeClick()) {
                if (hasFullSet && tfType.hasStealthForce() && data.isFullyVehicle()) {
                    PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_TOGGLE_STEALTH, true));
                }
            }

            // Suit Ultimate Ability hotkey (R)
            while (ModKeyMappings.ULTIMATE_ABILITY.consumeClick()) {
                if (hasFullSet && data.getAbilityCooldown() <= 0) {
                    PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_USE_ULTIMATE, true));
                }
            }

            // Gestalt Combine / Separate hotkey (X)
            while (ModKeyMappings.GESTALT_COMBINE.consumeClick()) {
                PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_TOGGLE_GESTALT, true));
            }

            // Robot-mode Jetpack (Cloudtrap/Warden) OR Stealth Force Ground Jump (Subwoofer/Vurp)
            boolean jetpacking = hasFullSet
                    && mc.options.keyJump.isDown()
                    && (
                            (tfType.hasJetpack() && !data.isVehicleMode() && data.getTransformTicks() < 10 && !player.getAbilities().flying)
                                    || (tfType.hasStealthForce() && data.isFullyVehicle() && data.isStealthForce())
                    );
            if (jetpacking != prevJetpacking) {
                prevJetpacking = jetpacking;
                data.setJetpacking(jetpacking);
                PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_SET_JETPACK, jetpacking));
            }

            // Vehicle-mode Nitro boost (hold Sprint / Left Ctrl)
            boolean nitro = hasFullSet && data.isFullyVehicle() && mc.options.keySprint.isDown();
            if (nitro != prevNitro) {
                prevNitro = nitro;
                data.setNitroBoosting(nitro);
                PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_SET_NITRO, nitro));
            }
        }

        @SubscribeEvent
        public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
            if (!event.isUseItem()) return;
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            if (player == null || TransformerArmorItem.getFullSetType(player) == null) return;
            TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
            if (data.isFullyVehicle()) {
                PacketDistributor.sendToServer(new PlayerTransformPayload(PlayerTransformPayload.ACTION_FIRE_MISSILE, true));
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
            Minecraft mc = Minecraft.getInstance();
            Player player = mc.player;
            if (player == null || TransformerArmorItem.getFullSetType(player) == null) return;
            TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
            float progress = data.getTransformProgress(1.0F);
            if (progress > 0.05F) {
                event.setDistance(event.getDistance() + progress * 2.2F);
            }
            float gp = data.getGestaltProgress(1.0F);
            if (gp > 0.01F) {
                event.setDistance(event.getDistance() + gp * 9.5F);
            }
        }

        @SubscribeEvent
        public static void onFovModifier(ComputeFovModifierEvent event) {
            Player player = event.getPlayer();
            if (player.isCrouching() && player.getMainHandItem().is(ModItems.VURPS_SNIPER.get())) {
                event.setNewFovModifier(event.getNewFovModifier() * 0.25F);
            }
        }
    }

    private ClientEvents() {}
}
