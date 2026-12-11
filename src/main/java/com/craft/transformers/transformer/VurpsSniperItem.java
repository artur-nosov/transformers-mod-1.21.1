package com.craft.transformers.transformer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Vurp's Sniper Rifle: piercing long-range Energon sniper with crouch scope + night vision.
 */
public class VurpsSniperItem extends Item {
    public VurpsSniperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!player.getAbilities().instabuild && !SkystrikesCrossbowItem.consumeShard(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.transformers.weapon.no_energon_shard"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle();
            EnergonLaserEntity shot = new EnergonLaserEntity(level, player, 16.0F, 0x38F5FF, true);
            shot.setPos(player.getX() + look.x * 1.1, player.getEyeY() - 0.08 + look.y * 1.1, player.getZ() + look.z * 1.1);
            shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 5.0F, 0.05F);
            level.addFreshEntity(shot);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.9F, 1.7F);
            player.getCooldowns().addCooldown(this, 20);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof Player player && isSelected && player.isCrouching()) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, true, false, false));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.vurps_sniper").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.transformers.vurps_sniper.scope").withStyle(ChatFormatting.GRAY));
    }
}
