package com.craft.transformers.cloudtrap;

import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.gestalt.GestaltController;
import com.craft.transformers.network.SyncPlayerTFStatePayload;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModSounds;
import com.craft.transformers.transformer.BassChargeEntity;
import com.craft.transformers.transformer.EnergonLaserEntity;
import com.craft.transformers.transformer.TankShellEntity;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CloudtrapController {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        Level level = player.level();
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);

        TransformerType type = TransformerArmorItem.getFullSetType(player);
        boolean fullSet = type != null;
        int prevTicks = data.getTransformTicks();
        boolean wasOvercharged = data.isOvercharged();

        if (!fullSet && (data.isVehicleMode() || data.getTransformTicks() > 0 || data.isJetpacking() || data.isStealthForce() || data.isOvercharged())) {
            data.setVehicleMode(false);
            data.setStealthForce(false);
            data.setTransformTicks(0);
            data.setJetpacking(false);
            data.setForwardKmph(0.0);
            data.setOvercharge(0, TFPlayerData.OVERCHARGE_NONE);
            player.refreshDimensions();
            syncIfServer(player, data);
        }

        int maxSalvo = fullSet ? type.getMaxSalvo() : 4;
        data.stepTimers(maxSalvo);

        // Refresh hitbox size when crossing midpoint of transformation
        if ((prevTicks < 10 && data.getTransformTicks() >= 10) || (prevTicks >= 10 && data.getTransformTicks() < 10)) {
            player.refreshDimensions();
        }

        if (!fullSet) {
            return;
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (player.tickCount % 10 == 0
                    && (data.getOverchargeSource() != TFPlayerData.OVERCHARGE_COLUMN || data.getOverchargeTicks() <= 10)) {
                tickCanisterOvercharge(serverPlayer, data);
            }
            if (wasOvercharged && !data.isOvercharged()) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.25F, 1.2F);
                serverPlayer.displayClientMessage(
                        Component.translatable("message.transformers.overcharge.off").withStyle(ChatFormatting.GRAY),
                        true
                );
                syncIfServer(player, data);
            }
        }

        if (type.getFallDamageMultiplier() <= 0.0F) {
            player.resetFallDistance();
        }
        if (player instanceof ServerPlayer serverPlayer && (data.isVehicleMode() || data.isJetpacking())) {
            serverPlayer.connection.aboveGroundTickCount = 0;
        }

        float progress = data.getTransformProgress(1.0F);

        if (progress >= 0.95F && data.isVehicleMode()) {
            if (type.isJet()) {
                tickJetVehicle(player, level, data, type);
            } else {
                tickGroundVehicle(player, level, data, type);
            }
        } else {
            // Robot / Mid-Transform Mode: Jetpack, High Jump & Cushion Thrusters
            data.setNitro(data.getNitro() + (data.isOvercharged() ? 0.008F : 0.004F));
            data.setForwardKmph(0.0);

            if (!level.isClientSide && type.hasHighJump() && progress < 0.5F) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 12, 2, true, false, false));
            }

            if (type.hasJetpack() && progress < 0.5F && data.isJetpacking() && !player.getAbilities().flying) {
                Vec3 vel = player.getDeltaMovement();
                double newY = Math.min(0.60, vel.y + 0.10);
                Vec3 lookHoriz = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
                if (lookHoriz.lengthSqr() > 1.0E-4 && player.zza > 0) {
                    lookHoriz = lookHoriz.normalize().scale(0.035);
                } else {
                    lookHoriz = Vec3.ZERO;
                }
                player.setDeltaMovement(vel.x + lookHoriz.x, newY, vel.z + lookHoriz.z);

                if (level.isClientSide) {
                    spawnJetpackParticles(player);
                }
            } else if (type.hasJetpack() && progress == 0.0F && !player.getAbilities().flying && player.getDeltaMovement().y < 0.0) {
                Vec3 vel = player.getDeltaMovement();
                player.setDeltaMovement(vel.x, vel.y * 0.965, vel.z);
            }
        }
    }

    private static void tickJetVehicle(Player player, Level level, TFPlayerData data, TransformerType type) {
        boolean boosting = data.isNitroBoosting() && (data.getNitro() > 0.01F || player.getAbilities().instabuild);
        double speedLimit = boosting ? type.getNitroKmph() : type.getCruiseKmph();
        double idle = type.getIdleKmph();
        double kmph = data.getForwardKmph();

        if (kmph < speedLimit) {
            kmph += (speedLimit - kmph) * 0.10;
        } else if (kmph > speedLimit) {
            kmph = Math.max(speedLimit, kmph - 1.5);
        }
        if (kmph < idle) {
            kmph = idle;
        }
        data.setForwardKmph(kmph);

        if (boosting) {
            if (!player.getAbilities().instabuild) {
                data.setNitro(data.getNitro() - (data.isOvercharged() ? 0.0035F : 0.005F));
            }
        } else {
            data.setNitro(data.getNitro() + (data.isOvercharged() ? 0.007F : 0.0035F));
        }

        double blocksPerTick = kmph / 72.0; // exact 1000 / 3600 / 20
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.scale(blocksPerTick));

        if (player.horizontalCollision && kmph > 75.0) {
            setVehicleMode(player, false);
            data.setForwardKmph(0.0);
        }

        if (level.isClientSide) {
            spawnJetAfterburnerParticles(player, boosting);
        }
    }

    private static void tickGroundVehicle(Player player, Level level, TFPlayerData data, TransformerType type) {
        boolean boosting = data.isNitroBoosting() && (data.getNitro() > 0.01F || player.getAbilities().instabuild);
        double kmph = data.getForwardKmph();
        float inputForward = player.zza;

        if (Math.abs(inputForward) > 0.05F) {
            double top = boosting ? type.getNitroKmph() : type.getCruiseKmph();
            if (inputForward < 0) top *= 0.45;
            if (kmph < top) {
                kmph += (top - kmph) * 0.14;
            } else {
                kmph = Math.max(top, kmph - 1.8);
            }
        } else {
            kmph *= 0.84;
            if (kmph < 0.3) kmph = 0.0;
        }
        data.setForwardKmph(kmph);

        if (boosting && Math.abs(inputForward) > 0.05F) {
            if (!player.getAbilities().instabuild) {
                data.setNitro(data.getNitro() - (data.isOvercharged() ? 0.0028F : 0.004F));
            }
        } else {
            data.setNitro(data.getNitro() + (data.isOvercharged() ? 0.007F : 0.0035F));
        }

        if (Math.abs(inputForward) > 0.05F || kmph > 0.5) {
            Vec3 lookHoriz = new Vec3(player.getLookAngle().x, 0.0, player.getLookAngle().z);
            if (lookHoriz.lengthSqr() > 1.0E-4) {
                lookHoriz = lookHoriz.normalize();
                double dir = inputForward < -0.05F ? -1.0 : 1.0;
                double blocksPerTick = (kmph / 72.0) * dir;
                Vec3 vel = player.getDeltaMovement();
                double stepY = vel.y;
                if (player.horizontalCollision && player.onGround() && kmph > 4.0) {
                    Vec3 ahead = lookHoriz.scale(0.65 * dir);
                    if (level.noCollision(player, player.getBoundingBox().move(ahead.x, 1.05, ahead.z))) {
                        stepY = 0.42;
                    }
                }
                player.setDeltaMovement(lookHoriz.x * blocksPerTick, stepY, lookHoriz.z * blocksPerTick);
            }
        }

        if (!level.isClientSide && kmph > 8.0 && player.tickCount % 18 == 0) {
            float pitch = Math.min(1.45F, 0.85F + (float) (kmph / 120.0));
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.CAR_ENGINE.get(), SoundSource.PLAYERS, 0.35F, pitch);
        }

        if (level.isClientSide && kmph > 12.0) {
            spawnGroundExhaustParticles(player, boosting);
        }

        if (type.hasStealthForce() && data.isStealthForce() && data.isJetpacking() && player.onGround()) {
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(vel.x, 0.48, vel.z);
        }
    }

    private static void spawnGroundExhaustParticles(Player player, boolean boosting) {
        Level level = player.level();
        Vec3 look = new Vec3(player.getLookAngle().x, 0.0, player.getLookAngle().z);
        if (look.lengthSqr() < 1.0E-4) return;
        look = look.normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 tail = player.position().add(0, 0.25, 0).subtract(look.scale(0.85));

        int count = boosting ? 3 : 1;
        for (int i = 0; i < count; i++) {
            double sideSign = (i % 2 == 0) ? -0.22 : 0.22;
            Vec3 p = tail.add(right.scale(sideSign));
            level.addParticle(
                    boosting ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                    p.x, p.y, p.z,
                    -look.x * 0.08 + (level.random.nextDouble() - 0.5) * 0.04,
                    0.04,
                    -look.z * 0.08 + (level.random.nextDouble() - 0.5) * 0.04
            );
        }
    }

    private static void spawnJetAfterburnerParticles(Player player, boolean boosting) {
        Level level = player.level();
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() > 1.0E-4) right = right.normalize();
        Vec3 tailCenter = player.position().add(0, 0.45, 0).subtract(look.scale(1.35));

        int count = boosting ? 4 : 2;
        for (int i = 0; i < count; i++) {
            double sideSign = (i % 2 == 0) ? -0.24 : 0.24;
            Vec3 nozzle = tailCenter.add(right.scale(sideSign));
            level.addParticle(
                    boosting ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                    nozzle.x, nozzle.y, nozzle.z,
                    -look.x * 0.15 + (level.random.nextDouble() - 0.5) * 0.04,
                    -look.y * 0.15 + (level.random.nextDouble() - 0.5) * 0.04,
                    -look.z * 0.15 + (level.random.nextDouble() - 0.5) * 0.04
            );
        }
    }

    private static void spawnJetpackParticles(Player player) {
        Level level = player.level();
        float yawRad = (float) Math.toRadians(player.yBodyRot);
        double rx = Math.cos(yawRad) * 0.24;
        double rz = Math.sin(yawRad) * 0.24;
        double backX = Math.sin(yawRad) * 0.20;
        double backZ = -Math.cos(yawRad) * 0.20;

        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                double px = player.getX() + rx * side + backX + (level.random.nextDouble() - 0.5) * 0.08;
                double py = player.getY() + 0.75 + (level.random.nextDouble() - 0.5) * 0.08;
                double pz = player.getZ() + rz * side + backZ + (level.random.nextDouble() - 0.5) * 0.08;
                level.addParticle(ParticleTypes.FLAME, px, py, pz,
                        (level.random.nextDouble() - 0.5) * 0.06, -0.35, (level.random.nextDouble() - 0.5) * 0.06);
            }
        }
    }

    public static void setVehicleMode(Player player, boolean toVehicle) {
        TransformerType type = TransformerArmorItem.getFullSetType(player);
        if (toVehicle && type == null) {
            return;
        }
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (toVehicle && data.isGestaltMode()) {
            return;
        }
        if (data.isVehicleMode() == toVehicle) {
            return;
        }
        data.setVehicleMode(toVehicle);
        if (toVehicle) {
            data.setJetpacking(false);
            data.setStealthForce(false);
            data.setShotsLeft(type.getMaxSalvo());
            data.setShootCooldown(0);
            data.setForwardKmph(Math.max(type.getIdleKmph(), player.getDeltaMovement().length() * 72.0));
        } else {
            data.setStealthForce(false);
            data.setForwardKmph(0.0);
        }

        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                toVehicle ? ModSounds.TRANSFORM_VEHICLE.get() : ModSounds.TRANSFORM_ROBOT.get(),
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );
        player.refreshDimensions();
        syncIfServer(player, data);
    }

    public static void toggleStealthForce(ServerPlayer player) {
        TransformerType type = TransformerArmorItem.getFullSetType(player);
        if (type == null || !type.hasStealthForce()) {
            return;
        }
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (!data.isFullyVehicle()) {
            return;
        }

        boolean next = !data.isStealthForce();
        data.setStealthForce(next);
        player.level().playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                next ? ModSounds.TRANSFORM_STEALTH_IN.get() : ModSounds.TRANSFORM_STEALTH.get(),
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );
        syncIfServer(player, data);
    }

    public static void tryUseUltimateAbility(ServerPlayer player) {
        TransformerType type = TransformerArmorItem.getFullSetType(player);
        if (type == null || !(player.level() instanceof ServerLevel level)) return;
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (data.getAbilityCooldown() > 0) return;

        if (data.isFullyGestalt()) {
            GestaltController.tryUseOmegaAnnihilation(player, data);
            return;
        }

        int cooldown = player.getAbilities().instabuild ? 40 : switch (type) {
            case SKYSTRIKE -> 200;
            case CLOUDTRAP, SUBWOOFER -> 240;
            case PURGE, VURP -> 280;
            case WARDEN -> 360;
        };
        if (data.isOvercharged() && !player.getAbilities().instabuild) {
            cooldown = Math.max(40, Math.round(cooldown * 0.75F));
        }

        Vec3 look = player.getLookAngle().normalize();
        switch (type) {
            case CLOUDTRAP -> {
                data.setNitro(1.0F);
                player.setDeltaMovement(look.scale(1.85).add(0.0, 0.35, 0.0));
                player.hurtMarked = true;
                for (float yawOff : new float[]{-12.0F, 0.0F, 12.0F}) {
                    MissileEntity missile = new MissileEntity(level, player);
                    missile.setPos(player.getX() + look.x * 1.4, player.getEyeY() - 0.1 + look.y * 1.4, player.getZ() + look.z * 1.4);
                    missile.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOff, 0.0F, 3.6F, 0.4F);
                    level.addFreshEntity(missile);
                }
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.8, player.getZ(), 28, 0.6, 0.5, 0.6, 0.12);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.TANK_FIRE.get(), SoundSource.PLAYERS, 1.15F, 1.15F);
            }
            case SKYSTRIKE -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 2, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 140, 2, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0, false, false, true));
                player.setDeltaMovement(look.scale(1.25).add(0.0, 0.85, 0.0));
                player.hurtMarked = true;
                for (float yawOff : new float[]{-10.0F, -5.0F, 0.0F, 5.0F, 10.0F}) {
                    EnergonLaserEntity bolt = new EnergonLaserEntity(level, player, 10.0F, 0x00C8FF, true);
                    bolt.setPos(player.getX() + look.x * 1.1, player.getEyeY() - 0.1 + look.y * 1.1, player.getZ() + look.z * 1.1);
                    bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOff, 0.0F, 3.8F, 0.2F);
                    level.addFreshEntity(bolt);
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.7, 0.7, 0.7, 0.18);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.1F, 1.35F);
            }
            case PURGE -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 1, false, false, true));
                AABB aoe = player.getBoundingBox().inflate(7.0, 3.5, 7.0);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, aoe)) {
                    if (target == player) continue;
                    target.hurt(player.damageSources().playerAttack(player), 12.0F);
                    Vec3 away = target.position().subtract(player.position());
                    Vec3 kb = away.lengthSqr() > 0.01 ? away.normalize().scale(1.5).add(0.0, 0.6, 0.0) : new Vec3(0, 0.7, 0);
                    target.push(kb.x, kb.y, kb.z);
                    target.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.5, player.getZ(), 8, 2.2, 0.5, 2.2, 0.05);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.3, player.getZ(), 28, 2.8, 0.3, 2.8, 0.05);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.85F);
            }
            case SUBWOOFER -> {
                for (int i = 0; i < 8; i++) {
                    float yaw = i * 45.0F;
                    BassChargeEntity wave = new BassChargeEntity(level, player);
                    wave.setPos(player.getX(), player.getEyeY() - 0.25, player.getZ());
                    wave.shootFromRotation(player, 0.0F, yaw, 0.0F, 1.8F, 0.0F);
                    level.addFreshEntity(wave);
                }
                AABB aoe = player.getBoundingBox().inflate(8.5, 4.0, 8.5);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, aoe)) {
                    if (target == player) continue;
                    target.hurt(player.damageSources().sonicBoom(player), 9.0F);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                    Vec3 away = target.position().subtract(player.position());
                    Vec3 kb = away.lengthSqr() > 0.01 ? away.normalize().scale(1.8).add(0.0, 0.5, 0.0) : new Vec3(0, 0.6, 0);
                    target.push(kb.x, kb.y, kb.z);
                    target.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.0, player.getZ(), 4, 1.5, 0.5, 1.5, 0.0);
                level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.1, player.getZ(), 24, 2.5, 0.8, 2.5, 0.2);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.1F, 1.15F);
            }
            case VURP -> {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 140, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 2, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 160, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 1, false, false, true));
                player.setDeltaMovement(look.scale(1.3).add(0.0, 0.22, 0.0));
                player.hurtMarked = true;
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24.0))) {
                    if (mob.getTarget() == player) {
                        mob.setTarget(null);
                    }
                }
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.7, 0.5, 0.1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.35F);
            }
            case WARDEN -> {
                Vec3 eye = player.getEyePosition();
                Vec3 end = eye.add(look.scale(36.0));
                HitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 strike = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(24.0)) : hit.getLocation();

                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(strike.x, strike.y, strike.z);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
                for (double h = 0.0; h <= 24.0; h += 1.2) {
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, strike.x, strike.y + h, strike.z, 3, 0.35, 0.2, 0.35, 0.02);
                    level.sendParticles(ParticleTypes.END_ROD, strike.x, strike.y + h, strike.z, 2, 0.25, 0.2, 0.25, 0.01);
                }
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strike.x, strike.y + 0.8, strike.z, 40, 2.0, 0.6, 2.0, 0.2);

                AABB impactBox = new AABB(strike.x - 5.5, strike.y - 3.5, strike.z - 5.5, strike.x + 5.5, strike.y + 4.5, strike.z + 5.5);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, impactBox)) {
                    if (target == player) continue;
                    target.hurt(player.damageSources().indirectMagic(player, player), 22.0F);
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                }
                level.playSound(null, strike.x, strike.y, strike.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.4F, 0.9F);
            }
        }

        data.setAbilityCooldown(cooldown);
        data.setAbilityMaxCooldown(cooldown);
        player.displayClientMessage(
                Component.translatable("message.transformers.ultimate." + type.getId()).withStyle(ChatFormatting.AQUA),
                true
        );
        syncIfServer(player, data);
    }

    public static void tryFireJetMissile(ServerPlayer player) {
        TransformerType type = TransformerArmorItem.getFullSetType(player);
        if (type == null) return;
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (!data.isFullyVehicle()) return;
        if (data.getShotsLeft() <= 0 || data.getShootCooldown() > 4) return;

        Vec3 look = player.getLookAngle();
        switch (type.getWeaponKind()) {
            case MISSILE -> {
                if (!player.getAbilities().instabuild && !consumeItem(player, ModItems.MISSILE.get())) {
                    return;
                }
                MissileEntity missile = new MissileEntity(player.level(), player);
                missile.setPos(player.getX() + look.x * 1.4, player.getY() + 0.55 + look.y * 1.4, player.getZ() + look.z * 1.4);
                missile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.8F, 0.4F);
                player.level().addFreshEntity(missile);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.TANK_FIRE.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
            }
            case TANK_SHELL -> {
                if (!player.getAbilities().instabuild && !consumeItem(player, ModItems.TANK_SHELL.get())) {
                    return;
                }
                TankShellEntity shell = new TankShellEntity(player.level(), player);
                shell.setPos(player.getX() + look.x * 1.5, player.getY() + 0.75 + look.y * 1.5, player.getZ() + look.z * 1.5);
                shell.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.2F, 0.2F);
                player.level().addFreshEntity(shell);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.TANK_FIRE.get(), SoundSource.PLAYERS, 1.15F, 0.85F);
            }
            case ENERGON_LASER -> {
                boolean needShard = (data.getShotsLeft() % 4 == 0);
                if (!player.getAbilities().instabuild && needShard && !consumeItem(player, ModItems.ENERGON_CRYSTAL_SHARD.get())) {
                    return;
                }
                EnergonLaserEntity laser = new EnergonLaserEntity(player.level(), player, 7.0F, 0x00D8FF, false);
                laser.setPos(player.getX() + look.x * 1.2, player.getY() + 0.55 + look.y * 1.2, player.getZ() + look.z * 1.2);
                laser.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 4.2F, 0.2F);
                player.level().addFreshEntity(laser);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.65F, 1.8F);
            }
        }

        int remaining = data.getShotsLeft() - 1;
        data.setShotsLeft(remaining);
        int cd = switch (type.getWeaponKind()) {
            case TANK_SHELL -> remaining <= 0 ? 30 : 10;
            case ENERGON_LASER -> remaining <= 0 ? 25 : 2;
            case MISSILE -> remaining <= 0 ? 25 : 5;
        };
        if (data.isOvercharged()) {
            cd = Math.max(1, Math.round(cd * 0.65F));
        }
        data.setShootCooldown(cd);
        syncIfServer(player, data);
    }

    public static void applyOverchargePulse(ServerPlayer player, int ticks, int source) {
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        boolean wasActive = data.isOvercharged();
        int prevSource = data.getOverchargeSource();
        int prevTicks = data.getOverchargeTicks();
        data.setOvercharge(Math.max(data.getOverchargeTicks(), ticks), source);

        if (!wasActive) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.35F, 1.5F);
            player.displayClientMessage(
                    Component.translatable("message.transformers.overcharge.on").withStyle(ChatFormatting.AQUA),
                    true
            );
        }
        if (!wasActive || prevSource != source || prevTicks <= 15) {
            syncIfServer(player, data);
        }
    }

    private static void tickCanisterOvercharge(ServerPlayer player, TFPlayerData data) {
        ItemStack canister = ItemStack.EMPTY;
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof PowerCanisterItem && PowerCanisterItem.getStored(s) > 0) {
                canister = s;
                break;
            }
        }
        if (canister.isEmpty()) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof PowerCanisterItem && PowerCanisterItem.getStored(offhand) > 0) {
                canister = offhand;
            }
        }
        if (canister.isEmpty()) return;

        int drain = 2;
        if (data.isNitroBoosting() || data.isJetpacking() || data.getShootCooldown() > 0 || data.getAbilityCooldown() > 0) {
            drain += 6;
        }
        if (!player.getAbilities().instabuild) {
            int stored = PowerCanisterItem.getStored(canister);
            PowerCanisterItem.setStored(canister, stored - Math.min(stored, drain));
        }

        if (player.tickCount % 20 == 0) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack armor = player.getItemBySlot(slot);
                if (armor.getItem() instanceof TransformerArmorItem && armor.isDamaged()) {
                    int storedNow = PowerCanisterItem.getStored(canister);
                    if (player.getAbilities().instabuild || storedNow >= 15) {
                        if (!player.getAbilities().instabuild) {
                            PowerCanisterItem.setStored(canister, storedNow - 15);
                        }
                        armor.setDamageValue(armor.getDamageValue() - 1);
                        if (player.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                    player.getX(), player.getY() + 1.0, player.getZ(),
                                    3, 0.4, 0.5, 0.4, 0.05);
                        }
                    }
                    break;
                }
            }
        }

        applyOverchargePulse(player, 25, TFPlayerData.OVERCHARGE_CANISTER);
    }

    private static boolean consumeItem(Player player, Item target) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(target)) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    public static void syncIfServer(Player player, TFPlayerData data) {
        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            SyncPlayerTFStatePayload payload = SyncPlayerTFStatePayload.from(serverPlayer.getId(), data);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(serverPlayer, payload);
        }
    }

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player) || player.getInventory() == null) return;
        if (TransformerArmorItem.getFullSetType(player) == null) return;
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (data.getTransformTicks() >= 10 && event.getPose() != Pose.SLEEPING) {
            event.setNewSize(EntityDimensions.scalable(0.85F, 0.85F).withEyeHeight(0.62F));
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (player.getData(ModAttachments.PLAYER_DATA).isFullyGestalt()) {
                return;
            }
            TransformerType type = TransformerArmorItem.getFullSetType(player);
            if (type != null) {
                float mult = type.getFallDamageMultiplier();
                if (mult <= 0.0F) {
                    event.setDistance(0.0F);
                    event.setCanceled(true);
                } else {
                    event.setDistance(event.getDistance() * mult);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.getInventory() == null) return;
        int reinforcedCount = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = player.getItemBySlot(slot);
            if (st.getItem() instanceof TransformerArmorItem
                    && Boolean.TRUE.equals(st.get(ModDataComponents.ARMOR_REINFORCED.get()))) {
                reinforcedCount++;
            }
        }
        if (reinforcedCount > 0) {
            float mult = Math.max(0.5F, 1.0F - reinforcedCount * 0.04F);
            event.setAmount(event.getAmount() * mult);
        }
    }

    private CloudtrapController() {}
}
