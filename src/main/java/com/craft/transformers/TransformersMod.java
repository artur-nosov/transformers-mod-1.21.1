package com.craft.transformers;

import com.craft.transformers.cloudtrap.CloudtrapController;
import com.craft.transformers.energy.EnergyPortBlockEntity;
import com.craft.transformers.gestalt.GestaltController;
import com.craft.transformers.meteor.ProtoformMeteorManager;
import com.craft.transformers.network.ModNetwork;
import com.craft.transformers.registry.ModArmorMaterials;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModCreativeTabs;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModEntities;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModMenus;
import com.craft.transformers.registry.ModSounds;
import com.craft.transformers.registry.ModWorldgen;
import com.craft.transformers.transformer.TransformerEntity;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(TransformersMod.MOD_ID)
public class TransformersMod {
    public static final String MOD_ID = "transformers";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public TransformersMod(IEventBus modEventBus) {
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModArmorMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModWorldgen.FEATURES.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(ModNetwork::register);
        modEventBus.addListener(TransformersMod::registerCapabilities);
        modEventBus.addListener(TransformersMod::registerAttributes);
        modEventBus.addListener(TransformersMod::registerSpawnPlacements);
        NeoForge.EVENT_BUS.register(CloudtrapController.class);
        NeoForge.EVENT_BUS.register(ProtoformMeteorManager.class);
        NeoForge.EVENT_BUS.register(GestaltController.class);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.TRANSFORMER.get(), TransformerEntity.createAttributes().build());
    }

    private static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.TRANSFORMER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                TransformerEntity::checkTransformerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ENERGY_PORT.get(),
                (be, side) -> be.getForgeEnergyStorage()
        );
    }
}
