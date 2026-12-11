package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.FlamethrowerFireEntity;
import com.craft.transformers.cloudtrap.MissileEntity;
import com.craft.transformers.meteor.ProtoformPodEntity;
import com.craft.transformers.transformer.BassChargeEntity;
import com.craft.transformers.transformer.EnergonLaserEntity;
import com.craft.transformers.transformer.TankShellEntity;
import com.craft.transformers.transformer.TransformerEntity;
import com.craft.transformers.workshop.TransformiumSeedEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TransformersMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MissileEntity>> MISSILE =
            ENTITY_TYPES.register("missile", () ->
                    EntityType.Builder.<MissileEntity>of(MissileEntity::new, MobCategory.MISC)
                            .sized(0.4F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build("missile"));

    public static final DeferredHolder<EntityType<?>, EntityType<FlamethrowerFireEntity>> FLAMETHROWER_FIRE =
            ENTITY_TYPES.register("flamethrower_fire", () ->
                    EntityType.Builder.<FlamethrowerFireEntity>of(FlamethrowerFireEntity::new, MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(4)
                            .updateInterval(2)
                            .build("flamethrower_fire"));

    public static final DeferredHolder<EntityType<?>, EntityType<TransformiumSeedEntity>> TRANSFORMIUM_SEED =
            ENTITY_TYPES.register("transformium_seed", () ->
                    EntityType.Builder.<TransformiumSeedEntity>of(TransformiumSeedEntity::new, MobCategory.MISC)
                            .sized(0.75F, 1.1F)
                            .clientTrackingRange(12)
                            .updateInterval(2)
                            .fireImmune()
                            .build("transformium_seed"));

    public static final DeferredHolder<EntityType<?>, EntityType<TankShellEntity>> TANK_SHELL =
            ENTITY_TYPES.register("tank_shell", () ->
                    EntityType.Builder.<TankShellEntity>of(TankShellEntity::new, MobCategory.MISC)
                            .sized(0.45F, 0.45F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build("tank_shell"));

    public static final DeferredHolder<EntityType<?>, EntityType<EnergonLaserEntity>> ENERGON_LASER =
            ENTITY_TYPES.register("energon_laser", () ->
                    EntityType.Builder.<EnergonLaserEntity>of(EnergonLaserEntity::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build("energon_laser"));

    public static final DeferredHolder<EntityType<?>, EntityType<TransformerEntity>> TRANSFORMER =
            ENTITY_TYPES.register("transformer", () ->
                    EntityType.Builder.<TransformerEntity>of(TransformerEntity::new, MobCategory.CREATURE)
                            .sized(0.85F, 2.05F)
                            .clientTrackingRange(10)
                            .updateInterval(2)
                            .build("transformer"));

    public static final DeferredHolder<EntityType<?>, EntityType<BassChargeEntity>> BASS_CHARGE =
            ENTITY_TYPES.register("bass_charge", () ->
                    EntityType.Builder.<BassChargeEntity>of(BassChargeEntity::new, MobCategory.MISC)
                            .sized(0.9F, 0.9F)
                            .clientTrackingRange(8)
                            .updateInterval(2)
                            .build("bass_charge"));

    public static final DeferredHolder<EntityType<?>, EntityType<ProtoformPodEntity>> PROTOFORM_POD =
            ENTITY_TYPES.register("protoform_pod", () ->
                    EntityType.Builder.<ProtoformPodEntity>of(ProtoformPodEntity::new, MobCategory.MISC)
                            .sized(1.1F, 1.4F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .fireImmune()
                            .build("protoform_pod"));

    private ModEntities() {}
}
