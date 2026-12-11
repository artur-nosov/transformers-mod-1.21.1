package com.craft.transformers.cloudtrap;

import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FlamethrowerItem extends Item {
    public FlamethrowerItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (!CloudtrapArmorItem.isWearingFullSet(player) || data.isVehicleMode()) {
            return InteractionResultHolder.fail(stack);
        }
        if (!player.getAbilities().instabuild && !hasEnergonAmmo(player)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(usedHand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (!(livingEntity instanceof Player player)) return;
        if (!CloudtrapArmorItem.isWearingFullSet(player)) {
            player.stopUsingItem();
            return;
        }
        int elapsed = getUseDuration(stack, livingEntity) - remainingUseDuration;
        if (elapsed >= 60) {
            player.stopUsingItem();
            return;
        }
        if (!player.getAbilities().instabuild && !hasEnergonAmmo(player)) {
            player.stopUsingItem();
            return;
        }

        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 muzzle = player.getEyePosition().add(look.scale(0.75)).add(right.scale(0.32)).add(0, -0.22, 0);

        if (elapsed % 4 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.65F, 1.25F);
            // Subtle flamethrower recoil
            Vec3 recoil = new Vec3(-look.x * 0.04, 0, -look.z * 0.04);
            player.push(recoil.x, 0, recoil.z);
        }

        if (level.isClientSide) {
            for (int i = 0; i < 14; i++) {
                double vx = look.x * 0.85 + (level.random.nextDouble() - 0.5) * 0.24;
                double vy = look.y * 0.85 + (level.random.nextDouble() - 0.5) * 0.24;
                double vz = look.z * 0.85 + (level.random.nextDouble() - 0.5) * 0.24;
                level.addParticle(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, vx, vy, vz);
                if (i % 4 == 0) {
                    level.addParticle(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, vx * 0.4, vy * 0.4, vz * 0.4);
                }
            }
        } else {
            for (int i = 0; i < 3; i++) {
                FlamethrowerFireEntity fire = new FlamethrowerFireEntity(level, player);
                fire.setPos(muzzle.x, muzzle.y, muzzle.z);
                double vx = look.x * 0.95 + (level.random.nextDouble() - 0.5) * 0.22;
                double vy = look.y * 0.95 + (level.random.nextDouble() - 0.5) * 0.22;
                double vz = look.z * 0.95 + (level.random.nextDouble() - 0.5) * 0.22;
                fire.setDeltaMovement(vx, vy, vz);
                level.addFreshEntity(fire);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        if (!level.isClientSide && livingEntity instanceof Player player) {
            if (!player.getAbilities().instabuild) {
                consumeOneEnergonShard(player);
                EquipmentSlot handSlot = player.getUsedItemHand() == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND
                        : EquipmentSlot.OFFHAND;
                stack.hurtAndBreak(1, player, handSlot);
            }
        }
    }

    private static boolean hasEnergonAmmo(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.ENERGON_CRYSTAL_SHARD.get()) || s.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) {
                return true;
            }
        }
        return false;
    }

    private static void consumeOneEnergonShard(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.ENERGON_CRYSTAL_SHARD.get()) || s.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) {
                s.shrink(1);
                return;
            }
        }
    }
}
