package com.craft.transformers.transformer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Subwoofer's Bass Blaster: fires an explosive sonic wave cone knocking back & damaging enemies.
 */
public class BassBlasterItem extends Item {
    public BassBlasterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        Vec3 look = player.getLookAngle().normalize();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.85F, 1.35F);

        if (!level.isClientSide) {
            Vec3 origin = player.getEyePosition().add(0, -0.15, 0);
            for (int i = 0; i < 3; i++) {
                BassChargeEntity wave = new BassChargeEntity(level, player);
                wave.setPos(origin.x + look.x * (0.8 + i * 0.45), origin.y + look.y * (0.8 + i * 0.45), origin.z + look.z * (0.8 + i * 0.45));
                wave.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.9F + i * 0.2F, 0.25F);
                level.addFreshEntity(wave);
            }

            player.getCooldowns().addCooldown(this, 24);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.bass_blaster").withStyle(ChatFormatting.YELLOW));
    }
}
