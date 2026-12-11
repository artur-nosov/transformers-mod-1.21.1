package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableBlockEntity;
import com.craft.transformers.energy.EnergonFluidTankBlockEntity;
import com.craft.transformers.energy.EnergonProcessorBlockEntity;
import com.craft.transformers.energy.EnergonTransmitterBlockEntity;
import com.craft.transformers.energy.EnergyColumnBlockEntity;
import com.craft.transformers.energy.EnergyPortBlockEntity;
import com.craft.transformers.energy.IsoCondenserBlockEntity;
import com.craft.transformers.energy.RelayTorchBlockEntity;
import com.craft.transformers.energy.RelayTowerBlockEntity;
import com.craft.transformers.groundbridge.EnergonCrystalBlockEntity;
import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import com.craft.transformers.groundbridge.GroundBridgeFrameBlockEntity;
import com.craft.transformers.groundbridge.GroundBridgeTeleporterBlockEntity;
import com.craft.transformers.workshop.AlloyCrucibleBlockEntity;
import com.craft.transformers.workshop.DisplayPedestalBlockEntity;
import com.craft.transformers.workshop.DisplayStationBlockEntity;
import com.craft.transformers.workshop.TransformiumSeedBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TransformersMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GroundBridgeFrameBlockEntity>> GROUND_BRIDGE_FRAME =
            BLOCK_ENTITIES.register("ground_bridge_frame", () ->
                    BlockEntityType.Builder.of(GroundBridgeFrameBlockEntity::new, ModBlocks.GROUND_BRIDGE_FRAME.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GroundBridgeControlPanelBlockEntity>> GROUND_BRIDGE_CONTROL_PANEL =
            BLOCK_ENTITIES.register("ground_bridge_control_panel", () ->
                    BlockEntityType.Builder.of(GroundBridgeControlPanelBlockEntity::new, ModBlocks.GROUND_BRIDGE_CONTROL_PANEL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GroundBridgeTeleporterBlockEntity>> GROUND_BRIDGE_TELEPORTER =
            BLOCK_ENTITIES.register("ground_bridge_teleporter", () ->
                    BlockEntityType.Builder.of(GroundBridgeTeleporterBlockEntity::new, ModBlocks.GROUND_BRIDGE_TELEPORTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergonCrystalBlockEntity>> ENERGON_CRYSTAL =
            BLOCK_ENTITIES.register("energon_crystal", () ->
                    BlockEntityType.Builder.of(
                            EnergonCrystalBlockEntity::new,
                            ModBlocks.ENERGON_CRYSTAL.get(),
                            ModBlocks.RED_ENERGON_CRYSTAL.get()
                    ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergonProcessorBlockEntity>> ENERGON_PROCESSOR =
            BLOCK_ENTITIES.register("energon_processor", () ->
                    BlockEntityType.Builder.of(EnergonProcessorBlockEntity::new, ModBlocks.ENERGON_PROCESSOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergonTransmitterBlockEntity>> ENERGON_TRANSMITTER =
            BLOCK_ENTITIES.register("energon_transmitter", () ->
                    BlockEntityType.Builder.of(EnergonTransmitterBlockEntity::new, ModBlocks.ENERGON_TRANSMITTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayTowerBlockEntity>> RELAY_TOWER =
            BLOCK_ENTITIES.register("energy_relay", () ->
                    BlockEntityType.Builder.of(RelayTowerBlockEntity::new, ModBlocks.ENERGY_RELAY.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyColumnBlockEntity>> ENERGY_COLUMN =
            BLOCK_ENTITIES.register("energy_column", () ->
                    BlockEntityType.Builder.of(EnergyColumnBlockEntity::new, ModBlocks.ENERGY_COLUMN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IsoCondenserBlockEntity>> ISO_CONDENSER =
            BLOCK_ENTITIES.register("isotopic_condenser", () ->
                    BlockEntityType.Builder.of(IsoCondenserBlockEntity::new, ModBlocks.ISOTOPIC_CONDENSER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloyCrucibleBlockEntity>> ALLOY_CRUCIBLE =
            BLOCK_ENTITIES.register("alloy_crucible", () ->
                    BlockEntityType.Builder.of(AlloyCrucibleBlockEntity::new, ModBlocks.ALLOY_CRUCIBLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DisplayStationBlockEntity>> DISPLAY_STATION =
            BLOCK_ENTITIES.register("display_station", () ->
                    BlockEntityType.Builder.of(DisplayStationBlockEntity::new, ModBlocks.DISPLAY_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DisplayPedestalBlockEntity>> DISPLAY_PEDESTAL =
            BLOCK_ENTITIES.register("display_pedestal", () ->
                    BlockEntityType.Builder.of(DisplayPedestalBlockEntity::new, ModBlocks.DISPLAY_PEDESTAL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransformiumSeedBlockEntity>> TRANSFORMIUM_SEED =
            BLOCK_ENTITIES.register("transformium_seed", () ->
                    BlockEntityType.Builder.of(TransformiumSeedBlockEntity::new, ModBlocks.TRANSFORMIUM_SEED.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AssemblyTableBlockEntity>> ASSEMBLY_TABLE =
            BLOCK_ENTITIES.register("assembly_table", () ->
                    BlockEntityType.Builder.of(AssemblyTableBlockEntity::new, ModBlocks.ASSEMBLY_TABLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergonFluidTankBlockEntity>> ENERGON_FLUID_TANK =
            BLOCK_ENTITIES.register("energon_fluid_tank", () ->
                    BlockEntityType.Builder.of(EnergonFluidTankBlockEntity::new, ModBlocks.ENERGON_FLUID_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayTorchBlockEntity>> RELAY_TORCH =
            BLOCK_ENTITIES.register("energy_relay_torch", () ->
                    BlockEntityType.Builder.of(RelayTorchBlockEntity::new, ModBlocks.RELAY_TORCH.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyPortBlockEntity>> ENERGY_PORT =
            BLOCK_ENTITIES.register("energy_port", () ->
                    BlockEntityType.Builder.of(EnergyPortBlockEntity::new, ModBlocks.ENERGY_PORT.get()).build(null));

    private ModBlockEntities() {}
}
