package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class EnergonLaserEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(EnergonLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(EnergonLaserEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PIERCING =
            SynchedEntityData.defineId(EnergonLaserEntity.class, EntityDataSerializers.BOOLEAN);

    public EnergonLaserEntity(EntityType<? extends EnergonLaserEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public EnergonLaserEntity(Level level, LivingEntity shooter, float damage, int rgbColor, boolean piercing) {
        super(ModEntities.ENERGON_LASER.get(), shooter, level);
        this.setNoGravity(true);
        this.entityData.set(DATA_DAMAGE, damage);
        this.entityData.set(DATA_COLOR, rgbColor);
        this.entityData.set(DATA_PIERCING, piercing);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_DAMAGE, 7.0F);
        builder.define(DATA_COLOR, 0x00D8FF);
        builder.define(DATA_PIERCING, false);
    }

    public float getDamage() { return this.entityData.get(DATA_DAMAGE); }
    public int getRgbColor() { return this.entityData.get(DATA_COLOR); }
    public boolean isPiercing() { return this.entityData.get(DATA_PIERCING); }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 60) {
            this.discard();
            return;
        }
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!this.level().isClientSide) {
            Entity target = result.getEntity();
            if (target != this.getOwner()) {
                target.hurt(this.damageSources().mobProjectile(this, this.getOwner() instanceof LivingEntity le ? le : null), getDamage());
                if (!isPiercing()) {
                    this.discard();
                }
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", getDamage());
        tag.putInt("Color", getRgbColor());
        tag.putBoolean("Piercing", isPiercing());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) this.entityData.set(DATA_DAMAGE, tag.getFloat("Damage"));
        if (tag.contains("Color")) this.entityData.set(DATA_COLOR, tag.getInt("Color"));
        this.entityData.set(DATA_PIERCING, tag.getBoolean("Piercing"));
    }
}
