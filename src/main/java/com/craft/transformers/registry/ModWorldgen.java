package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.worldgen.EnergonCrystalClusterFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldgen {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, TransformersMod.MOD_ID);

    public static final DeferredHolder<Feature<?>, EnergonCrystalClusterFeature> ENERGON_CRYSTAL_CLUSTER =
            FEATURES.register("energon_crystal_cluster", () ->
                    new EnergonCrystalClusterFeature(NoneFeatureConfiguration.CODEC));

    private ModWorldgen() {}
}
