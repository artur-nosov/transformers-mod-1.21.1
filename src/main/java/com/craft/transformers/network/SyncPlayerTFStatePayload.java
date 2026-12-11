package com.craft.transformers.network;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.registry.ModAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncPlayerTFStatePayload(
        int entityId,
        boolean vehicleMode,
        int transformTicks,
        boolean jetpacking,
        boolean stealthForce,
        float nitro,
        int shotsLeft,
        int shootCooldown,
        int abilityCooldown,
        int abilityMaxCooldown,
        int overchargeTicks,
        int overchargeSource,
        boolean gestaltMode,
        int gestaltTicks,
        int gestaltSource,
        int mergedMobCount
) implements CustomPacketPayload {

    public static final Type<SyncPlayerTFStatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "sync_player_tf_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPlayerTFStatePayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public SyncPlayerTFStatePayload decode(RegistryFriendlyByteBuf buf) {
                    return new SyncPlayerTFStatePayload(
                            ByteBufCodecs.VAR_INT.decode(buf),
                            buf.readBoolean(),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            buf.readBoolean(),
                            buf.readBoolean(),
                            buf.readFloat(),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            buf.readBoolean(),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf)
                    );
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, SyncPlayerTFStatePayload val) {
                    ByteBufCodecs.VAR_INT.encode(buf, val.entityId());
                    buf.writeBoolean(val.vehicleMode());
                    ByteBufCodecs.VAR_INT.encode(buf, val.transformTicks());
                    buf.writeBoolean(val.jetpacking());
                    buf.writeBoolean(val.stealthForce());
                    buf.writeFloat(val.nitro());
                    ByteBufCodecs.VAR_INT.encode(buf, val.shotsLeft());
                    ByteBufCodecs.VAR_INT.encode(buf, val.shootCooldown());
                    ByteBufCodecs.VAR_INT.encode(buf, val.abilityCooldown());
                    ByteBufCodecs.VAR_INT.encode(buf, val.abilityMaxCooldown());
                    ByteBufCodecs.VAR_INT.encode(buf, val.overchargeTicks());
                    ByteBufCodecs.VAR_INT.encode(buf, val.overchargeSource());
                    buf.writeBoolean(val.gestaltMode());
                    ByteBufCodecs.VAR_INT.encode(buf, val.gestaltTicks());
                    ByteBufCodecs.VAR_INT.encode(buf, val.gestaltSource());
                    ByteBufCodecs.VAR_INT.encode(buf, val.mergedMobCount());
                }
            };

    public static SyncPlayerTFStatePayload from(int entityId, TFPlayerData data) {
        return new SyncPlayerTFStatePayload(
                entityId,
                data.isVehicleMode(),
                data.getTransformTicks(),
                data.isJetpacking(),
                data.isStealthForce(),
                data.getNitro(),
                data.getShotsLeft(),
                data.getShootCooldown(),
                data.getAbilityCooldown(),
                data.getAbilityMaxCooldown(),
                data.getOverchargeTicks(),
                data.getOverchargeSource(),
                data.isGestaltMode(),
                data.getGestaltTicks(),
                data.getGestaltSource(),
                data.getMergedMobCount()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncPlayerTFStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player localPlayer = context.player();
            if (localPlayer == null) return;
            Level level = localPlayer.level();
            Entity entity = level.getEntity(payload.entityId());
            if (entity instanceof Player target) {
                TFPlayerData data = target.getData(ModAttachments.PLAYER_DATA);
                boolean modeChanged = data.isVehicleMode() != payload.vehicleMode();
                data.setVehicleMode(payload.vehicleMode());
                data.setStealthForce(payload.stealthForce());
                if (target != localPlayer) {
                    data.setTransformTicks(payload.transformTicks());
                    data.setJetpacking(payload.jetpacking());
                }
                data.setNitro(payload.nitro());
                data.setShotsLeft(payload.shotsLeft());
                data.setShootCooldown(payload.shootCooldown());
                data.setAbilityCooldown(payload.abilityCooldown());
                data.setAbilityMaxCooldown(payload.abilityMaxCooldown());
                data.setOvercharge(payload.overchargeTicks(), payload.overchargeSource());
                data.setGestaltMode(payload.gestaltMode());
                data.setGestaltSource(payload.gestaltSource());
                data.setClientMergedMobCount(payload.mergedMobCount());
                if (target != localPlayer || Math.abs(data.getGestaltTicks() - payload.gestaltTicks()) > 6) {
                    data.setGestaltTicks(payload.gestaltTicks());
                }
                if (modeChanged) {
                    target.refreshDimensions();
                }
            }
        });
    }
}
