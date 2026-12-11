package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableBlock;
import com.craft.transformers.energy.EnergonFluidTankBlock;
import com.craft.transformers.energy.EnergonProcessorBlock;
import com.craft.transformers.energy.EnergonTransmitterBlock;
import com.craft.transformers.energy.EnergyColumnBlock;
import com.craft.transformers.energy.EnergyPortBlock;
import com.craft.transformers.energy.IsoCondenserBlock;
import com.craft.transformers.energy.RelayTorchBlock;
import com.craft.transformers.energy.RelayTowerBlock;
import com.craft.transformers.groundbridge.EnergonCrystalBlock;
import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlock;
import com.craft.transformers.groundbridge.GroundBridgeFrameBlock;
import com.craft.transformers.groundbridge.GroundBridgeTeleporterBlock;
import com.craft.transformers.workshop.AlloyCrucibleBlock;
import com.craft.transformers.workshop.CosmicRustBlock;
import com.craft.transformers.workshop.DisplayPedestalBlock;
import com.craft.transformers.workshop.DisplayStationBlock;
import com.craft.transformers.workshop.TransformiumSeedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TransformersMod.MOD_ID);

    public static final DeferredBlock<Block> TRANSFORMIUM_ORE = registerWithItem("transformium_ore", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 120.0F)
                    .sound(SoundType.STONE)));

    public static final DeferredBlock<Block> TRANSFORMIUM_STONE = registerWithItem("transformium_stone", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 120.0F)
                    .sound(SoundType.DEEPSLATE)));

    public static final DeferredBlock<Block> BLOCK_OF_TRANSFORMIUM = registerWithItem("block_of_transformium", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(6.0F, 600.0F)
                    .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredBlock<Block> BLOCK_OF_TRANSFORMIUM_ALLOY = registerWithItem("block_of_transformium_alloy", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(6.0F, 60.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> BLOCK_OF_CRUDE_FLUX_ALLOY = registerWithItem("block_of_crude_flux_alloy", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 30.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> BLOCK_OF_REFINED_FLUX_ALLOY = registerWithItem("block_of_refined_flux_alloy", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .requiresCorrectToolForDrops()
                    .strength(6.0F, 45.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> BLOCK_OF_ENERGON_ALLOY = registerWithItem("block_of_energon_alloy", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops()
                    .strength(6.0F, 45.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> ENERGON_ORE = registerWithItem("energon_ore", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 15.0F)
                    .lightLevel(s -> 7)
                    .sound(SoundType.STONE)));

    public static final DeferredBlock<EnergonCrystalBlock> ENERGON_CRYSTAL = registerWithItem("energon_crystal", () ->
            new EnergonCrystalBlock(0x0080FF, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND)
                    .noCollission()
                    .noOcclusion()
                    .strength(2.5F, 8.0F)
                    .lightLevel(s -> 11)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<EnergonCrystalBlock> RED_ENERGON_CRYSTAL = registerWithItem("red_energon_crystal", () ->
            new EnergonCrystalBlock(0xFF0000, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .noCollission()
                    .noOcclusion()
                    .strength(2.5F, 8.0F)
                    .lightLevel(s -> 11)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<Block> ENERGON_CUBE = registerWithItem("energon_cube", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND)
                    .strength(2.5F, 10.0F)
                    .lightLevel(s -> 13)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<Block> RED_ENERGON_CUBE = registerWithItem("red_energon_cube", () ->
            new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.5F, 10.0F)
                    .lightLevel(s -> 13)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<GroundBridgeFrameBlock> GROUND_BRIDGE_FRAME = registerWithItem("ground_bridge_frame", () ->
            new GroundBridgeFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 12.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<GroundBridgeControlPanelBlock> GROUND_BRIDGE_CONTROL_PANEL = registerWithItem("ground_bridge_control_panel", () ->
            new GroundBridgeControlPanelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(3.5F, 12.0F)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<GroundBridgeTeleporterBlock> GROUND_BRIDGE_TELEPORTER = BLOCKS.register("ground_bridge_teleporter", () ->
            new GroundBridgeTeleporterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .noCollission()
                    .noOcclusion()
                    .strength(-1.0F, 3600000.0F)
                    .lightLevel(s -> 14)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.GLASS)));

    // Energon Power & Machine Network
    public static final DeferredBlock<EnergonProcessorBlock> ENERGON_PROCESSOR = registerWithItem("energon_processor", () ->
            new EnergonProcessorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(3.5F, 12.0F)
                    .lightLevel(s -> 4)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<EnergonTransmitterBlock> ENERGON_TRANSMITTER = registerWithItem("energon_transmitter", () ->
            new EnergonTransmitterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(4.0F, 15.0F)
                    .lightLevel(s -> 10)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<RelayTowerBlock> ENERGY_RELAY = registerWithItem("energy_relay", () ->
            new RelayTowerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(3.0F, 10.0F)
                    .lightLevel(s -> 6)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<EnergyColumnBlock> ENERGY_COLUMN = registerWithItem("energy_column", () ->
            new EnergyColumnBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(4.0F, 15.0F)
                    .lightLevel(s -> 8)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<IsoCondenserBlock> ISOTOPIC_CONDENSER = registerWithItem("isotopic_condenser", () ->
            new IsoCondenserBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .strength(3.5F, 12.0F)
                    .lightLevel(s -> 6)
                    .sound(SoundType.METAL)));

    // Workshop & Cyberforming
    public static final DeferredBlock<AlloyCrucibleBlock> ALLOY_CRUCIBLE = registerWithItem("alloy_crucible", () ->
            new AlloyCrucibleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 12.0F)
                    .lightLevel(s -> s.getValue(AlloyCrucibleBlock.ACTIVE) ? 10 : (s.getValue(AlloyCrucibleBlock.POWERED) ? 4 : 0))
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<DisplayStationBlock> DISPLAY_STATION = registerWithItem("display_station", () ->
            new DisplayStationBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 12.0F)
                    .lightLevel(s -> 4)
                    .pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<DisplayPedestalBlock> DISPLAY_PEDESTAL = registerWithItem("display_pedestal", () ->
            new DisplayPedestalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)));

    public static final DeferredBlock<TransformiumSeedBlock> TRANSFORMIUM_SEED = registerWithItem("transformium_seed", () ->
            new TransformiumSeedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(2.5F, 8.0F)
                    .lightLevel(s -> 7)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<AssemblyTableBlock> ASSEMBLY_TABLE = registerWithItem("assembly_table", () ->
            new AssemblyTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 12.0F)
                    .lightLevel(s -> 5)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<EnergonFluidTankBlock> ENERGON_FLUID_TANK = registerWithItem("energon_fluid_tank", () ->
            new EnergonFluidTankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .noOcclusion()
                    .strength(2.5F, 8.0F)
                    .lightLevel(s -> 8)
                    .sound(SoundType.GLASS)));

    public static final DeferredBlock<RelayTorchBlock> RELAY_TORCH = registerWithItem("energy_relay_torch", () ->
            new RelayTorchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noCollission()
                    .noOcclusion()
                    .strength(1.5F, 6.0F)
                    .lightLevel(s -> 8)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<EnergyPortBlock> ENERGY_PORT = registerWithItem("energy_port", () ->
            new EnergyPortBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 12.0F)
                    .lightLevel(s -> 4)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<CosmicRustBlock> COSMIC_RUST = registerWithItem("cosmic_rust", () ->
            new CosmicRustBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .randomTicks()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)));

    public static final List<DeferredBlock<Block>> DECORATIVE_COLOR_BLOCKS = new ArrayList<>();

    static {
        String[] colorIds = {"dark_red", "beige", "dark_gray", "pale_green", "pale_brown"};
        MapColor[] mapColors = {MapColor.COLOR_RED, MapColor.SAND, MapColor.COLOR_GRAY, MapColor.COLOR_LIGHT_GREEN, MapColor.DIRT};
        for (int i = 0; i < colorIds.length; i++) {
            String c = colorIds[i];
            MapColor mc = mapColors[i];
            DECORATIVE_COLOR_BLOCKS.add(registerWithItem("wool_" + c, () ->
                    new Block(BlockBehaviour.Properties.of().mapColor(mc).strength(0.8F).sound(SoundType.WOOL))));
            DECORATIVE_COLOR_BLOCKS.add(registerWithItem("carpet_" + c, () ->
                    new CarpetBlock(BlockBehaviour.Properties.of().mapColor(mc).strength(0.1F).sound(SoundType.WOOL))));
            DECORATIVE_COLOR_BLOCKS.add(registerWithItem("stained_hardened_clay_" + c, () ->
                    new Block(BlockBehaviour.Properties.of().mapColor(mc).requiresCorrectToolForDrops().strength(1.25F, 4.2F).sound(SoundType.STONE))));
            DECORATIVE_COLOR_BLOCKS.add(registerWithItem("stained_glass_" + c, () ->
                    new TransparentBlock(BlockBehaviour.Properties.of().mapColor(mc).strength(0.3F).sound(SoundType.GLASS)
                            .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false))));
            DECORATIVE_COLOR_BLOCKS.add(registerWithItem("stained_glass_pane_" + c, () ->
                    new IronBarsBlock(BlockBehaviour.Properties.of().mapColor(mc).strength(0.3F).sound(SoundType.GLASS).noOcclusion())));
        }
    }

    private static <T extends Block> DeferredBlock<T> registerWithItem(String name, Supplier<T> supplier) {
        DeferredBlock<T> block = BLOCKS.register(name, supplier);
        ModItems.ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }

    private ModBlocks() {}
}
