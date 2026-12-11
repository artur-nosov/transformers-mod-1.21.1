package com.craft.transformers.transformer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Purge's Katana: high-damage Cybertronian blade; Right-Click performs a dash-slash lunge.
 */
public class PurgesKatanaItem extends SwordItem {
    public PurgesKatanaItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(SwordItem.createAttributes(Tiers.DIAMOND, 5, -2.2F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        Vec3 look = player.getLookAngle();
        Vec3 lunge = new Vec3(look.x * 1.45, Math.max(0.18, look.y * 0.6 + 0.15), look.z * 1.45);
        player.setDeltaMovement(lunge);
        player.hasImpulse = true;

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.15F);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 slashCenter = player.position().add(0, 1.0, 0).add(look.scale(1.8));
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, slashCenter.x, slashCenter.y, slashCenter.z, 3, 0.4, 0.2, 0.4, 0.0);

            AABB area = player.getBoundingBox().expandTowards(look.scale(3.5)).inflate(1.25);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
                if (target != player) {
                    target.hurt(player.damageSources().playerAttack(player), 9.0F);
                    target.knockback(0.65, -look.x, -look.z);
                }
            }

            player.getCooldowns().addCooldown(this, 40);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.purges_katana").withStyle(ChatFormatting.RED));
    }
}
