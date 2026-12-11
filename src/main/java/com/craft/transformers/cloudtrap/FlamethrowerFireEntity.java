package com.craft.transformers.cloudtrap;

import com.craft.transformers.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class FlamethrowerFireEntity extends ThrowableProjectile {
    private final int maxAge = 11;

    public FlamethrowerFireEntity(EntityType<? extends FlamethrowerFireEntity> entityType, Level level) {
        super(entityType, level);
    }

    public FlamethrowerFireEntity(Level level, LivingEntity shooter) {
        super(ModEntities.FLAMETHROWER_FIRE.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount >= maxAge || this.isInWaterOrRain()) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (target == getOwner()) return;

        float lifeFactor = Math.max(0.25F, (float) (maxAge - tickCount) / maxAge);
        target.igniteForSeconds(Math.max(2, Math.round(7.0F * lifeFactor)));

        if (!this.level().isClientSide) {
            Entity owner = getOwner();
            if (owner instanceof Player player) {
                target.hurt(this.damageSources().playerAttack(player), 5.0F * lifeFactor);
            } else {
                target.hurt(this.damageSources().onFire(), 4.0F * lifeFactor);
            }
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            if (this.random.nextInt(9) == 0) {
                BlockPos firePos = result.getBlockPos().relative(result.getDirection());
                if (this.level().isEmptyBlock(firePos) && BaseFireBlock.canBePlacedAt(this.level(), firePos, result.getDirection())) {
                    this.level().setBlockAndUpdate(firePos, BaseFireBlock.getState(this.level(), firePos));
                }
            }
            this.discard();
        }
    }
}
