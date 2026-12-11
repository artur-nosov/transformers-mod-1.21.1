package com.craft.transformers.registry;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.TFPlayerData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TransformersMod.MOD_ID);

    public static final Supplier<AttachmentType<TFPlayerData>> PLAYER_DATA =
            ATTACHMENT_TYPES.register("player_data", () ->
                    AttachmentType.serializable(TFPlayerData::new).copyOnDeath().build());

    private ModAttachments() {}
}
