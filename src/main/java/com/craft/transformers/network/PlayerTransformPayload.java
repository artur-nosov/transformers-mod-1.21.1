package com.craft.transformers.network;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.CloudtrapController;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.gestalt.GestaltController;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PlayerTransformPayload(int action, boolean flag) implements CustomPacketPayload {
    public static final int ACTION_TOGGLE_TRANSFORM = 0;
    public static final int ACTION_SET_JETPACK = 1;
    public static final int ACTION_SET_NITRO = 2;
    public static final int ACTION_FIRE_MISSILE = 3;
    public static final int ACTION_TOGGLE_STEALTH = 4;
    public static final int ACTION_USE_ULTIMATE = 5;
    public static final int ACTION_TOGGLE_GESTALT = 6;

    public static final Type<PlayerTransformPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "player_transform"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerTransformPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, PlayerTransformPayload::action,
                    ByteBufCodecs.BOOL, PlayerTransformPayload::flag,
                    PlayerTransformPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlayerTransformPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);

            switch (payload.action()) {
                case ACTION_TOGGLE_TRANSFORM -> {
                    if (TransformerArmorItem.getFullSetType(player) != null) {
                        CloudtrapController.setVehicleMode(player, !data.isVehicleMode());
                    }
                }
                case ACTION_SET_JETPACK -> {
                    TransformerType tfType = TransformerArmorItem.getFullSetType(player);
                    boolean active = payload.flag() && tfType != null
                            && (tfType.hasJetpack() || (tfType.hasStealthForce() && data.isStealthForce()));
                    if (data.isJetpacking() != active) {
                        data.setJetpacking(active);
                        CloudtrapController.syncIfServer(player, data);
                    }
                }
                case ACTION_SET_NITRO -> {
                    boolean active = payload.flag() && TransformerArmorItem.getFullSetType(player) != null;
                    data.setNitroBoosting(active);
                }
                case ACTION_FIRE_MISSILE -> {
                    if (!GestaltController.tryFireCoopTurret(player) && !GestaltController.tryFireGestaltBarrage(player)) {
                        CloudtrapController.tryFireJetMissile(player);
                    }
                }
                case ACTION_TOGGLE_STEALTH -> CloudtrapController.toggleStealthForce(player);
                case ACTION_USE_ULTIMATE -> CloudtrapController.tryUseUltimateAbility(player);
                case ACTION_TOGGLE_GESTALT -> GestaltController.tryToggleGestalt(player);
            }
        });
    }
}
