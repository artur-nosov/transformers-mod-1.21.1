package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Expanding sonic shockwave ring fired by Subwoofer's Bass Blaster.
 * Shatters glass blocks on impact and knocks back living targets.
 */
public class BassChargeEntity extends ThrowableProjectile {
    public BassChargeEntity(EntityType<? extends BassChargeEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public BassChargeEntity(Level level, LivingEntity shooter) {
        super(ModEntities.BASS_CHARGE.get(), shooter, level);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 20) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide) {
            Entity target = result.getEntity();
            if (target != getOwner()) {
                float dmg = Math.max(1.5F, 6.0F * (1.0F - (float) tickCount / 24.0F));
                Entity owner = getOwner();
                target.hurt(owner instanceof LivingEntity le
                        ? damageSources().sonicBoom(le)
                        : damageSources().thrown(this, owner), dmg);
                target.invulnerableTime = 0;
                Vec3 push = getDeltaMovement().normalize().scale(0.85).add(0.0, 0.25, 0.0);
                target.push(push.x, push.y, push.z);
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            BlockPos pos = result.getBlockPos();
            BlockState state = level().getBlockState(pos);
            if (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES) || state.getBlock() instanceof TransparentBlock) {
                level().destroyBlock(pos, false, getOwner());
            } else {
                this.discard();
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
    }
}
