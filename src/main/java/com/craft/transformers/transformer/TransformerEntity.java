package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModItems;
import com.craft.transformers.registry.ModSounds;
import com.craft.transformers.workshop.TransformiumSeedEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Port of 1.7.10 EntityTransformer ("Robots in disguise!"):
 * disguises as a vehicle near Villagers, fights Monsters in Robot mode using melee + Energon blasts,
 * avoids active Transformium Seeds, and supports Energon healing & live dyeing.
 */
public class TransformerEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(TransformerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_VEHICLE_MODE =
            SynchedEntityData.defineId(TransformerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_PRIMARY_RGB =
            SynchedEntityData.defineId(TransformerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SECONDARY_RGB =
            SynchedEntityData.defineId(TransformerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MANUAL_LOCK =
            SynchedEntityData.defineId(TransformerEntity.class, EntityDataSerializers.BOOLEAN);

    private int transformTicks = 0;
    private int prevTransformTicks = 0;
    private int rangedCooldown = 0;
    private boolean lastStepMode = false;

    public TransformerEntity(EntityType<? extends TransformerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 28.0)
                .add(Attributes.STEP_HEIGHT, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_VEHICLE_MODE, false);
        builder.define(DATA_PRIMARY_RGB, -1);
        builder.define(DATA_SECONDARY_RGB, -1);
        builder.define(DATA_MANUAL_LOCK, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FleeTransformiumSeedGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(3, new TransformDisguiseGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    public TransformerType getVariant() {
        TransformerType[] values = TransformerType.values();
        int idx = Mth.clamp(this.entityData.get(DATA_VARIANT), 0, values.length - 1);
        return values[idx];
    }

    public void setVariant(TransformerType variant) {
        this.entityData.set(DATA_VARIANT, variant.ordinal());
    }

    public boolean isVehicleMode() {
        return this.entityData.get(DATA_VEHICLE_MODE);
    }

    public void setVehicleMode(boolean vehicleMode) {
        boolean prev = isVehicleMode();
        this.entityData.set(DATA_VEHICLE_MODE, vehicleMode);
        if (!level().isClientSide && prev != vehicleMode) {
            level().playSound(
                    null, getX(), getY(), getZ(),
                    vehicleMode ? ModSounds.TRANSFORM_VEHICLE.get() : ModSounds.TRANSFORM_ROBOT.get(),
                    SoundSource.NEUTRAL, 1.0F, 1.0F
            );
        }
    }

    public boolean isManualLock() {
        return this.entityData.get(DATA_MANUAL_LOCK);
    }

    public void setManualLock(boolean manualLock) {
        this.entityData.set(DATA_MANUAL_LOCK, manualLock);
    }

    public int getPrimaryRgb() {
        return this.entityData.get(DATA_PRIMARY_RGB);
    }

    public int getSecondaryRgb() {
        return this.entityData.get(DATA_SECONDARY_RGB);
    }

    public boolean isDyed() {
        return getPrimaryRgb() >= 0 || getSecondaryRgb() >= 0;
    }

    public void setColors(int primaryRgb, int secondaryRgb) {
        this.entityData.set(DATA_PRIMARY_RGB, primaryRgb);
        this.entityData.set(DATA_SECONDARY_RGB, secondaryRgb);
    }

    public float getTransformProgress(float partialTick) {
        return Mth.lerp(partialTick, prevTransformTicks, transformTicks) / 20.0F;
    }

    @Override
    public void tick() {
        super.tick();
        prevTransformTicks = transformTicks;

        boolean vehicle = isVehicleMode();
        int prevHalf = transformTicks >= 10 ? 1 : 0;
        if (vehicle && transformTicks < 20) {
            transformTicks = Math.min(20, transformTicks + 2);
        } else if (!vehicle && transformTicks > 0) {
            transformTicks = Math.max(0, transformTicks - 2);
        }
        int nowHalf = transformTicks >= 10 ? 1 : 0;
        if (prevHalf != nowHalf) {
            refreshDimensions();
        }

        if (!level().isClientSide) {
            if (lastStepMode != vehicle) {
                lastStepMode = vehicle;
                AttributeInstance stepAttr = getAttribute(Attributes.STEP_HEIGHT);
                if (stepAttr != null) stepAttr.setBaseValue(vehicle ? 1.0 : 0.6);
                AttributeInstance speedAttr = getAttribute(Attributes.MOVEMENT_SPEED);
                if (speedAttr != null) speedAttr.setBaseValue(vehicle ? 0.36 : 0.28);
            }

            if (rangedCooldown > 0) rangedCooldown--;
            LivingEntity target = getTarget();
            if (!vehicle && target != null && target.isAlive()) {
                double distSqr = distanceToSqr(target);
                if (distSqr >= 36.0 && distSqr <= 400.0 && hasLineOfSight(target) && rangedCooldown <= 0) {
                    fireEnergonShot(target);
                    rangedCooldown = 45;
                }
            }
        }
    }

    private void fireEnergonShot(LivingEntity target) {
        int laserColor = switch (getVariant()) {
            case CLOUDTRAP -> 0x55FF66;
            case SKYSTRIKE -> 0x00C8FF;
            case PURGE -> 0xFF5522;
            case SUBWOOFER -> 0x3377FF;
            case VURP -> 0x38F5FF;
            case WARDEN -> 0xB84DFF;
        };
        float dmg = getVariant() == TransformerType.WARDEN ? 11.0F : 7.5F;
        EnergonLaserEntity laser = new EnergonLaserEntity(level(), this, dmg, laserColor, false);
        double eyeY = getY() + 1.55;
        double dx = target.getX() - getX();
        double dy = (target.getY() + target.getBbHeight() * 0.5) - eyeY;
        double dz = target.getZ() - getZ();
        laser.setPos(getX(), eyeY, getZ());
        laser.shoot(dx, dy, dz, 2.6F, 1.5F);
        level().addFreshEntity(laser);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 0.85F, 1.5F);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return transformTicks >= 10
                ? EntityDimensions.scalable(0.85F, 0.85F)
                : EntityDimensions.scalable(0.85F, 2.05F);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null && isVehicleMode()) {
            setManualLock(false);
            setVehicleMode(false);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (isVehicleMode()) {
            return false;
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 1. Heal with Energon shards or cubes
        int healAmount = 0;
        if (stack.is(ModItems.ENERGON_CRYSTAL_SHARD.get()) || stack.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) {
            healAmount = 20;
        } else if (stack.is(com.craft.transformers.registry.ModBlocks.ENERGON_CUBE.get().asItem())
                || stack.is(com.craft.transformers.registry.ModBlocks.RED_ENERGON_CUBE.get().asItem())) {
            healAmount = 50;
        }
        if (healAmount > 0 && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                heal(healAmount);
                if (!player.isCreative()) stack.shrink(1);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.9F, 1.25F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0, getZ(), 18, 0.4, 0.5, 0.4, 0.08);
                player.displayClientMessage(Component.translatable("message.transformers.mob.healed", Math.round(getHealth()), Math.round(getMaxHealth())), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // 2. Dye Transformer live
        Integer dyeRgb = DyeColorUtil.getRgbForDye(stack);
        if (dyeRgb != null && getVariant().supportsDyeing()) {
            if (!level().isClientSide) {
                int curPrim = getPrimaryRgb() >= 0 ? getPrimaryRgb() : 0xFFFFFF;
                int curSec = getSecondaryRgb() >= 0 ? getSecondaryRgb() : 0xFFFFFF;
                if (player.isShiftKeyDown()) {
                    setColors(curPrim, dyeRgb);
                } else {
                    setColors(dyeRgb, curSec);
                }
                if (!player.isCreative()) stack.shrink(1);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.DYE_USE, SoundSource.NEUTRAL, 1.0F, 1.0F);
                player.displayClientMessage(Component.translatable("message.transformers.mob.dyed"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // 3. Wash dyes with water bucket or sponge
        if ((stack.is(Items.WATER_BUCKET) || stack.is(Items.SPONGE)) && isDyed()) {
            if (!level().isClientSide) {
                setColors(-1, -1);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 0.8F, 1.1F);
                player.displayClientMessage(Component.translatable("message.transformers.mob.dye_cleared"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // 4. Empty-hand Shift+Right-Click toggles Vehicle disguise manually
        if (stack.isEmpty() && player.isShiftKeyDown()) {
            if (!level().isClientSide) {
                boolean next = !isVehicleMode();
                setManualLock(next);
                setVehicleMode(next);
                player.displayClientMessage(Component.translatable(
                        next ? "message.transformers.mob.toggled_vehicle" : "message.transformers.mob.toggled_robot"
                ), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
        RandomSource rand = level.getRandom();
        TransformerType chosen;
        if (rand.nextFloat() < 0.05F) {
            chosen = TransformerType.WARDEN;
        } else {
            TransformerType[] standard = {
                    TransformerType.CLOUDTRAP, TransformerType.SKYSTRIKE,
                    TransformerType.PURGE, TransformerType.SUBWOOFER, TransformerType.VURP
            };
            chosen = standard[rand.nextInt(standard.length)];
        }
        setVariant(chosen);
        if (chosen == TransformerType.WARDEN) {
            AttributeInstance maxHp = getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) maxHp.setBaseValue(160.0);
            setHealth(160.0F);
            AttributeInstance atk = getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null) atk.setBaseValue(14.0);
        }
        return data;
    }

    public static boolean checkTransformerSpawnRules(
            EntityType<TransformerEntity> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource rand
    ) {
        return level.getRawBrightness(pos, 0) >= 7
                && level.getBlockState(pos.below()).isSolidRender(level, pos.below());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getId());
        tag.putBoolean("Transformed", isVehicleMode());
        tag.putBoolean("ManualLock", isManualLock());
        tag.putInt("PrimaryRgb", getPrimaryRgb());
        tag.putInt("SecondaryRgb", getSecondaryRgb());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            String id = tag.getString("Variant");
            for (TransformerType t : TransformerType.values()) {
                if (t.getId().equals(id)) {
                    setVariant(t);
                    break;
                }
            }
        }
        boolean transformed = tag.getBoolean("Transformed");
        this.entityData.set(DATA_VEHICLE_MODE, transformed);
        this.transformTicks = transformed ? 20 : 0;
        this.prevTransformTicks = this.transformTicks;
        setManualLock(tag.getBoolean("ManualLock"));
        if (tag.contains("PrimaryRgb") || tag.contains("SecondaryRgb")) {
            setColors(
                    tag.contains("PrimaryRgb") ? tag.getInt("PrimaryRgb") : -1,
                    tag.contains("SecondaryRgb") ? tag.getInt("SecondaryRgb") : -1
            );
        }
        refreshDimensions();
    }

    /**
     * Port of 1.7.10 EntityAITransform ("Robots in disguise!").
     */
    private static class TransformDisguiseGoal extends Goal {
        private final TransformerEntity mob;
        private int checkTicker = 0;

        TransformDisguiseGoal(TransformerEntity mob) {
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            return mob.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isAlive();
        }

        @Override
        public void tick() {
            if (++checkTicker < 10) return;
            checkTicker = 0;

            if (mob.isManualLock()) return;

            LivingEntity target = mob.getTarget();
            if (target != null && target.isAlive()) {
                if (mob.isVehicleMode()) mob.setVehicleMode(false);
                return;
            }

            boolean villagerNearby = !mob.level().getEntitiesOfClass(
                    Villager.class, mob.getBoundingBox().inflate(14.0)
            ).isEmpty();
            if (villagerNearby != mob.isVehicleMode()) {
                mob.setVehicleMode(villagerNearby);
            }
        }
    }

    /**
     * Flees active Transformium Seed entities (faithful to 1.7.10 EntityAIAvoidEntity vs TransformiumSeed).
     */
    private static class FleeTransformiumSeedGoal extends Goal {
        private final TransformerEntity mob;
        @Nullable
        private TransformiumSeedEntity seedTarget;
        private int recalcTicks = 0;

        FleeTransformiumSeedGoal(TransformerEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            List<TransformiumSeedEntity> seeds = mob.level().getEntitiesOfClass(
                    TransformiumSeedEntity.class, mob.getBoundingBox().inflate(24.0)
            );
            if (seeds.isEmpty()) return false;
            seedTarget = seeds.stream()
                    .min(Comparator.comparingDouble(mob::distanceToSqr))
                    .orElse(null);
            return seedTarget != null;
        }

        @Override
        public boolean canContinueToUse() {
            return seedTarget != null && seedTarget.isAlive() && mob.distanceToSqr(seedTarget) < 625.0;
        }

        @Override
        public void tick() {
            if (seedTarget == null || --recalcTicks > 0) return;
            recalcTicks = 10;
            Vec3 away = mob.position().subtract(seedTarget.position());
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1.0, 0.0, 0.0);
            Vec3 dest = mob.position().add(away.normalize().scale(12.0));
            mob.getNavigation().moveTo(dest.x, dest.y, dest.z, 1.35);
        }

        @Override
        public void stop() {
            seedTarget = null;
        }
    }
}
