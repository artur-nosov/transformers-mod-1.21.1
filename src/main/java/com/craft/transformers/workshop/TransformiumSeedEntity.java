package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Activated Transformium Seed: ascends while unfolding its metallic petals,
 * then unleashes an expanding cyberforming shockwave that converts terrain into
 * Transformium Stone (and occasional Transformium Ore) before a final detonation.
 */
public class TransformiumSeedEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_TICKS =
            SynchedEntityData.defineId(TransformiumSeedEntity.class, EntityDataSerializers.INT);

    public static final int ASCENT_TICKS = 100;
    public static final int WAVE_TICKS = 40;
    public static final int TOTAL_TICKS = ASCENT_TICKS + WAVE_TICKS;

    @Nullable
    private LivingEntity owner;

    public TransformiumSeedEntity(EntityType<? extends TransformiumSeedEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public TransformiumSeedEntity(Level level, double x, double y, double z, @Nullable LivingEntity owner) {
        this(ModEntities.TRANSFORMIUM_SEED.get(), level);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.setDeltaMovement(0.0, 0.08, 0.0);
        this.owner = owner;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TICKS, 0);
    }

    public int getSeedTicks() {
        return this.entityData.get(DATA_TICKS);
    }

    private void setSeedTicks(int ticks) {
        this.entityData.set(DATA_TICKS, ticks);
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();

        int ticks = getSeedTicks();

        if (ticks < ASCENT_TICKS) {
            Vec3 vel = this.getDeltaMovement();
            double nextYVel = Math.max(0.015, vel.y - 0.0005);
            this.setDeltaMovement(0.0, nextYVel, 0.0);
            this.move(MoverType.SELF, this.getDeltaMovement());
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }

        if (this.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 0.25;
                double oz = (this.random.nextDouble() - 0.5) * 0.25;
                this.level().addParticle(ParticleTypes.FLAME, getX() + ox, getY() - 0.2, getZ() + oz, 0.0, -0.28, 0.0);
            }
            if (ticks % 2 == 0) {
                this.level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() - 0.25, getZ(), 0.0, -0.1, 0.0);
            }
            return;
        }

        // Server-side progression
        if (ticks % 5 == 0) {
            float pitch = 0.5F + Mth.clamp((float) ticks / 90.0F, 0.0F, 1.5F);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 1.4F, pitch);
            if (ticks < ASCENT_TICKS && ticks % 10 == 0) {
                this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.2F, pitch);
            }
        }

        if (ticks >= ASCENT_TICKS) {
            int fuse = ticks - ASCENT_TICKS;
            if (fuse >= WAVE_TICKS) {
                detonate();
                this.discard();
                return;
            }
            runCyberformingRing(fuse + 1);
        }

        setSeedTicks(ticks + 1);
    }

    private void runCyberformingRing(int waveStep) {
        double radius = waveStep * 0.65; // expands cleanly from ~0.65 to 26 blocks over 40 ticks
        double originX = this.getX();
        double originZ = this.getZ();

        Set<Long> visitedCols = new HashSet<>();
        int samples = Math.max(24, (int) (radius * 9.0));
        BlockState transformiumStone = ModBlocks.TRANSFORMIUM_STONE.get().defaultBlockState();
        BlockState transformiumOre = ModBlocks.TRANSFORMIUM_ORE.get().defaultBlockState();

        for (int i = 0; i < samples; i++) {
            double angle = (Math.PI * 2.0 * i) / samples;
            int bx = Mth.floor(originX + Math.sin(angle) * radius);
            int bz = Mth.floor(originZ + Math.cos(angle) * radius);
            long colKey = BlockPos.asLong(bx, 0, bz);
            if (!visitedCols.add(colKey)) continue;

            // Include radius tolerance fill for center steps
            int surfaceY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) - 1;
            if (surfaceY <= this.level().getMinBuildHeight()) continue;

            for (int depth = 0; depth < 3; depth++) {
                BlockPos target = new BlockPos(bx, surfaceY - depth, bz);
                BlockState existing = this.level().getBlockState(target);
                if (canCyberform(existing, target)) {
                    BlockState replacement = (depth > 0 && this.random.nextFloat() < 0.03F)
                            ? transformiumOre
                            : transformiumStone;
                    this.level().setBlock(target, replacement, Block.UPDATE_CLIENTS);
                }
            }

            if (this.level() instanceof ServerLevel serverLevel && (i % 3 == 0)) {
                serverLevel.sendParticles(
                        ParticleTypes.FLAME,
                        bx + 0.5,
                        surfaceY + 1.25,
                        bz + 0.5,
                        1,
                        0.15, 0.15, 0.15,
                        0.02
                );
            }
        }

        // Convert the column directly underneath on the first step too
        if (waveStep == 1) {
            int cx = Mth.floor(originX);
            int cz = Mth.floor(originZ);
            int cy = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz) - 1;
            for (int depth = 0; depth < 3; depth++) {
                BlockPos target = new BlockPos(cx, cy - depth, cz);
                BlockState existing = this.level().getBlockState(target);
                if (canCyberform(existing, target)) {
                    this.level().setBlock(target, transformiumStone, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Scorch and damage living entities along the shockwave ring
        AABB ringBox = new AABB(
                originX - radius - 2.0, this.level().getMinBuildHeight(), originZ - radius - 2.0,
                originX + radius + 2.0, this.level().getMaxBuildHeight(), originZ + radius + 2.0
        );
        List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, ringBox);
        for (LivingEntity living : entities) {
            if (living instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            double dx = living.getX() - originX;
            double dz = living.getZ() - originZ;
            double horizontalDist = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(horizontalDist - radius) <= 2.5) {
                living.igniteForSeconds(4.0F);
                living.hurt(this.damageSources().explosion(this, owner), 30.0F);
            }
        }
    }

    private boolean canCyberform(BlockState state, BlockPos pos) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.is(ModBlocks.TRANSFORMIUM_STONE.get()) || state.is(ModBlocks.TRANSFORMIUM_ORE.get())) return false;
        if (state.is(Blocks.BEDROCK) || state.getDestroySpeed(this.level(), pos) < 0.0F) return false;
        return this.level().getBlockEntity(pos) == null;
    }

    private void detonate() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 4, 1.5, 1.0, 1.5, 0.0);
            serverLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4.0F, 0.85F);
            // ExplosionInteraction.NONE deals heavy final blast damage while preserving the cyberformed Transformium Stone terrain
            this.level().explode(this, getX(), getY(), getZ(), 6.0F, false, Level.ExplosionInteraction.NONE);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setSeedTicks(tag.getInt("SeedTicks"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("SeedTicks", getSeedTicks());
    }
}
