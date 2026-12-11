package com.craft.transformers.meteor;

import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.groundbridge.EnergonCrystalBlock;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModEntities;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.transformer.TransformerEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Descending Cybertronian Protoform Pod meteor that streaks across the sky,
 * carves a Transformium crater with Energon crystals, leaves a loot chest,
 * and occasionally deploys a live Transformer.
 */
public class ProtoformPodEntity extends Entity {
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean summonedByBeacon;
    private boolean impacted = false;

    public ProtoformPodEntity(EntityType<? extends ProtoformPodEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.noPhysics = true;
    }

    public ProtoformPodEntity(Level level, double startX, double startY, double startZ, BlockPos landPos, boolean summonedByBeacon) {
        this(ModEntities.PROTOFORM_POD.get(), level);
        this.setPos(startX, startY, startZ);
        this.xo = startX;
        this.yo = startY;
        this.zo = startZ;
        this.targetX = landPos.getX() + 0.5;
        this.targetY = landPos.getY() + 0.5;
        this.targetZ = landPos.getZ() + 0.5;
        this.summonedByBeacon = summonedByBeacon;
        Vec3 vel = new Vec3(this.targetX - startX, this.targetY - startY, this.targetZ - startZ)
                .normalize()
                .scale(1.35);
        this.setDeltaMovement(vel);
    }

    public static ProtoformPodEntity spawnPodToward(ServerLevel level, BlockPos landPos, boolean summonedByBeacon) {
        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double horiz = summonedByBeacon
                ? (24.0 + level.random.nextDouble() * 12.0)
                : (38.0 + level.random.nextDouble() * 16.0);
        double startX = landPos.getX() + 0.5 + Math.cos(angle) * horiz;
        double startZ = landPos.getZ() + 0.5 + Math.sin(angle) * horiz;
        double startY = Math.min(level.getMaxBuildHeight() - 10, landPos.getY() + 88.0);

        ProtoformPodEntity pod = new ProtoformPodEntity(level, startX, startY, startZ, landPos, summonedByBeacon);
        level.addFreshEntity(pod);

        Vec3 center = Vec3.atCenterOf(landPos);
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(center) <= 256.0 * 256.0) {
                sp.sendSystemMessage(Component.translatable("message.transformers.pod.incoming").withStyle(ChatFormatting.GOLD));
                level.playSound(null, sp.getX(), sp.getY() + 20.0, sp.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8F, 0.7F);
            }
        }
        return pod;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();

        Vec3 vel = this.getDeltaMovement();
        Vec3 currentPos = this.position();
        Vec3 nextPos = currentPos.add(vel);

        if (this.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(
                        ParticleTypes.FLAME,
                        getX() + (random.nextDouble() - 0.5) * 0.6,
                        getY() + (random.nextDouble() - 0.5) * 0.6,
                        getZ() + (random.nextDouble() - 0.5) * 0.6,
                        -vel.x * 0.15 + (random.nextDouble() - 0.5) * 0.06,
                        -vel.y * 0.15 + 0.04,
                        -vel.z * 0.15 + (random.nextDouble() - 0.5) * 0.06
                );
            }
            for (int i = 0; i < 2; i++) {
                this.level().addParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        getX() + (random.nextDouble() - 0.5) * 0.5,
                        getY() + (random.nextDouble() - 0.5) * 0.5,
                        getZ() + (random.nextDouble() - 0.5) * 0.5,
                        -vel.x * 0.1, 0.06, -vel.z * 0.1
                );
                this.level().addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        getX() + (random.nextDouble() - 0.5) * 0.8,
                        getY() + (random.nextDouble() - 0.5) * 0.8,
                        getZ() + (random.nextDouble() - 0.5) * 0.8,
                        -vel.x * 0.08, -vel.y * 0.08, -vel.z * 0.08
                );
            }
            this.level().addParticle(
                    ParticleTypes.SOUL_FIRE_FLAME,
                    getX() + (random.nextDouble() - 0.5) * 0.4,
                    getY() + (random.nextDouble() - 0.5) * 0.4,
                    getZ() + (random.nextDouble() - 0.5) * 0.4,
                    -vel.x * 0.12, -vel.y * 0.12, -vel.z * 0.12
            );
            this.setPos(nextPos.x, nextPos.y, nextPos.z);
            return;
        }

        ServerLevel serverLevel = (ServerLevel) this.level();
        if (this.tickCount % 8 == 0) {
            serverLevel.playSound(null, getX(), getY(), getZ(),
                    SoundEvents.FIRECHARGE_USE, SoundSource.AMBIENT, 2.0F, 0.55F);
        }

        HitResult hit = serverLevel.clip(new ClipContext(
                currentPos, nextPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        if (hit.getType() != HitResult.Type.MISS
                || nextPos.y <= serverLevel.getMinBuildHeight() + 5
                || this.tickCount > 220) {
            BlockPos impactPos = hit.getType() == HitResult.Type.BLOCK
                    ? ((BlockHitResult) hit).getBlockPos()
                    : BlockPos.containing(currentPos);
            onImpact(serverLevel, impactPos);
            this.discard();
        } else {
            this.setPos(nextPos.x, nextPos.y, nextPos.z);
        }
    }

    private void onImpact(ServerLevel level, BlockPos center) {
        if (impacted) return;
        impacted = true;

        // Audio & explosion visuals
        level.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3.0F, 0.65F);
        level.playSound(null, center, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 2.0F, 0.75F);
        level.playSound(null, center, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.6F, 0.5F);

        double cx = center.getX() + 0.5;
        double cy = center.getY() + 0.5;
        double cz = center.getZ() + 0.5;
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy + 0.5, cz, 3, 1.2, 0.8, 1.2, 0.05);
        level.sendParticles(ParticleTypes.FLAME, cx, cy + 0.5, cz, 45, 2.5, 1.5, 2.5, 0.16);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, cy + 1.0, cz, 35, 2.8, 1.5, 2.8, 0.08);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, cy + 0.5, cz, 45, 2.5, 1.5, 2.5, 0.25);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy + 0.5, cz, 25, 2.0, 1.2, 2.0, 0.12);

        // Shockwave damage & knockback
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(5.5))) {
            Vec3 away = e.position().subtract(cx, cy, cz);
            Vec3 kb = away.lengthSqr() > 0.01 ? away.normalize().scale(1.6).add(0.0, 0.65, 0.0) : new Vec3(0.0, 0.8, 0.0);
            e.push(kb.x, kb.y, kb.z);
            e.hurtMarked = true;
            e.hurt(level.damageSources().explosion(null, null), 8.0F);
        }

        // Safe crater generation
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -3; dy <= 4; dy++) {
                    double dist = Math.sqrt(dx * dx + dz * dz + (dy < 0 ? dy * dy * 1.8 : dy * dy * 0.85));
                    BlockPos p = center.offset(dx, dy, dz);
                    if (!canReplace(level, p)) continue;

                    BlockState state = level.getBlockState(p);
                    if (dist < 3.1 && dy >= -2) {
                        if (!state.isAir()) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                        }
                    } else if (dist >= 3.0 && dist <= 4.3 && dy <= 1) {
                        if (!state.isAir() || dy <= -1) {
                            float r = level.random.nextFloat();
                            BlockState shell;
                            if (r < 0.20F) {
                                shell = ModBlocks.TRANSFORMIUM_ORE.get().defaultBlockState();
                            } else if (r < 0.32F) {
                                shell = ModBlocks.ENERGON_ORE.get().defaultBlockState();
                            } else if (r < 0.36F) {
                                shell = Blocks.MAGMA_BLOCK.defaultBlockState();
                            } else {
                                shell = ModBlocks.TRANSFORMIUM_STONE.get().defaultBlockState();
                            }
                            level.setBlock(p, shell, 3);
                        }
                    }
                }
            }
        }

        // Place 3 to 6 Energon crystals around crater rim/floor
        List<BlockPos> crystalSpots = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockPos below = p.below();
                    if (level.isEmptyBlock(p) && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                        crystalSpots.add(p);
                        break;
                    }
                }
            }
        }
        Collections.shuffle(crystalSpots);
        int crystalCount = Math.min(crystalSpots.size(), 3 + level.random.nextInt(4));
        for (int i = 0; i < crystalCount; i++) {
            BlockPos cp = crystalSpots.get(i);
            BlockState crystal = (level.random.nextFloat() < 0.75F
                    ? ModBlocks.ENERGON_CRYSTAL.get()
                    : ModBlocks.RED_ENERGON_CRYSTAL.get())
                    .defaultBlockState()
                    .setValue(EnergonCrystalBlock.FACING, Direction.UP);
            level.setBlock(cp, crystal, 3);
        }

        // Place Protoform supply chest at crater center floor
        BlockPos chestPos = center;
        for (int dy = -2; dy <= 2; dy++) {
            BlockPos cand = center.offset(0, dy, 0);
            if (canReplace(level, cand)) {
                chestPos = cand;
                if (level.getBlockState(cand.below()).isFaceSturdy(level, cand.below(), Direction.UP)) {
                    break;
                }
            }
        }
        if (canReplace(level, chestPos)) {
            if (level.isEmptyBlock(chestPos.below()) && canReplace(level, chestPos.below())) {
                level.setBlock(chestPos.below(), ModBlocks.TRANSFORMIUM_STONE.get().defaultBlockState(), 3);
            }
            if (!level.isEmptyBlock(chestPos.above()) && canReplace(level, chestPos.above())) {
                level.setBlock(chestPos.above(), Blocks.AIR.defaultBlockState(), 3);
            }
            level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                chest.setComponents(DataComponentMap.builder()
                        .set(DataComponents.CUSTOM_NAME,
                                Component.translatable("container.transformers.protoform_pod").withStyle(ChatFormatting.AQUA))
                        .build());
                populatePodLoot(chest, level.random);
                chest.setChanged();
            }
        }

        // 40% chance a live Transformer emerges from the pod
        boolean spawnedTransformer = false;
        if (level.random.nextFloat() < 0.40F) {
            TransformerEntity tf = ModEntities.TRANSFORMER.get().create(level);
            if (tf != null) {
                BlockPos spawnAt = level.isEmptyBlock(chestPos.east()) && level.isEmptyBlock(chestPos.east().above())
                        ? chestPos.east()
                        : chestPos.above();
                tf.moveTo(spawnAt.getX() + 0.5, spawnAt.getY() + 0.1, spawnAt.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                tf.finalizeSpawn(level, level.getCurrentDifficultyAt(chestPos), MobSpawnType.EVENT, null);
                tf.setPersistenceRequired();
                level.addFreshEntity(tf);
                spawnedTransformer = true;
            }
        }

        // Notify nearby players of exact impact location
        String msgKey = spawnedTransformer ? "message.transformers.pod.landed_with_transformer" : "message.transformers.pod.landed";
        Vec3 impactVec = Vec3.atCenterOf(chestPos);
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceToSqr(impactVec) <= 256.0 * 256.0) {
                sp.sendSystemMessage(Component.translatable(msgKey,
                        chestPos.getX(), chestPos.getY(), chestPos.getZ()).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    private static boolean canReplace(ServerLevel level, BlockPos pos) {
        if (pos.getY() <= level.getMinBuildHeight() + 2 || pos.getY() >= level.getMaxBuildHeight() - 1) {
            return false;
        }
        if (level.getBlockEntity(pos) != null) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getDestroySpeed(level, pos) >= 0.0F;
    }

    private static void populatePodLoot(ChestBlockEntity chest, RandomSource rand) {
        List<ItemStack> items = new ArrayList<>();
        items.add(new ItemStack(ModItems.TRANSFORMIUM_FRAGMENT.get(), 4 + rand.nextInt(7)));
        items.add(new ItemStack(ModItems.ENERGON_CRYSTAL_SHARD.get(), 6 + rand.nextInt(9)));
        items.add(new ItemStack(
                rand.nextBoolean() ? ModItems.TRANSFORMIUM_ALLOY.get() : ModItems.CRUDE_FLUX_ALLOY.get(),
                2 + rand.nextInt(5)));

        int extraRolls = 3 + rand.nextInt(3);
        for (int i = 0; i < extraRolls; i++) {
            items.add(rollStandardPodItem(rand));
        }

        if (rand.nextFloat() < 0.25F) {
            items.add(rollRarePodItem(rand));
        }

        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            slots.add(i);
        }
        Collections.shuffle(slots);
        int count = Math.min(items.size(), slots.size());
        for (int i = 0; i < count; i++) {
            chest.setItem(slots.get(i), items.get(i));
        }
    }

    private static ItemStack rollStandardPodItem(RandomSource rand) {
        return switch (rand.nextInt(9)) {
            case 0 -> new ItemStack(ModItems.RED_ENERGON_CRYSTAL_SHARD.get(), 2 + rand.nextInt(4));
            case 1 -> new ItemStack(ModItems.BASIC_CIRCUIT.get(), 1 + rand.nextInt(3));
            case 2 -> new ItemStack(ModItems.ADVANCED_CIRCUIT.get(), 1 + rand.nextInt(2));
            case 3 -> new ItemStack(ModItems.ENERGON_COIL.get(), 1 + rand.nextInt(2));
            case 4 -> new ItemStack(ModItems.SMALL_THRUSTER.get(), 1);
            case 5 -> new ItemStack(ModItems.STANDARD_ENGINE.get(), 1);
            case 6 -> new ItemStack(ModItems.MISSILE.get(), 4 + rand.nextInt(5));
            case 7 -> new ItemStack(ModItems.TANK_SHELL.get(), 4 + rand.nextInt(5));
            default -> {
                PowerCanisterItem item = rand.nextBoolean()
                        ? ModItems.POWER_CANISTER_IRON.get()
                        : ModItems.POWER_CANISTER_GOLD.get();
                ItemStack canister = new ItemStack(item);
                int min = item.getCapacity() / 2;
                PowerCanisterItem.setStored(canister, min + rand.nextInt(item.getCapacity() - min + 1));
                yield canister;
            }
        };
    }

    private static ItemStack rollRarePodItem(RandomSource rand) {
        float roll = rand.nextFloat();
        if (roll < 0.10F) {
            return new ItemStack(ModItems.SINGULARITY.get(), 1);
        }
        if (roll < 0.45F) {
            return switch (rand.nextInt(3)) {
                case 0 -> new ItemStack(ModItems.SPACE_BRIDGE_CORE.get(), 1);
                case 1 -> new ItemStack(ModItems.LEVELER_CORE.get(), 1);
                default -> new ItemStack(ModItems.RANGE_CORE.get(), 1);
            };
        }
        if (roll < 0.72F) {
            PowerCanisterItem diamond = ModItems.POWER_CANISTER_DIAMOND.get();
            ItemStack canister = new ItemStack(diamond);
            int min = diamond.getCapacity() / 2;
            PowerCanisterItem.setStored(canister, min + rand.nextInt(diamond.getCapacity() - min + 1));
            return canister;
        }
        return switch (rand.nextInt(6)) {
            case 0 -> new ItemStack(ModItems.DISPLAY_VEHICLE_CLOUDTRAP.get(), 1);
            case 1 -> new ItemStack(ModItems.DISPLAY_VEHICLE_SKYSTRIKE.get(), 1);
            case 2 -> new ItemStack(ModItems.DISPLAY_VEHICLE_PURGE.get(), 1);
            case 3 -> new ItemStack(ModItems.DISPLAY_VEHICLE_SUBWOOFER.get(), 1);
            case 4 -> new ItemStack(ModItems.DISPLAY_VEHICLE_VURP.get(), 1);
            default -> new ItemStack(ModItems.DISPLAY_VEHICLE_WARDEN.get(), 1);
        };
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.targetX = tag.getDouble("TargetX");
        this.targetY = tag.getDouble("TargetY");
        this.targetZ = tag.getDouble("TargetZ");
        this.summonedByBeacon = tag.getBoolean("SummonedByBeacon");
        this.impacted = tag.getBoolean("Impacted");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("TargetX", targetX);
        tag.putDouble("TargetY", targetY);
        tag.putDouble("TargetZ", targetZ);
        tag.putBoolean("SummonedByBeacon", summonedByBeacon);
        tag.putBoolean("Impacted", impacted);
    }
}
