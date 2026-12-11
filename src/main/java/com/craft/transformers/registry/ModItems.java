package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.CloudtrapArmorItem;
import com.craft.transformers.cloudtrap.FlamethrowerItem;
import com.craft.transformers.energy.EnergonFuelCanisterItem;
import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.gestalt.EnigmaOfCombinationItem;
import com.craft.transformers.gestalt.GestaltCoreItem;
import com.craft.transformers.groundbridge.CoordinateStorageDriveItem;
import com.craft.transformers.groundbridge.DataCoreItem;
import com.craft.transformers.groundbridge.DataCoreType;
import com.craft.transformers.groundbridge.GroundBridgeRemoteItem;
import com.craft.transformers.meteor.OrbitalBeaconItem;
import com.craft.transformers.transformer.BassBlasterItem;
import com.craft.transformers.transformer.DisplayVehicleItem;
import com.craft.transformers.transformer.PurgesKatanaItem;
import com.craft.transformers.transformer.SkystrikesCrossbowItem;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import com.craft.transformers.transformer.VurpsSniperItem;
import com.craft.transformers.workshop.TransformiumDetectorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TransformersMod.MOD_ID);

    // Core Materials & Components
    public static final DeferredItem<Item> TRANSFORMIUM_FRAGMENT = ITEMS.registerSimpleItem("transformium_fragment");
    public static final DeferredItem<Item> TRANSFORMIUM_ALLOY = ITEMS.registerSimpleItem("transformium_alloy");
    public static final DeferredItem<Item> TRANSFORMIUM_ALLOY_NUGGET = ITEMS.registerSimpleItem("transformium_alloy_nugget");
    public static final DeferredItem<Item> CRUDE_FLUX_ALLOY = ITEMS.registerSimpleItem("crude_flux_alloy");
    public static final DeferredItem<Item> CRUDE_FLUX_ALLOY_NUGGET = ITEMS.registerSimpleItem("crude_flux_alloy_nugget");
    public static final DeferredItem<Item> REFINED_FLUX_ALLOY = ITEMS.registerSimpleItem("refined_flux_alloy");
    public static final DeferredItem<Item> REFINED_FLUX_ALLOY_NUGGET = ITEMS.registerSimpleItem("refined_flux_alloy_nugget");
    public static final DeferredItem<Item> FOCUSING_CRYSTAL = ITEMS.registerSimpleItem("focusing_crystal");
    public static final DeferredItem<Item> ENERGON_DUST = ITEMS.registerSimpleItem("energon_dust");
    public static final DeferredItem<Item> ENERGON_CRYSTAL_SHARD = ITEMS.registerSimpleItem("energon_crystal_shard");
    public static final DeferredItem<Item> RED_ENERGON_CRYSTAL_SHARD = ITEMS.registerSimpleItem("red_energon_crystal_shard");
    public static final DeferredItem<Item> ENERGON_ALLOY = ITEMS.registerSimpleItem("energon_alloy");
    public static final DeferredItem<Item> ENERGON_ALLOY_NUGGET = ITEMS.registerSimpleItem("energon_alloy_nugget");

    // Authentic 1.7.10 Custom Dyes
    public static final DeferredItem<Item> DARK_RED_DYE = ITEMS.registerSimpleItem("dark_red_dye");
    public static final DeferredItem<Item> BEIGE_DYE = ITEMS.registerSimpleItem("beige_dye");
    public static final DeferredItem<Item> DARK_GRAY_DYE = ITEMS.registerSimpleItem("dark_gray_dye");
    public static final DeferredItem<Item> PALE_GREEN_DYE = ITEMS.registerSimpleItem("pale_green_dye");
    public static final DeferredItem<Item> PALE_BROWN_DYE = ITEMS.registerSimpleItem("pale_brown_dye");

    // Authentic 1.7.10 Tech & Mechanical Sub-Items
    public static final DeferredItem<Item> IRON_POLE = ITEMS.registerSimpleItem("iron_pole");
    public static final DeferredItem<Item> IRON_SUPPORT = ITEMS.registerSimpleItem("iron_support");
    public static final DeferredItem<Item> CANISTER_LID = ITEMS.registerSimpleItem("canister_lid");
    public static final DeferredItem<Item> LCD_PANEL = ITEMS.registerSimpleItem("lcd_panel");
    public static final DeferredItem<Item> CRUDE_ALLOY_WIRE = ITEMS.registerSimpleItem("crude_alloy_wire");
    public static final DeferredItem<Item> REFINED_ALLOY_WIRE = ITEMS.registerSimpleItem("refined_alloy_wire");
    public static final DeferredItem<Item> ENERGON_COIL = ITEMS.registerSimpleItem("energon_coil");
    public static final DeferredItem<Item> TRANSMISSION_ORB = ITEMS.registerSimpleItem("transmission_orb");
    public static final DeferredItem<Item> ENERGY_CONVERTER = ITEMS.registerSimpleItem("energy_converter");
    public static final DeferredItem<Item> SUPERCONDUCTOR = ITEMS.registerSimpleItem("superconductor");
    public static final DeferredItem<Item> SINGULARITY = ITEMS.register("singularity", () ->
            new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> BASIC_CIRCUIT = ITEMS.registerSimpleItem("basic_circuit");
    public static final DeferredItem<Item> IMPROVED_CIRCUIT = ITEMS.registerSimpleItem("improved_circuit");
    public static final DeferredItem<Item> ADVANCED_CIRCUIT = ITEMS.registerSimpleItem("advanced_circuit");
    public static final DeferredItem<Item> OPTIC_SENSOR = ITEMS.registerSimpleItem("optic_sensor");
    public static final DeferredItem<Item> PROTOFORM_HEAD = ITEMS.registerSimpleItem("protoform_head");
    public static final DeferredItem<Item> TRANSFORMIUM_ALLOY_ROD = ITEMS.registerSimpleItem("transformium_alloy_rod");
    public static final DeferredItem<Item> STANDARD_ENGINE = ITEMS.registerSimpleItem("standard_engine");
    public static final DeferredItem<Item> JET_THRUSTER = ITEMS.registerSimpleItem("jet_thruster");
    public static final DeferredItem<Item> SMALL_THRUSTER = ITEMS.registerSimpleItem("small_thruster");
    public static final DeferredItem<Item> WHEEL = ITEMS.registerSimpleItem("wheel");

    // Transformer Armor Assembly Sub-Parts
    public static final DeferredItem<Item> SKYSTRIKES_WING = ITEMS.registerSimpleItem("skystrikes_wing");
    public static final DeferredItem<Item> SKYSTRIKES_SHOULDER_PAD = ITEMS.registerSimpleItem("skystrikes_shoulder_pad");
    public static final DeferredItem<Item> SKYSTRIKES_GAUNTLET = ITEMS.registerSimpleItem("skystrikes_gauntlet");
    public static final DeferredItem<Item> SKYSTRIKE_TORSO_BASE = ITEMS.registerSimpleItem("skystrike_torso_base");
    public static final DeferredItem<Item> SKYSTRIKES_GREAVE = ITEMS.registerSimpleItem("skystrikes_greave");

    public static final DeferredItem<Item> TANK_TURRET_BASE = ITEMS.registerSimpleItem("tank_turret_base");
    public static final DeferredItem<Item> TANK_BARREL = ITEMS.registerSimpleItem("tank_barrel");
    public static final DeferredItem<Item> TANK_TURRET = ITEMS.registerSimpleItem("tank_turret");
    public static final DeferredItem<Item> TANK_TRACK = ITEMS.registerSimpleItem("tank_track");
    public static final DeferredItem<Item> PURGES_PAULDRON = ITEMS.registerSimpleItem("purges_pauldron");
    public static final DeferredItem<Item> PURGES_GAUNTLET = ITEMS.registerSimpleItem("purges_gauntlet");
    public static final DeferredItem<Item> PURGE_TORSO_BASE = ITEMS.registerSimpleItem("purge_torso_base");
    public static final DeferredItem<Item> PURGES_GREAVE = ITEMS.registerSimpleItem("purges_greave");

    public static final DeferredItem<Item> VURPS_SHOULDER_PAD = ITEMS.registerSimpleItem("vurps_shoulder_pad");
    public static final DeferredItem<Item> VURPS_GAUNTLET = ITEMS.registerSimpleItem("vurps_gauntlet");
    public static final DeferredItem<Item> VURP_TORSO_BASE = ITEMS.registerSimpleItem("vurp_torso_base");
    public static final DeferredItem<Item> VURPS_GREAVE = ITEMS.registerSimpleItem("vurps_greave");
    public static final DeferredItem<Item> VURPS_FACEMASK = ITEMS.registerSimpleItem("vurps_facemask");

    public static final DeferredItem<Item> SUBWOOFERS_SHOULDER_PAD = ITEMS.registerSimpleItem("subwoofers_shoulder_pad");
    public static final DeferredItem<Item> SUBWOOFERS_GAUNTLET = ITEMS.registerSimpleItem("subwoofers_gauntlet");
    public static final DeferredItem<Item> SUBWOOFER_TORSO_BASE = ITEMS.registerSimpleItem("subwoofer_torso_base");
    public static final DeferredItem<Item> SUBWOOFERS_GREAVE = ITEMS.registerSimpleItem("subwoofers_greave");
    public static final DeferredItem<Item> SUBWOOFERS_VISOR = ITEMS.registerSimpleItem("subwoofers_visor");

    public static final DeferredItem<Item> CLOUDTRAPS_WING = ITEMS.registerSimpleItem("cloudtraps_wing");
    public static final DeferredItem<Item> CLOUDTRAPS_PAULDRON = ITEMS.registerSimpleItem("cloudtraps_pauldron");
    public static final DeferredItem<Item> CLOUDTRAPS_GAUNTLET = ITEMS.registerSimpleItem("cloudtraps_gauntlet");
    public static final DeferredItem<Item> CLOUDTRAP_TORSO_BASE = ITEMS.registerSimpleItem("cloudtrap_torso_base");
    public static final DeferredItem<Item> CLOUDTRAPS_GREAVE = ITEMS.registerSimpleItem("cloudtraps_greave");
    public static final DeferredItem<Item> CLOUDTRAPS_VISOR = ITEMS.registerSimpleItem("cloudtraps_visor");

    // Energon Fuel Canisters
    public static final DeferredItem<EnergonFuelCanisterItem> FUEL_CANISTER = ITEMS.register("fuel_canister", () ->
            new EnergonFuelCanisterItem(false, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<EnergonFuelCanisterItem> CREATIVE_FUEL_CANISTER = ITEMS.register("creative_fuel_canister", () ->
            new EnergonFuelCanisterItem(true, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Ground Bridge Devices & Data Cores
    public static final DeferredItem<CoordinateStorageDriveItem> CSD = ITEMS.register("csd", () ->
            new CoordinateStorageDriveItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GroundBridgeRemoteItem> GROUND_BRIDGE_REMOTE = ITEMS.register("ground_bridge_remote", () ->
            new GroundBridgeRemoteItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<DataCoreItem> SPACE_BRIDGE_CORE = ITEMS.register("space_bridge_core", () ->
            new DataCoreItem(DataCoreType.SPACE_BRIDGE, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<DataCoreItem> LEVELER_CORE = ITEMS.register("leveler_core", () ->
            new DataCoreItem(DataCoreType.LEVELER, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<DataCoreItem> RANGE_CORE = ITEMS.register("range_core", () ->
            new DataCoreItem(DataCoreType.RANGE, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Workshop & Cyberforming Devices
    public static final DeferredItem<TransformiumDetectorItem> TRANSFORMIUM_DETECTOR = ITEMS.register("transformium_detector", () ->
            new TransformiumDetectorItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<OrbitalBeaconItem> ORBITAL_BEACON = ITEMS.register("orbital_beacon", () ->
            new OrbitalBeaconItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<GestaltCoreItem> GESTALT_CORE = ITEMS.register("gestalt_core", () ->
            new GestaltCoreItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<EnigmaOfCombinationItem> ENIGMA_OF_COMBINATION = ITEMS.register("enigma_of_combination", () ->
            new EnigmaOfCombinationItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Cloudtrap Transformer Armor, Weapon, and Ammo
    public static final DeferredItem<CloudtrapArmorItem> CLOUDTRAP_HEAD = ITEMS.register("cloudtrap_head", () ->
            new CloudtrapArmorItem(ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(42)).rarity(Rarity.RARE)));

    public static final DeferredItem<CloudtrapArmorItem> CLOUDTRAP_TORSO = ITEMS.register("cloudtrap_torso", () ->
            new CloudtrapArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(42)).rarity(Rarity.RARE)));

    public static final DeferredItem<CloudtrapArmorItem> CLOUDTRAP_LEGS = ITEMS.register("cloudtrap_legs", () ->
            new CloudtrapArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(42)).rarity(Rarity.RARE)));

    public static final DeferredItem<CloudtrapArmorItem> CLOUDTRAP_FEET = ITEMS.register("cloudtrap_feet", () ->
            new CloudtrapArmorItem(ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(42)).rarity(Rarity.RARE)));

    public static final DeferredItem<FlamethrowerItem> FLAME_THROWER = ITEMS.register("flame_thrower", () ->
            new FlamethrowerItem(new Item.Properties().durability(1500).rarity(Rarity.RARE)));

    public static final DeferredItem<Item> MISSILE = ITEMS.registerSimpleItem("missile");

    // Skystrike Armor & Weapon
    public static final DeferredItem<TransformerArmorItem> SKYSTRIKE_HEAD = registerArmor("skystrike_head", TransformerType.SKYSTRIKE, ArmorItem.Type.HELMET);
    public static final DeferredItem<TransformerArmorItem> SKYSTRIKE_TORSO = registerArmor("skystrike_torso", TransformerType.SKYSTRIKE, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TransformerArmorItem> SKYSTRIKE_LEGS = registerArmor("skystrike_legs", TransformerType.SKYSTRIKE, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TransformerArmorItem> SKYSTRIKE_FEET = registerArmor("skystrike_feet", TransformerType.SKYSTRIKE, ArmorItem.Type.BOOTS);
    public static final DeferredItem<SkystrikesCrossbowItem> SKYSTRIKES_CROSSBOW = ITEMS.register("skystrikes_energon_crossbow", () ->
            new SkystrikesCrossbowItem(new Item.Properties().durability(1200).rarity(Rarity.RARE)));

    // Purge Armor, Weapon & Tank Ammo
    public static final DeferredItem<TransformerArmorItem> PURGE_HEAD = registerArmor("purge_head", TransformerType.PURGE, ArmorItem.Type.HELMET);
    public static final DeferredItem<TransformerArmorItem> PURGE_TORSO = registerArmor("purge_torso", TransformerType.PURGE, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TransformerArmorItem> PURGE_LEGS = registerArmor("purge_legs", TransformerType.PURGE, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TransformerArmorItem> PURGE_FEET = registerArmor("purge_feet", TransformerType.PURGE, ArmorItem.Type.BOOTS);
    public static final DeferredItem<PurgesKatanaItem> PURGES_KATANA = ITEMS.register("purges_katana", () ->
            new PurgesKatanaItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> TANK_SHELL = ITEMS.registerSimpleItem("tank_shell");

    // Subwoofer Armor & Weapon
    public static final DeferredItem<TransformerArmorItem> SUBWOOFER_HEAD = registerArmor("subwoofer_head", TransformerType.SUBWOOFER, ArmorItem.Type.HELMET);
    public static final DeferredItem<TransformerArmorItem> SUBWOOFER_TORSO = registerArmor("subwoofer_torso", TransformerType.SUBWOOFER, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TransformerArmorItem> SUBWOOFER_LEGS = registerArmor("subwoofer_legs", TransformerType.SUBWOOFER, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TransformerArmorItem> SUBWOOFER_FEET = registerArmor("subwoofer_feet", TransformerType.SUBWOOFER, ArmorItem.Type.BOOTS);
    public static final DeferredItem<BassBlasterItem> BASS_BLASTER = ITEMS.register("subwoofers_bass_blaster", () ->
            new BassBlasterItem(new Item.Properties().durability(1200).rarity(Rarity.RARE)));

    // Vurp Armor & Weapon
    public static final DeferredItem<TransformerArmorItem> VURP_HEAD = registerArmor("vurp_head", TransformerType.VURP, ArmorItem.Type.HELMET);
    public static final DeferredItem<TransformerArmorItem> VURP_TORSO = registerArmor("vurp_torso", TransformerType.VURP, ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TransformerArmorItem> VURP_LEGS = registerArmor("vurp_legs", TransformerType.VURP, ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TransformerArmorItem> VURP_FEET = registerArmor("vurp_feet", TransformerType.VURP, ArmorItem.Type.BOOTS);
    public static final DeferredItem<VurpsSniperItem> VURPS_SNIPER = ITEMS.register("vurps_sniper", () ->
            new VurpsSniperItem(new Item.Properties().durability(1200).rarity(Rarity.RARE)));

    // Warden Prime Epic Armor Set
    public static final DeferredItem<TransformerArmorItem> WARDEN_HEAD = registerWardenArmor("warden_head", ArmorItem.Type.HELMET);
    public static final DeferredItem<TransformerArmorItem> WARDEN_TORSO = registerWardenArmor("warden_torso", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TransformerArmorItem> WARDEN_LEGS = registerWardenArmor("warden_legs", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TransformerArmorItem> WARDEN_FEET = registerWardenArmor("warden_feet", ArmorItem.Type.BOOTS);

    // Power Canisters (Portable EmB Energy Cells)
    public static final DeferredItem<PowerCanisterItem> POWER_CANISTER_IRON = ITEMS.register("power_canister_iron", () ->
            new PowerCanisterItem(4_000, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<PowerCanisterItem> POWER_CANISTER_GOLD = ITEMS.register("power_canister_gold", () ->
            new PowerCanisterItem(8_000, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<PowerCanisterItem> POWER_CANISTER_DIAMOND = ITEMS.register("power_canister_diamond", () ->
            new PowerCanisterItem(16_000, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<PowerCanisterItem> POWER_CANISTER_EMERALD = ITEMS.register("power_canister_emerald", () ->
            new PowerCanisterItem(32_000, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // Customization & Display Components
    public static final DeferredItem<Item> COMPONENT_BASE = ITEMS.registerSimpleItem("component_base");
    public static final DeferredItem<Item> COLOR_COMPONENT = ITEMS.register("color_component", () ->
            new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> ARMOR_COMPONENT = ITEMS.registerSimpleItem("armor_component");

    // 3D Display Vehicle Miniatures
    public static final DeferredItem<DisplayVehicleItem> DISPLAY_VEHICLE_CLOUDTRAP = ITEMS.register("display_vehicle_cloudtrap", () ->
            new DisplayVehicleItem(TransformerType.CLOUDTRAP, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DisplayVehicleItem> DISPLAY_VEHICLE_SKYSTRIKE = ITEMS.register("display_vehicle_skystrike", () ->
            new DisplayVehicleItem(TransformerType.SKYSTRIKE, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DisplayVehicleItem> DISPLAY_VEHICLE_PURGE = ITEMS.register("display_vehicle_purge", () ->
            new DisplayVehicleItem(TransformerType.PURGE, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DisplayVehicleItem> DISPLAY_VEHICLE_SUBWOOFER = ITEMS.register("display_vehicle_subwoofer", () ->
            new DisplayVehicleItem(TransformerType.SUBWOOFER, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DisplayVehicleItem> DISPLAY_VEHICLE_VURP = ITEMS.register("display_vehicle_vurp", () ->
            new DisplayVehicleItem(TransformerType.VURP, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DisplayVehicleItem> DISPLAY_VEHICLE_WARDEN = ITEMS.register("display_vehicle_warden", () ->
            new DisplayVehicleItem(TransformerType.WARDEN, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Spawn Eggs
    public static final DeferredItem<DeferredSpawnEggItem> TRANSFORMER_SPAWN_EGG = ITEMS.register("transformer_spawn_egg", () ->
            new DeferredSpawnEggItem(ModEntities.TRANSFORMER, 0x2C353F, 0x00D8FF, new Item.Properties()));

    private static DeferredItem<TransformerArmorItem> registerWardenArmor(String name, ArmorItem.Type slot) {
        return ITEMS.register(name, () -> new TransformerArmorItem(
                TransformerType.WARDEN, slot, new Item.Properties().durability(slot.getDurability(50)).rarity(Rarity.EPIC)));
    }

    private static DeferredItem<TransformerArmorItem> registerArmor(String name, TransformerType tfType, ArmorItem.Type slot) {
        return ITEMS.register(name, () -> new TransformerArmorItem(
                tfType, slot, new Item.Properties().durability(slot.getDurability(42)).rarity(Rarity.RARE)));
    }

    private ModItems() {}
}
