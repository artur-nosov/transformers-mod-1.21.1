package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class TankShellEntity extends ThrowableProjectile {
    public TankShellEntity(EntityType<? extends TankShellEntity> type, Level level) {
        super(type, level);
    }

    public TankShellEntity(Level level, LivingEntity shooter) {
        super(ModEntities.TANK_SHELL.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0.025;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 120) {
            this.discard();
            return;
        }
        if (this.level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 0.18;
                double oy = (this.random.nextDouble() - 0.5) * 0.18;
                double oz = (this.random.nextDouble() - 0.5) * 0.18;
                this.level().addParticle(ParticleTypes.SMOKE, getX() + ox, getY() + oy, getZ() + oz, 0, 0, 0);
            }
            this.level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide) {
            Entity target = result.getEntity();
            target.hurt(this.damageSources().thrown(this, this.getOwner()), 18.0F);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            this.level().explode(this, getX(), getY(), getZ(), 3.2F, Level.ExplosionInteraction.MOB);
            this.discard();
        }
    }
}
