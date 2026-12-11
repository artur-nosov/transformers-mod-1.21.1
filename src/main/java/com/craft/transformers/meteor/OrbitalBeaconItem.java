package com.craft.transformers.meteor;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Craftable transponder that calls a Cybertronian Protoform Pod down to an open-sky target point.
 */
public class OrbitalBeaconItem extends Item {
    public OrbitalBeaconItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        return triggerBeacon(context.getLevel(), player, context.getItemInHand(), context.getClickedPos());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(36.0));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        BlockPos targetPos;
        if (hit.getType() == HitResult.Type.BLOCK) {
            targetPos = hit.getBlockPos();
        } else {
            Vec3 ahead = player.position().add(player.getLookAngle().multiply(16.0, 0.0, 16.0));
            int bx = (int) Math.floor(ahead.x);
            int bz = (int) Math.floor(ahead.z);
            int by = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            targetPos = new BlockPos(bx, by, bz);
        }

        InteractionResult res = triggerBeacon(level, player, stack, targetPos);
        if (res == InteractionResult.FAIL) {
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private InteractionResult triggerBeacon(Level level, Player player, ItemStack stack, BlockPos targetPos) {
        if (!level.canSeeSky(targetPos.above())) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("message.transformers.beacon.need_sky").withStyle(ChatFormatting.RED),
                        true
                );
            }
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel) {
            double bx = targetPos.getX() + 0.5;
            double bz = targetPos.getZ() + 0.5;
            for (int dy = 1; dy <= 24; dy++) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, bx, targetPos.getY() + dy, bz, 2, 0.12, 0.25, 0.12, 0.01);
                if (dy % 2 == 0) {
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, bx, targetPos.getY() + dy, bz, 3, 0.2, 0.2, 0.2, 0.04);
                }
            }
            serverLevel.playSound(null, targetPos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.25F);
            ProtoformPodEntity.spawnPodToward(serverLevel, targetPos, true);
            player.displayClientMessage(
                    Component.translatable("message.transformers.beacon.locked",
                            targetPos.getX(), targetPos.getY(), targetPos.getZ()).withStyle(ChatFormatting.AQUA),
                    true
            );
            player.getCooldowns().addCooldown(this, 60);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.orbital_beacon").withStyle(ChatFormatting.AQUA));
    }
}
