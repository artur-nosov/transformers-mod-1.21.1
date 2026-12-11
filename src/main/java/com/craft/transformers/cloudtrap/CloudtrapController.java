package com.craft.transformers.cloudtrap;

import com.craft.transformers.network.SyncPlayerTFStatePayload;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModSounds;
import com.craft.transformers.transformer.EnergonLaserEntity;
import com.craft.transformers.transformer.TankShellEntity;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

        if (!fullSet && (data.isVehicleMode() || data.getTransformTicks() > 0 || data.isJetpacking() || data.isStealthForce())) {
            data.setVehicleMode(false);
            data.setStealthForce(false);
            data.setTransformTicks(0);
            data.setJetpacking(false);
            data.setForwardKmph(0.0);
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
            data.setNitro(data.getNitro() + 0.004F);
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
                data.setNitro(data.getNitro() - 0.005F);
            }
        } else {
            data.setNitro(data.getNitro() + 0.0035F);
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
                data.setNitro(data.getNitro() - 0.004F);
            }
        } else {
            data.setNitro(data.getNitro() + 0.0035F);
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
        data.setShootCooldown(cd);
        syncIfServer(player, data);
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
