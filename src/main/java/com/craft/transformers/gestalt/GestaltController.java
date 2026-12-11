package com.craft.transformers.gestalt;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.CloudtrapController;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModEntities;
import com.craft.transformers.transformer.EnergonLaserEntity;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerEntity;
import com.craft.transformers.transformer.TransformerType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Handles Omega Primus Gestalt transformation (~7.5-8 blocks tall),
 * hybrid live-mob merging (Enigma of Combination) & solo Core activation,
 * NBT-safe mob restoration, scaled EmB upkeep, and Co-op Gunner seats.
 */
public final class GestaltController {
    public static final double TARGET_SCALE_BONUS = 2.8D;

    private static final ResourceLocation MOD_SCALE = id("gestalt_scale");
    private static final ResourceLocation MOD_STEP = id("gestalt_step_height");
    private static final ResourceLocation MOD_ENTITY_REACH = id("gestalt_entity_reach");
    private static final ResourceLocation MOD_BLOCK_REACH = id("gestalt_block_reach");
    private static final ResourceLocation MOD_SAFE_FALL = id("gestalt_safe_fall");
    private static final ResourceLocation MOD_KNOCKBACK_RES = id("gestalt_knockback_res");
    private static final ResourceLocation MOD_ATTACK_DAMAGE = id("gestalt_attack_damage");
    private static final ResourceLocation MOD_JUMP_STRENGTH = id("gestalt_jump_strength");

    private static final class PendingMerge {
        final UUID leaderId;
        final List<UUID> mobIds;
        int ticksRemaining = 18;
        int absorbedCount = 0;

        PendingMerge(UUID leaderId, List<UUID> mobIds) {
            this.leaderId = leaderId;
            this.mobIds = new ArrayList<>(mobIds);
        }
    }

    private static final Map<UUID, PendingMerge> PENDING_MERGES = new HashMap<>();
    private static final Map<UUID, UUID> GUNNER_TO_LEADER = new HashMap<>();
    private static final Map<UUID, Integer> GUNNER_SLOT = new HashMap<>();
    private static final Map<UUID, Integer> GUNNER_FIRE_COOLDOWN = new HashMap<>();

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, path);
    }

    public static void tryToggleGestalt(ServerPlayer player) {
        if (isCoopGunner(player)) {
            detachGunner(player, true);
            return;
        }
        if (PENDING_MERGES.containsKey(player.getUUID())) {
            return;
        }

        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (data.isGestaltMode()) {
            deactivateGestalt(player, data, "message.transformers.gestalt.separated");
            return;
        }

        if (TransformerArmorItem.getFullSetType(player) == null) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.need_suit").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        boolean hasEnigma = hasItemType(player, EnigmaOfCombinationItem.class);
        boolean hasCore = hasItemType(player, GestaltCoreItem.class);
        if (!hasEnigma && !hasCore && !player.getAbilities().instabuild) {
            ServerPlayer nearbyLeader = findNearbyGestaltLeader(player, 10.0);
            if (nearbyLeader != null) {
                tryJoinCoopGunner(player, nearbyLeader);
                return;
            }
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.need_item").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        if (!hasHeadroom(player.serverLevel(), player.blockPosition())) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.no_space").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        boolean columnPowered = data.isOvercharged() && data.getOverchargeSource() == TFPlayerData.OVERCHARGE_COLUMN;
        ServerLevel level = player.serverLevel();

        if (hasEnigma) {
            List<TransformerEntity> candidates = findMergeCandidates(level, player);
            if (!candidates.isEmpty()) {
                if (candidates.size() < 4 && !player.getAbilities().instabuild && !columnPowered
                        && getTotalCanisterEnergy(player) < 50) {
                    player.displayClientMessage(
                            Component.translatable("message.transformers.gestalt.need_energy").withStyle(ChatFormatting.RED),
                            true
                    );
                    return;
                }
                List<UUID> mobIds = new ArrayList<>();
                for (TransformerEntity tf : candidates) {
                    tf.setNoAi(true);
                    tf.setNoGravity(true);
                    tf.setInvulnerable(true);
                    tf.setVehicleMode(true);
                    mobIds.add(tf.getUUID());
                }
                PENDING_MERGES.put(player.getUUID(), new PendingMerge(player.getUUID(), mobIds));
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.1F);
                player.displayClientMessage(
                        Component.translatable("message.transformers.gestalt.merging", candidates.size()).withStyle(ChatFormatting.GOLD),
                        true
                );
                return;
            }
        }

        if (hasCore || player.getAbilities().instabuild) {
            if (!player.getAbilities().instabuild && !columnPowered && getTotalCanisterEnergy(player) < 100) {
                player.displayClientMessage(
                        Component.translatable("message.transformers.gestalt.need_energy").withStyle(ChatFormatting.RED),
                        true
                );
                return;
            }
            activateGestaltNow(player, data, TFPlayerData.GESTALT_CORE, 0);
        } else {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.need_mobs_or_core").withStyle(ChatFormatting.YELLOW),
                    true
            );
        }
    }

    private static List<TransformerEntity> findMergeCandidates(ServerLevel level, ServerPlayer player) {
        List<TransformerEntity> all = level.getEntitiesOfClass(
                TransformerEntity.class,
                player.getBoundingBox().inflate(24.0),
                tf -> tf.isAlive() && !tf.isNoAi()
        );
        all.sort(Comparator.comparingDouble(tf -> tf.distanceToSqr(player)));

        List<TransformerEntity> chosen = new ArrayList<>(4);
        Set<TransformerType> seenVariants = EnumSet.noneOf(TransformerType.class);
        for (TransformerEntity tf : all) {
            if (chosen.size() >= 4) break;
            if (seenVariants.add(tf.getVariant())) {
                chosen.add(tf);
            }
        }
        for (TransformerEntity tf : all) {
            if (chosen.size() >= 4) break;
            if (!chosen.contains(tf)) {
                chosen.add(tf);
            }
        }
        return chosen;
    }

    private static void tickPendingMerge(ServerPlayer leader, TFPlayerData data) {
        PendingMerge pending = PENDING_MERGES.get(leader.getUUID());
        if (pending == null) return;

        ServerLevel level = leader.serverLevel();
        Vec3 dest = leader.position().add(0.0, 2.2, 0.0);

        Iterator<UUID> it = pending.mobIds.iterator();
        while (it.hasNext()) {
            UUID mobId = it.next();
            Entity e = level.getEntity(mobId);
            if (!(e instanceof TransformerEntity tf) || !tf.isAlive()) {
                it.remove();
                continue;
            }

            Vec3 cur = tf.position();
            Vec3 delta = dest.subtract(cur);
            double distSq = delta.lengthSqr();
            Vec3 step = cur.add(delta.scale(0.28)).add(0.0, pending.ticksRemaining > 8 ? 0.14 : 0.0, 0.0);
            tf.setPos(step.x, step.y, step.z);

            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, step.x, step.y + 0.8, step.z, 3, 0.25, 0.25, 0.25, 0.05);
            Vec3 mid = step.lerp(dest, 0.5);
            level.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y + 0.5, mid.z, 1, 0.1, 0.1, 0.1, 0.01);

            if (distSq <= 3.2 || pending.ticksRemaining <= 1) {
                CompoundTag tag = new CompoundTag();
                tf.saveWithoutId(tag);
                tag.remove("UUID");
                tag.remove("NoAI");
                tag.remove("NoGravity");
                tag.remove("Invulnerable");
                data.addMergedMob(tag);
                pending.absorbedCount++;
                tf.discard();
                it.remove();

                level.playSound(null, dest.x, dest.y, dest.z,
                        SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.8F + pending.absorbedCount * 0.1F);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, dest.x, dest.y, dest.z, 18, 0.6, 0.6, 0.6, 0.2);
            }
        }

        pending.ticksRemaining--;
        if (pending.mobIds.isEmpty() || pending.ticksRemaining <= 0) {
            PENDING_MERGES.remove(leader.getUUID());
            int count = data.getMergedMobCount();
            int source = count > 0 ? TFPlayerData.GESTALT_MOB_MERGE : TFPlayerData.GESTALT_CORE;
            activateGestaltNow(leader, data, source, count);
        }
    }

    private static void activateGestaltNow(ServerPlayer player, TFPlayerData data, int source, int mergedCount) {
        data.setVehicleMode(false);
        data.setStealthForce(false);
        data.setJetpacking(false);
        data.setTransformTicks(0);
        data.setForwardKmph(0.0);
        data.setGestaltMode(true);
        data.setGestaltSource(source);

        if (mergedCount >= 4) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1, false, false, true));
        }

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.75F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9F, 0.55F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.1F, 0.7F);

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.5, player.getZ(), 45, 1.2, 1.8, 1.2, 0.25);
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.0, 1.0, 1.0, 0.12);

        if (mergedCount > 0) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.combined_mobs", mergedCount).withStyle(ChatFormatting.GOLD),
                    true
            );
        } else {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.combined").withStyle(ChatFormatting.GOLD),
                    true
            );
        }
        CloudtrapController.syncIfServer(player, data);
    }

    public static void deactivateGestalt(ServerPlayer player, TFPlayerData data, String messageKey) {
        data.setGestaltMode(false);
        ServerLevel level = player.serverLevel();
        cancelPendingMerge(level, player.getUUID());
        releaseMergedMobs(level, player, data);
        detachAllGunners(level.getServer(), player.getUUID());

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 0.85F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 2.0, player.getZ(), 32, 1.0, 1.8, 1.0, 0.18);
        if (messageKey != null) {
            ChatFormatting color = "message.transformers.gestalt.out_of_energy".equals(messageKey)
                    ? ChatFormatting.RED
                    : ChatFormatting.AQUA;
            player.displayClientMessage(Component.translatable(messageKey).withStyle(color), true);
        }
        CloudtrapController.syncIfServer(player, data);
    }

    private static void releaseMergedMobs(ServerLevel level, ServerPlayer player, TFPlayerData data) {
        List<CompoundTag> tags = data.drainMergedMobs();
        if (tags.isEmpty()) return;

        for (int i = 0; i < tags.size(); i++) {
            CompoundTag mobTag = tags.get(i);
            TransformerEntity tf = ModEntities.TRANSFORMER.get().create(level);
            if (tf == null) continue;

            tf.load(mobTag);
            tf.setUUID(UUID.randomUUID());
            tf.setNoAi(false);
            tf.setNoGravity(false);
            tf.setInvulnerable(false);
            tf.setVehicleMode(false);

            double angle = (2.0 * Math.PI * i) / Math.max(1, tags.size());
            double sx = player.getX() + Math.cos(angle) * 3.0;
            double sz = player.getZ() + Math.sin(angle) * 3.0;
            double sy = player.getY() + 0.25;
            BlockPos check = BlockPos.containing(sx, sy, sz);
            if (!level.isEmptyBlock(check) && level.isEmptyBlock(check.above())) {
                sy += 1.0;
            }
            tf.moveTo(sx, sy, sz, (float) Math.toDegrees(angle), 0.0F);
            tf.setDeltaMovement(Math.cos(angle) * 0.28, 0.25, Math.sin(angle) * 0.28);
            level.addFreshEntity(tf);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sx, sy + 1.0, sz, 16, 0.4, 0.6, 0.4, 0.12);
        }
    }

    private static void cancelPendingMerge(ServerLevel level, UUID leaderId) {
        PendingMerge pending = PENDING_MERGES.remove(leaderId);
        if (pending == null) return;
        for (UUID mobId : pending.mobIds) {
            Entity e = level.getEntity(mobId);
            if (e instanceof TransformerEntity tf && tf.isAlive()) {
                tf.setNoAi(false);
                tf.setNoGravity(false);
                tf.setInvulnerable(false);
                tf.setVehicleMode(false);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) return;
        TFPlayerData data = serverPlayer.getData(ModAttachments.PLAYER_DATA);

        if (PENDING_MERGES.containsKey(serverPlayer.getUUID())) {
            tickPendingMerge(serverPlayer, data);
        }

        if (isCoopGunner(serverPlayer)) {
            tickCoopGunner(serverPlayer);
        }

        if (data.isGestaltMode() && TransformerArmorItem.getFullSetType(serverPlayer) == null) {
            data.setGestaltMode(false);
            data.setGestaltTicks(0);
            data.setGestaltSource(TFPlayerData.GESTALT_NONE);
            cancelPendingMerge(serverPlayer.serverLevel(), serverPlayer.getUUID());
            releaseMergedMobs(serverPlayer.serverLevel(), serverPlayer, data);
            detachAllGunners(serverPlayer.serverLevel().getServer(), serverPlayer.getUUID());
            removeGestaltModifiers(serverPlayer);
            CloudtrapController.syncIfServer(serverPlayer, data);
            return;
        }

        int mergedCount = data.getMergedMobCount();
        float progress = data.getGestaltProgress(1.0F);
        if (progress > 0.001F) {
            applyTransient(serverPlayer, Attributes.SCALE, MOD_SCALE, progress * TARGET_SCALE_BONUS);
            if (data.getGestaltTicks() >= 6) {
                applyTransient(serverPlayer, Attributes.STEP_HEIGHT, MOD_STEP, 2.0D);
                applyTransient(serverPlayer, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH, 4.5D);
                applyTransient(serverPlayer, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH, 4.0D);
                applyTransient(serverPlayer, Attributes.SAFE_FALL_DISTANCE, MOD_SAFE_FALL, 18.0D);
                applyTransient(serverPlayer, Attributes.KNOCKBACK_RESISTANCE, MOD_KNOCKBACK_RES, 1.0D);
                applyTransient(serverPlayer, Attributes.ATTACK_DAMAGE, MOD_ATTACK_DAMAGE, 8.0D + mergedCount * 1.0D);
                applyTransient(serverPlayer, Attributes.JUMP_STRENGTH, MOD_JUMP_STRENGTH, 0.25D);
            } else {
                removeCombatModifiers(serverPlayer);
            }
        } else {
            removeGestaltModifiers(serverPlayer);
        }

        if (data.isGestaltMode() && !serverPlayer.getAbilities().instabuild && serverPlayer.tickCount % 20 == 0) {
            boolean columnPowered = data.isOvercharged() && data.getOverchargeSource() == TFPlayerData.OVERCHARGE_COLUMN;
            int upkeep = mergedCount >= 4 ? 0 : Math.max(0, 25 - mergedCount * 6);
            if (upkeep > 0 && !columnPowered && !drainEnergon(serverPlayer, upkeep)) {
                deactivateGestalt(serverPlayer, data, "message.transformers.gestalt.out_of_energy");
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer gunner
                && event.getTarget() instanceof ServerPlayer leader
                && gunner.isShiftKeyDown()) {
            if (leader.getData(ModAttachments.PLAYER_DATA).isFullyGestalt()
                    && TransformerArmorItem.getFullSetType(gunner) != null) {
                tryJoinCoopGunner(gunner, leader);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            if (isCoopGunner(sp)) {
                detachGunner(sp, false);
            }
            TFPlayerData data = sp.getData(ModAttachments.PLAYER_DATA);
            if (data.isGestaltMode() || data.getGestaltTicks() > 0 || data.getMergedMobCount() > 0
                    || PENDING_MERGES.containsKey(sp.getUUID())) {
                data.setGestaltMode(false);
                data.setGestaltTicks(0);
                data.setGestaltSource(TFPlayerData.GESTALT_NONE);
                cancelPendingMerge(sp.serverLevel(), sp.getUUID());
                releaseMergedMobs(sp.serverLevel(), sp, data);
                detachAllGunners(sp.serverLevel().getServer(), sp.getUUID());
                removeGestaltModifiers(sp);
                CloudtrapController.syncIfServer(sp, data);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            if (isCoopGunner(sp)) {
                detachGunner(sp, false);
            }
            TFPlayerData data = sp.getData(ModAttachments.PLAYER_DATA);
            if (data.isGestaltMode() || data.getGestaltTicks() > 0 || data.getMergedMobCount() > 0
                    || PENDING_MERGES.containsKey(sp.getUUID())) {
                data.setGestaltMode(false);
                data.setGestaltTicks(0);
                data.setGestaltSource(TFPlayerData.GESTALT_NONE);
                cancelPendingMerge(sp.serverLevel(), sp.getUUID());
                releaseMergedMobs(sp.serverLevel(), sp, data);
                detachAllGunners(sp.serverLevel().getServer(), sp.getUUID());
                removeGestaltModifiers(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (ServerLevel level : server.getAllLevels()) {
            for (UUID leaderId : new ArrayList<>(PENDING_MERGES.keySet())) {
                cancelPendingMerge(level, leaderId);
            }
        }
        for (UUID gunnerId : new ArrayList<>(GUNNER_TO_LEADER.keySet())) {
            ServerPlayer gunner = server.getPlayerList().getPlayer(gunnerId);
            if (gunner != null) {
                detachGunner(gunner, false);
            } else {
                GUNNER_TO_LEADER.remove(gunnerId);
                GUNNER_SLOT.remove(gunnerId);
                GUNNER_FIRE_COOLDOWN.remove(gunnerId);
            }
        }
    }

    // ===== Co-op Gunner System (up to 4 players per Omega Primus) =====

    public static boolean isCoopGunner(ServerPlayer player) {
        return GUNNER_TO_LEADER.containsKey(player.getUUID());
    }

    private static ServerPlayer findNearbyGestaltLeader(ServerPlayer player, double maxDist) {
        double bestSq = maxDist * maxDist;
        ServerPlayer best = null;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player) continue;
            if (!other.getData(ModAttachments.PLAYER_DATA).isFullyGestalt()) continue;
            double dSq = other.distanceToSqr(player);
            if (dSq <= bestSq) {
                bestSq = dSq;
                best = other;
            }
        }
        return best;
    }

    private static void tryJoinCoopGunner(ServerPlayer gunner, ServerPlayer leader) {
        if (gunner == leader || isCoopGunner(gunner)) return;
        boolean[] used = new boolean[4];
        int count = 0;
        for (Map.Entry<UUID, UUID> e : GUNNER_TO_LEADER.entrySet()) {
            if (leader.getUUID().equals(e.getValue())) {
                count++;
                int s = GUNNER_SLOT.getOrDefault(e.getKey(), -1);
                if (s >= 0 && s < 4) used[s] = true;
            }
        }
        if (count >= 4) {
            gunner.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.coop_full").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }
        int freeSlot = 0;
        while (freeSlot < 4 && used[freeSlot]) freeSlot++;

        GUNNER_TO_LEADER.put(gunner.getUUID(), leader.getUUID());
        GUNNER_SLOT.put(gunner.getUUID(), freeSlot);
        GUNNER_FIRE_COOLDOWN.put(gunner.getUUID(), 0);

        leader.serverLevel().playSound(null, leader.getX(), leader.getY() + 4.0, leader.getZ(),
                SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.0F, 1.2F);
        gunner.displayClientMessage(
                Component.translatable("message.transformers.gestalt.coop_joined").withStyle(ChatFormatting.AQUA),
                true
        );
        leader.displayClientMessage(
                Component.translatable("message.transformers.gestalt.coop_joined").withStyle(ChatFormatting.AQUA),
                true
        );
    }

    private static void tickCoopGunner(ServerPlayer gunner) {
        int cd = GUNNER_FIRE_COOLDOWN.getOrDefault(gunner.getUUID(), 0);
        if (cd > 0) GUNNER_FIRE_COOLDOWN.put(gunner.getUUID(), cd - 1);

        if (gunner.isShiftKeyDown()) {
            detachGunner(gunner, true);
            return;
        }

        UUID leaderId = GUNNER_TO_LEADER.get(gunner.getUUID());
        MinecraftServer server = gunner.serverLevel().getServer();
        ServerPlayer leader = leaderId != null ? server.getPlayerList().getPlayer(leaderId) : null;
        if (leader == null || !leader.isAlive() || !leader.getData(ModAttachments.PLAYER_DATA).isGestaltMode()) {
            detachGunner(gunner, false);
            return;
        }

        int slot = GUNNER_SLOT.getOrDefault(gunner.getUUID(), 0);
        float yawRad = (float) Math.toRadians(leader.yBodyRot);
        double side = (slot % 2 == 0) ? -2.2 : 2.2;
        double fwd = (slot < 2) ? 0.4 : -1.6;
        double dx = -Math.sin(yawRad) * fwd + Math.cos(yawRad) * side;
        double dz = Math.cos(yawRad) * fwd + Math.sin(yawRad) * side;
        double px = leader.getX() + dx;
        double py = leader.getY() + 5.6;
        double pz = leader.getZ() + dz;

        gunner.teleportTo(leader.serverLevel(), px, py, pz, gunner.getYRot(), gunner.getXRot());
        gunner.setDeltaMovement(Vec3.ZERO);
        gunner.resetFallDistance();
        gunner.connection.aboveGroundTickCount = 0;
        gunner.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 15, 0, false, false, false));
        gunner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, 3, false, false, false));
    }

    public static boolean tryFireCoopTurret(ServerPlayer gunner) {
        if (!isCoopGunner(gunner)) return false;
        int cd = GUNNER_FIRE_COOLDOWN.getOrDefault(gunner.getUUID(), 0);
        if (cd > 0) return true;

        Vec3 look = gunner.getLookAngle().normalize();
        EnergonLaserEntity bolt = new EnergonLaserEntity(gunner.level(), gunner, 9.0F, 0x00E5FF, true);
        bolt.setPos(gunner.getX() + look.x * 1.4, gunner.getEyeY() - 0.1 + look.y * 1.4, gunner.getZ() + look.z * 1.4);
        bolt.shootFromRotation(gunner, gunner.getXRot(), gunner.getYRot(), 0.0F, 3.8F, 0.25F);
        gunner.level().addFreshEntity(bolt);
        gunner.level().playSound(null, gunner.getX(), gunner.getY(), gunner.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.85F, 1.5F);
        GUNNER_FIRE_COOLDOWN.put(gunner.getUUID(), 6);
        return true;
    }

    private static void detachGunner(ServerPlayer gunner, boolean notify) {
        UUID id = gunner.getUUID();
        if (!GUNNER_TO_LEADER.containsKey(id)) return;
        GUNNER_TO_LEADER.remove(id);
        GUNNER_SLOT.remove(id);
        GUNNER_FIRE_COOLDOWN.remove(id);
        gunner.removeEffect(MobEffects.INVISIBILITY);
        gunner.serverLevel().playSound(null, gunner.getX(), gunner.getY(), gunner.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6F, 1.3F);
        if (notify) {
            gunner.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.coop_left").withStyle(ChatFormatting.GRAY),
                    true
            );
        }
    }

    private static void detachAllGunners(MinecraftServer server, UUID leaderId) {
        for (Map.Entry<UUID, UUID> e : new ArrayList<>(GUNNER_TO_LEADER.entrySet())) {
            if (leaderId.equals(e.getValue())) {
                ServerPlayer gunner = server.getPlayerList().getPlayer(e.getKey());
                if (gunner != null) {
                    detachGunner(gunner, true);
                } else {
                    GUNNER_TO_LEADER.remove(e.getKey());
                    GUNNER_SLOT.remove(e.getKey());
                    GUNNER_FIRE_COOLDOWN.remove(e.getKey());
                }
            }
        }
    }

    // ===== Utilities & Attribute Modifiers =====

    private static boolean hasHeadroom(ServerLevel level, BlockPos base) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 2; dy <= 7; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean hasItemType(ServerPlayer player, Class<?> itemClass) {
        for (ItemStack s : player.getInventory().items) {
            if (itemClass.isInstance(s.getItem())) return true;
        }
        return itemClass.isInstance(player.getOffhandItem().getItem());
    }

    private static int getTotalCanisterEnergy(ServerPlayer player) {
        int total = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof PowerCanisterItem) {
                total += PowerCanisterItem.getStored(s);
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof PowerCanisterItem) {
            total += PowerCanisterItem.getStored(offhand);
        }
        return total;
    }

    private static boolean drainEnergon(ServerPlayer player, int amount) {
        if (getTotalCanisterEnergy(player) <= 0) return false;
        int remaining = amount;
        for (ItemStack s : player.getInventory().items) {
            if (remaining <= 0) break;
            if (s.getItem() instanceof PowerCanisterItem) {
                int stored = PowerCanisterItem.getStored(s);
                if (stored > 0) {
                    int take = Math.min(remaining, stored);
                    PowerCanisterItem.setStored(s, stored - take);
                    remaining -= take;
                }
            }
        }
        if (remaining > 0) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof PowerCanisterItem) {
                int stored = PowerCanisterItem.getStored(offhand);
                if (stored > 0) {
                    int take = Math.min(remaining, stored);
                    PowerCanisterItem.setStored(offhand, stored - take);
                    remaining -= take;
                }
            }
        }
        return remaining < amount;
    }

    private static void applyTransient(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id, double amount) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null) {
            inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeModifier(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null && inst.hasModifier(id)) {
            inst.removeModifier(id);
        }
    }

    private static void removeCombatModifiers(ServerPlayer player) {
        removeModifier(player, Attributes.STEP_HEIGHT, MOD_STEP);
        removeModifier(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH);
        removeModifier(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH);
        removeModifier(player, Attributes.SAFE_FALL_DISTANCE, MOD_SAFE_FALL);
        removeModifier(player, Attributes.KNOCKBACK_RESISTANCE, MOD_KNOCKBACK_RES);
        removeModifier(player, Attributes.ATTACK_DAMAGE, MOD_ATTACK_DAMAGE);
        removeModifier(player, Attributes.JUMP_STRENGTH, MOD_JUMP_STRENGTH);
    }

    public static void removeGestaltModifiers(ServerPlayer player) {
        removeModifier(player, Attributes.SCALE, MOD_SCALE);
        removeCombatModifiers(player);
    }

    private GestaltController() {}
}
