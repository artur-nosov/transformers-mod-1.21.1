package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.transformer.ArmorColorData;
import com.mojang.serialization.Codec;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TransformersMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> STORED_TARGET =
            DATA_COMPONENTS.registerComponentType("stored_target", builder ->
                    builder.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EnergonFluidData>> ENERGON_FLUID =
            DATA_COMPONENTS.registerComponentType("energon_fluid", builder ->
                    builder.persistent(EnergonFluidData.CODEC).networkSynchronized(EnergonFluidData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DETECTOR_FUEL =
            DATA_COMPONENTS.registerComponentType("detector_fuel", builder ->
                    builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_ENERGON =
            DATA_COMPONENTS.registerComponentType("stored_energon", builder ->
                    builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ArmorColorData>> ARMOR_COLOR =
            DATA_COMPONENTS.registerComponentType("armor_color", builder ->
                    builder.persistent(ArmorColorData.CODEC).networkSynchronized(ArmorColorData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CROSSBOW_BLUE_MODE =
            DATA_COMPONENTS.registerComponentType("crossbow_blue_mode", builder ->
                    builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ARMOR_REINFORCED =
            DATA_COMPONENTS.registerComponentType("armor_reinforced", builder ->
                    builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    private ModDataComponents() {}
}
