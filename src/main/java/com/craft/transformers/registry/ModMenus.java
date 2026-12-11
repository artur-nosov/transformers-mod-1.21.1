package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableMenu;
import com.craft.transformers.energy.EnergonProcessorMenu;
import com.craft.transformers.energy.EnergonTankMenu;
import com.craft.transformers.energy.EnergyColumnMenu;
import com.craft.transformers.energy.IsoCondenserMenu;
import com.craft.transformers.energy.TransmitterMenu;
import com.craft.transformers.groundbridge.GroundBridgeMenu;
import com.craft.transformers.workshop.AlloyCrucibleMenu;
import com.craft.transformers.workshop.DisplayStationMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TransformersMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<GroundBridgeMenu>> GROUND_BRIDGE_MENU =
            MENUS.register("ground_bridge", () -> IMenuTypeExtension.create(GroundBridgeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnergonProcessorMenu>> ENERGON_PROCESSOR_MENU =
            MENUS.register("energon_processor", () -> IMenuTypeExtension.create(EnergonProcessorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<TransmitterMenu>> TRANSMITTER_MENU =
            MENUS.register("energon_transmitter", () -> IMenuTypeExtension.create(TransmitterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AlloyCrucibleMenu>> ALLOY_CRUCIBLE_MENU =
            MENUS.register("alloy_crucible", () -> IMenuTypeExtension.create(AlloyCrucibleMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AssemblyTableMenu>> ASSEMBLY_TABLE_MENU =
            MENUS.register("assembly_table", () -> IMenuTypeExtension.create(AssemblyTableMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<DisplayStationMenu>> DISPLAY_STATION_MENU =
            MENUS.register("display_station", () -> IMenuTypeExtension.create(DisplayStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnergyColumnMenu>> ENERGY_COLUMN_MENU =
            MENUS.register("energy_column", () -> IMenuTypeExtension.create(EnergyColumnMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<IsoCondenserMenu>> ISO_CONDENSER_MENU =
            MENUS.register("isotopic_condenser", () -> IMenuTypeExtension.create(IsoCondenserMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnergonTankMenu>> ENERGON_TANK_MENU =
            MENUS.register("energon_fluid_tank", () -> IMenuTypeExtension.create(EnergonTankMenu::new));

    private ModMenus() {}
}
