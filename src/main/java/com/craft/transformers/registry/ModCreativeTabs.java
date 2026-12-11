package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.energy.PowerCanisterItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TransformersMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TRANSFORMERS_TAB =
            CREATIVE_TABS.register("transformers", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.transformers"))
                    .icon(() -> ModItems.CLOUDTRAP_HEAD.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        // Ground Bridge Portal System
                        output.accept(ModBlocks.GROUND_BRIDGE_FRAME.get());
                        output.accept(ModBlocks.GROUND_BRIDGE_CONTROL_PANEL.get());
                        output.accept(ModItems.CSD.get());
                        output.accept(ModItems.GROUND_BRIDGE_REMOTE.get());
                        output.accept(ModItems.SPACE_BRIDGE_CORE.get());
                        output.accept(ModItems.LEVELER_CORE.get());
                        output.accept(ModItems.RANGE_CORE.get());

                        // Energon Power & Extraction Network
                        output.accept(ModBlocks.ENERGON_PROCESSOR.get());
                        output.accept(ModBlocks.ENERGON_FLUID_TANK.get());
                        output.accept(ModBlocks.ENERGON_TRANSMITTER.get());
                        output.accept(ModBlocks.ENERGY_RELAY.get());
                        output.accept(ModBlocks.RELAY_TORCH.get());
                        output.accept(ModBlocks.ENERGY_COLUMN.get());
                        output.accept(ModBlocks.ENERGY_PORT.get());
                        output.accept(ModBlocks.ISOTOPIC_CONDENSER.get());
                        output.accept(ModItems.FUEL_CANISTER.get());
                        output.accept(ModItems.CREATIVE_FUEL_CANISTER.get());
                        acceptPowerCanister(output, ModItems.POWER_CANISTER_IRON.get());
                        acceptPowerCanister(output, ModItems.POWER_CANISTER_GOLD.get());
                        acceptPowerCanister(output, ModItems.POWER_CANISTER_DIAMOND.get());
                        acceptPowerCanister(output, ModItems.POWER_CANISTER_EMERALD.get());

                        // Workshop & Cyberforming
                        output.accept(ModBlocks.ASSEMBLY_TABLE.get());
                        output.accept(ModBlocks.ALLOY_CRUCIBLE.get());
                        output.accept(ModBlocks.DISPLAY_STATION.get());
                        output.accept(ModBlocks.DISPLAY_PEDESTAL.get());
                        output.accept(ModBlocks.TRANSFORMIUM_SEED.get());
                        output.accept(ModItems.ORBITAL_BEACON.get());
                        output.accept(ModItems.GESTALT_CORE.get());
                        output.accept(ModItems.ENIGMA_OF_COMBINATION.get());
                        output.accept(ModBlocks.COSMIC_RUST.get());
                        output.accept(ModItems.TRANSFORMIUM_DETECTOR.get());
                        output.accept(ModItems.COMPONENT_BASE.get());
                        output.accept(ModItems.COLOR_COMPONENT.get());
                        output.accept(ModItems.ARMOR_COMPONENT.get());
                        output.accept(ModItems.DISPLAY_VEHICLE_CLOUDTRAP.get());
                        output.accept(ModItems.DISPLAY_VEHICLE_SKYSTRIKE.get());
                        output.accept(ModItems.DISPLAY_VEHICLE_PURGE.get());
                        output.accept(ModItems.DISPLAY_VEHICLE_SUBWOOFER.get());
                        output.accept(ModItems.DISPLAY_VEHICLE_VURP.get());
                        output.accept(ModItems.DISPLAY_VEHICLE_WARDEN.get());

                        // Cloudtrap Set & Weapons
                        output.accept(ModItems.CLOUDTRAP_HEAD.get());
                        output.accept(ModItems.CLOUDTRAP_TORSO.get());
                        output.accept(ModItems.CLOUDTRAP_LEGS.get());
                        output.accept(ModItems.CLOUDTRAP_FEET.get());
                        output.accept(ModItems.FLAME_THROWER.get());
                        output.accept(ModItems.MISSILE.get());

                        // Skystrike Set & Weapon
                        output.accept(ModItems.SKYSTRIKE_HEAD.get());
                        output.accept(ModItems.SKYSTRIKE_TORSO.get());
                        output.accept(ModItems.SKYSTRIKE_LEGS.get());
                        output.accept(ModItems.SKYSTRIKE_FEET.get());
                        output.accept(ModItems.SKYSTRIKES_CROSSBOW.get());

                        // Purge Set, Weapon & Tank Ammo
                        output.accept(ModItems.PURGE_HEAD.get());
                        output.accept(ModItems.PURGE_TORSO.get());
                        output.accept(ModItems.PURGE_LEGS.get());
                        output.accept(ModItems.PURGE_FEET.get());
                        output.accept(ModItems.PURGES_KATANA.get());
                        output.accept(ModItems.TANK_SHELL.get());

                        // Subwoofer Set & Weapon
                        output.accept(ModItems.SUBWOOFER_HEAD.get());
                        output.accept(ModItems.SUBWOOFER_TORSO.get());
                        output.accept(ModItems.SUBWOOFER_LEGS.get());
                        output.accept(ModItems.SUBWOOFER_FEET.get());
                        output.accept(ModItems.BASS_BLASTER.get());

                        // Vurp Set & Weapon
                        output.accept(ModItems.VURP_HEAD.get());
                        output.accept(ModItems.VURP_TORSO.get());
                        output.accept(ModItems.VURP_LEGS.get());
                        output.accept(ModItems.VURP_FEET.get());
                        output.accept(ModItems.VURPS_SNIPER.get());

                        // Warden Prime Set
                        output.accept(ModItems.WARDEN_HEAD.get());
                        output.accept(ModItems.WARDEN_TORSO.get());
                        output.accept(ModItems.WARDEN_LEGS.get());
                        output.accept(ModItems.WARDEN_FEET.get());

                        // Ores & Resource Blocks
                        output.accept(ModBlocks.TRANSFORMIUM_ORE.get());
                        output.accept(ModBlocks.TRANSFORMIUM_STONE.get());
                        output.accept(ModBlocks.BLOCK_OF_TRANSFORMIUM.get());
                        output.accept(ModBlocks.BLOCK_OF_TRANSFORMIUM_ALLOY.get());
                        output.accept(ModBlocks.BLOCK_OF_CRUDE_FLUX_ALLOY.get());
                        output.accept(ModBlocks.BLOCK_OF_REFINED_FLUX_ALLOY.get());
                        output.accept(ModBlocks.BLOCK_OF_ENERGON_ALLOY.get());
                        output.accept(ModBlocks.ENERGON_ORE.get());
                        output.accept(ModBlocks.ENERGON_CRYSTAL.get());
                        output.accept(ModBlocks.RED_ENERGON_CRYSTAL.get());
                        output.accept(ModBlocks.ENERGON_CUBE.get());
                        output.accept(ModBlocks.RED_ENERGON_CUBE.get());

                        // Materials & Components
                        output.accept(ModItems.TRANSFORMIUM_FRAGMENT.get());
                        output.accept(ModItems.TRANSFORMIUM_ALLOY.get());
                        output.accept(ModItems.TRANSFORMIUM_ALLOY_NUGGET.get());
                        output.accept(ModItems.CRUDE_FLUX_ALLOY.get());
                        output.accept(ModItems.CRUDE_FLUX_ALLOY_NUGGET.get());
                        output.accept(ModItems.REFINED_FLUX_ALLOY.get());
                        output.accept(ModItems.REFINED_FLUX_ALLOY_NUGGET.get());
                        output.accept(ModItems.FOCUSING_CRYSTAL.get());
                        output.accept(ModItems.ENERGON_DUST.get());
                        output.accept(ModItems.ENERGON_CRYSTAL_SHARD.get());
                        output.accept(ModItems.RED_ENERGON_CRYSTAL_SHARD.get());
                        output.accept(ModItems.ENERGON_ALLOY.get());
                        output.accept(ModItems.ENERGON_ALLOY_NUGGET.get());
                        output.accept(ModItems.DARK_RED_DYE.get());
                        output.accept(ModItems.BEIGE_DYE.get());
                        output.accept(ModItems.DARK_GRAY_DYE.get());
                        output.accept(ModItems.PALE_GREEN_DYE.get());
                        output.accept(ModItems.PALE_BROWN_DYE.get());
                        output.accept(ModItems.IRON_POLE.get());
                        output.accept(ModItems.IRON_SUPPORT.get());
                        output.accept(ModItems.CANISTER_LID.get());
                        output.accept(ModItems.LCD_PANEL.get());
                        output.accept(ModItems.CRUDE_ALLOY_WIRE.get());
                        output.accept(ModItems.REFINED_ALLOY_WIRE.get());
                        output.accept(ModItems.ENERGON_COIL.get());
                        output.accept(ModItems.TRANSMISSION_ORB.get());
                        output.accept(ModItems.ENERGY_CONVERTER.get());
                        output.accept(ModItems.SUPERCONDUCTOR.get());
                        output.accept(ModItems.SINGULARITY.get());
                        output.accept(ModItems.BASIC_CIRCUIT.get());
                        output.accept(ModItems.IMPROVED_CIRCUIT.get());
                        output.accept(ModItems.ADVANCED_CIRCUIT.get());
                        output.accept(ModItems.OPTIC_SENSOR.get());
                        output.accept(ModItems.PROTOFORM_HEAD.get());
                        output.accept(ModItems.TRANSFORMIUM_ALLOY_ROD.get());
                        output.accept(ModItems.STANDARD_ENGINE.get());
                        output.accept(ModItems.JET_THRUSTER.get());
                        output.accept(ModItems.SMALL_THRUSTER.get());
                        output.accept(ModItems.WHEEL.get());

                        // Armor Assembly Sub-Parts
                        output.accept(ModItems.SKYSTRIKES_WING.get());
                        output.accept(ModItems.SKYSTRIKES_SHOULDER_PAD.get());
                        output.accept(ModItems.SKYSTRIKES_GAUNTLET.get());
                        output.accept(ModItems.SKYSTRIKE_TORSO_BASE.get());
                        output.accept(ModItems.SKYSTRIKES_GREAVE.get());
                        output.accept(ModItems.TANK_TURRET_BASE.get());
                        output.accept(ModItems.TANK_BARREL.get());
                        output.accept(ModItems.TANK_TURRET.get());
                        output.accept(ModItems.TANK_TRACK.get());
                        output.accept(ModItems.PURGES_PAULDRON.get());
                        output.accept(ModItems.PURGES_GAUNTLET.get());
                        output.accept(ModItems.PURGE_TORSO_BASE.get());
                        output.accept(ModItems.PURGES_GREAVE.get());
                        output.accept(ModItems.VURPS_SHOULDER_PAD.get());
                        output.accept(ModItems.VURPS_GAUNTLET.get());
                        output.accept(ModItems.VURP_TORSO_BASE.get());
                        output.accept(ModItems.VURPS_GREAVE.get());
                        output.accept(ModItems.VURPS_FACEMASK.get());
                        output.accept(ModItems.SUBWOOFERS_SHOULDER_PAD.get());
                        output.accept(ModItems.SUBWOOFERS_GAUNTLET.get());
                        output.accept(ModItems.SUBWOOFER_TORSO_BASE.get());
                        output.accept(ModItems.SUBWOOFERS_GREAVE.get());
                        output.accept(ModItems.SUBWOOFERS_VISOR.get());
                        output.accept(ModItems.CLOUDTRAPS_WING.get());
                        output.accept(ModItems.CLOUDTRAPS_PAULDRON.get());
                        output.accept(ModItems.CLOUDTRAPS_GAUNTLET.get());
                        output.accept(ModItems.CLOUDTRAP_TORSO_BASE.get());
                        output.accept(ModItems.CLOUDTRAPS_GREAVE.get());
                        output.accept(ModItems.CLOUDTRAPS_VISOR.get());
                        output.accept(ModItems.TRANSFORMER_SPAWN_EGG.get());
                        for (var deco : ModBlocks.DECORATIVE_COLOR_BLOCKS) {
                            output.accept(deco.get());
                        }
                    })
                    .build());

    private static void acceptPowerCanister(CreativeModeTab.Output output, PowerCanisterItem item) {
        output.accept(item.getDefaultInstance());
        output.accept(item.createFullStack());
    }

    private ModCreativeTabs() {}
}
