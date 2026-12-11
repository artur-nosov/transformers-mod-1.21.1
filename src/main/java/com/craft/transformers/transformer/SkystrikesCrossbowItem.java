package com.craft.transformers.transformer;

import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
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
 * Skystrike's Energon Crossbow: fires focused blue-cyan Energon laser bolts.
 */
public class SkystrikesCrossbowItem extends Item {
    public SkystrikesCrossbowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            boolean blueMode = !isBlueMode(stack);
            stack.set(ModDataComponents.CROSSBOW_BLUE_MODE.get(), blueMode);
            if (!level.isClientSide) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.75F, blueMode ? 1.35F : 0.9F);
                player.displayClientMessage(Component.translatable(
                        blueMode ? "message.transformers.crossbow.mode_blue" : "message.transformers.crossbow.mode_red"
                ), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!player.getAbilities().instabuild && !consumeShard(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.transformers.weapon.no_energon_shard"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide) {
            boolean blueMode = isBlueMode(stack);
            Vec3 look = player.getLookAngle();
            if (blueMode) {
                EnergonLaserEntity bolt = new EnergonLaserEntity(level, player, 11.0F, 0x00C8FF, true);
                bolt.setPos(player.getX() + look.x * 0.9, player.getEyeY() - 0.1 + look.y * 0.9, player.getZ() + look.z * 0.9);
                bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.8F, 0.1F);
                level.addFreshEntity(bolt);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.9F, 1.35F);
            } else {
                for (float yawOffset : new float[]{-8.0F, 0.0F, 8.0F}) {
                    EnergonLaserEntity bolt = new EnergonLaserEntity(level, player, 7.5F, 0xFF3322, false);
                    bolt.setPos(player.getX() + look.x * 0.9, player.getEyeY() - 0.1 + look.y * 0.9, player.getZ() + look.z * 0.9);
                    bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0F, 3.2F, 0.5F);
                    level.addFreshEntity(bolt);
                }
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, 1.25F);
            }

            player.getCooldowns().addCooldown(this, blueMode ? 10 : 14);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static boolean isBlueMode(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CROSSBOW_BLUE_MODE.get(), true);
    }

    static boolean consumeShard(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.ENERGON_CRYSTAL_SHARD.get()) || s.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.skystrikes_crossbow").withStyle(ChatFormatting.AQUA));
    }
}
