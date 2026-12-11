package com.craft.transformers.network;

import com.craft.transformers.TransformersMod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(TransformersMod.MOD_ID).versioned("1");

        registrar.playToServer(
                GroundBridgeActionPayload.TYPE,
                GroundBridgeActionPayload.STREAM_CODEC,
                GroundBridgeActionPayload::handle
        );
        registrar.playToServer(
                PlayerTransformPayload.TYPE,
                PlayerTransformPayload.STREAM_CODEC,
                PlayerTransformPayload::handle
        );
        registrar.playToServer(
                MachineActionPayload.TYPE,
                MachineActionPayload.STREAM_CODEC,
                MachineActionPayload::handle
        );
        registrar.playToClient(
                SyncPlayerTFStatePayload.TYPE,
                SyncPlayerTFStatePayload.STREAM_CODEC,
                SyncPlayerTFStatePayload::handle
        );
    }

    private ModNetwork() {}
}
