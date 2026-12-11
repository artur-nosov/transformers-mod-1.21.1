package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, TransformersMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFORM_ROBOT = register("transform_robot");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFORM_VEHICLE = register("transform_vehicle");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFORM_STEALTH = register("transform_stealth");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFORM_STEALTH_IN = register("transform_stealth_in");
    public static final DeferredHolder<SoundEvent, SoundEvent> TANK_FIRE = register("tankfire");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAR_ENGINE = register("car_engine");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () ->
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, name)));
    }

    private ModSounds() {}
}
