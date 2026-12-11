package com.craft.transformers.meteor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Schedules occasional nighttime Cybertronian Protoform Pod meteor falls in the Overworld.
 */
public final class ProtoformMeteorManager {
    private static int nextMeteorCooldown = 4800;

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        nextMeteorCooldown = 3600 + event.getServer().overworld().random.nextInt(2400);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;
        if (level.players().isEmpty() || !level.isNight()) return;

        if (--nextMeteorCooldown > 0) return;
        nextMeteorCooldown = 9600 + level.random.nextInt(7200);

        ServerPlayer target = level.players().get(level.random.nextInt(level.players().size()));
        for (int attempt = 0; attempt < 6; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double dist = 48.0 + level.random.nextDouble() * 62.0;
            int x = (int) Math.round(target.getX() + Math.cos(angle) * dist);
            int z = (int) Math.round(target.getZ() + Math.sin(angle) * dist);
            BlockPos columnCheck = new BlockPos(x, target.getBlockY(), z);
            if (!level.isLoaded(columnCheck)) continue;

            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 5) continue;

            BlockPos groundPos = new BlockPos(x, y - 1, z);
            if (level.getBlockEntity(groundPos) != null) continue;
            if (!level.getFluidState(groundPos).isEmpty()) continue;

            ProtoformPodEntity.spawnPodToward(level, new BlockPos(x, y, z), false);
            break;
        }
    }

    private ProtoformMeteorManager() {}
}
