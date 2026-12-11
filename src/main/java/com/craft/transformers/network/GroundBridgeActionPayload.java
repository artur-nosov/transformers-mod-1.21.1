package com.craft.transformers.network;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GroundBridgeActionPayload(
        GlobalPos panelPos,
        int actionId,
        int x,
        int y,
        int z
) implements CustomPacketPayload {

    public static final int ACTION_TOGGLE_LEVER = 0;
    public static final int ACTION_CYCLE_DIR = 1;
    public static final int ACTION_CYCLE_DIM = 2;
    public static final int ACTION_SET_COORDS = 3;
    public static final int ACTION_SAVE_BOOKMARK = 4;
    public static final int ACTION_LOAD_BOOKMARK = 5;
    public static final int ACTION_CLEAR_BOOKMARK = 6;

    public static final Type<GroundBridgeActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "ground_bridge_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GroundBridgeActionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    GlobalPos.STREAM_CODEC, GroundBridgeActionPayload::panelPos,
                    ByteBufCodecs.VAR_INT, GroundBridgeActionPayload::actionId,
                    ByteBufCodecs.VAR_INT, GroundBridgeActionPayload::x,
                    ByteBufCodecs.VAR_INT, GroundBridgeActionPayload::y,
                    ByteBufCodecs.VAR_INT, GroundBridgeActionPayload::z,
                    GroundBridgeActionPayload::new
            );

    public static GroundBridgeActionPayload toggleLever(GlobalPos pos) {
        return new GroundBridgeActionPayload(pos, ACTION_TOGGLE_LEVER, 0, 0, 0);
    }

    public static GroundBridgeActionPayload cycleDir(GlobalPos pos) {
        return new GroundBridgeActionPayload(pos, ACTION_CYCLE_DIR, 0, 0, 0);
    }

    public static GroundBridgeActionPayload cycleDim(GlobalPos pos, int delta) {
        return new GroundBridgeActionPayload(pos, ACTION_CYCLE_DIM, delta, 0, 0);
    }

    public static GroundBridgeActionPayload setCoords(GlobalPos pos, int x, int y, int z) {
        return new GroundBridgeActionPayload(pos, ACTION_SET_COORDS, x, y, z);
    }

    public static GroundBridgeActionPayload saveBookmark(GlobalPos pos, int slot) {
        return new GroundBridgeActionPayload(pos, ACTION_SAVE_BOOKMARK, slot, 0, 0);
    }

    public static GroundBridgeActionPayload loadBookmark(GlobalPos pos, int slot) {
        return new GroundBridgeActionPayload(pos, ACTION_LOAD_BOOKMARK, slot, 0, 0);
    }

    public static GroundBridgeActionPayload clearBookmark(GlobalPos pos, int slot) {
        return new GroundBridgeActionPayload(pos, ACTION_CLEAR_BOOKMARK, slot, 0, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GroundBridgeActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel targetLevel = player.server.getLevel(payload.panelPos().dimension());
            if (targetLevel == null) return;
            if (!targetLevel.isLoaded(payload.panelPos().pos())) return;

            BlockEntity be = targetLevel.getBlockEntity(payload.panelPos().pos());
            if (!(be instanceof GroundBridgeControlPanelBlockEntity panel)) return;

            switch (payload.actionId()) {
                case ACTION_TOGGLE_LEVER -> panel.toggleLever();
                case ACTION_CYCLE_DIR -> panel.cycleExitDirection();
                case ACTION_CYCLE_DIM -> panel.cycleDimension(payload.x());
                case ACTION_SET_COORDS -> panel.setTargetCoordinates(payload.x(), payload.y(), payload.z());
                case ACTION_SAVE_BOOKMARK -> panel.saveBookmark(payload.x());
                case ACTION_LOAD_BOOKMARK -> panel.loadBookmark(payload.x());
                case ACTION_CLEAR_BOOKMARK -> panel.clearBookmark(payload.x());
            }
        });
    }
}
