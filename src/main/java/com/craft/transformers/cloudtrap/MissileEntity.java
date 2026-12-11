package com.craft.transformers.cloudtrap;

import com.craft.transformers.registry.ModEntities;
import com.craft.transformers.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class MissileEntity extends ThrowableItemProjectile {
    public MissileEntity(EntityType<? extends MissileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public MissileEntity(Level level, LivingEntity shooter) {
        super(ModEntities.MISSILE.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.MISSILE.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.005;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 120) {
            this.discard();
            return;
        }
        if (this.level().isClientSide) {
            for (int i = 0; i < 6; i++) {
                double spreadX = (this.random.nextDouble() - 0.5) * 0.22;
                double spreadY = (this.random.nextDouble() - 0.5) * 0.22;
                double spreadZ = (this.random.nextDouble() - 0.5) * 0.22;
                this.level().addParticle(ParticleTypes.SMOKE, getX() + spreadX, getY() + spreadY, getZ() + spreadZ, 0, 0, 0);
                if (i == 0) {
                    this.level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
                }
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            this.level().explode(
                    this,
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    3.5F,
                    Level.ExplosionInteraction.BLOCK
            );
            this.discard();
        }
    }
}
