package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class GroundBridgeRemoteItem extends Item {
    public GroundBridgeRemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos clicked = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        BlockState state = level.getBlockState(clicked);
        boolean unbound = stack.get(ModDataComponents.STORED_TARGET.get()) == null;

        if (state.getBlock() instanceof GroundBridgeControlPanelBlock && (player.isShiftKeyDown() || unbound)) {
            BlockPos masterPos = GroundBridgeControlPanelBlock.getMasterPos(state, clicked);
            if (!level.isClientSide && level.getBlockEntity(masterPos) instanceof GroundBridgeControlPanelBlockEntity) {
                bindToPanel(stack, level, player, masterPos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if ((state.getBlock() instanceof GroundBridgeFrameBlock || state.getBlock() instanceof GroundBridgeTeleporterBlock)
                && (player.isShiftKeyDown() || unbound)) {
            if (!level.isClientSide) {
                BlockPos nearestPanel = findNearestPanel(level, clicked);
                if (nearestPanel != null) {
                    bindToPanel(stack, level, player, nearestPanel);
                } else {
                    player.displayClientMessage(Component.translatable("remote.bind.no_panel").withStyle(ChatFormatting.RED), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    private static void bindToPanel(ItemStack stack, Level level, Player player, BlockPos masterPos) {
        stack.set(ModDataComponents.STORED_TARGET.get(), GlobalPos.of(level.dimension(), masterPos));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.3F);
        player.displayClientMessage(Component.translatable(
                "remote.bind.success",
                masterPos.getX(), masterPos.getY(), masterPos.getZ()
        ).withStyle(ChatFormatting.AQUA), true);
    }

    private static BlockPos findNearestPanel(Level level, BlockPos origin) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-16, -8, -16), origin.offset(16, 8, 16))) {
            if (level.getBlockEntity(pos) instanceof GroundBridgeControlPanelBlockEntity) {
                double d = pos.distSqr(origin);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        GlobalPos bound = stack.get(ModDataComponents.STORED_TARGET.get());
        if (bound == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("remote.tooltip.unbound").withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            ServerLevel panelLevel = serverLevel.getServer().getLevel(bound.dimension());
            if (panelLevel != null) {
                // Ensure the bound panel's chunk is loaded when connecting remotely
                panelLevel.getChunkAt(bound.pos());
                BlockEntity be = panelLevel.getBlockEntity(bound.pos());
                if (be instanceof GroundBridgeControlPanelBlockEntity panel) {
                    if (player.isShiftKeyDown()) {
                        // "Ratchet, request a Ground Bridge!" -> opens return portal 4 blocks in front of player!
                        Direction facing = player.getDirection();
                        BlockPos summonPos = player.blockPosition().relative(facing, 4);
                        boolean ok = panel.summonBridgeTo(serverLevel, summonPos, facing.getOpposite());
                        if (ok) {
                            player.displayClientMessage(Component.translatable("remote.summon.success").withStyle(ChatFormatting.GREEN), true);
                        } else {
                            player.displayClientMessage(Component.translatable(panel.getActiveError().getTranslationKey(), 24).withStyle(ChatFormatting.RED), true);
                        }
                    } else {
                        panel.openMenuFor(serverPlayer);
                    }
                    return InteractionResultHolder.consume(stack);
                }
            }
            player.displayClientMessage(Component.translatable("remote.connect.fail").withStyle(ChatFormatting.RED), true);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        GlobalPos bound = stack.get(ModDataComponents.STORED_TARGET.get());
        if (bound != null) {
            tooltipComponents.add(Component.translatable(
                    "remote.tooltip.bound",
                    bound.dimension().location().getPath(),
                    bound.pos().getX(), bound.pos().getY(), bound.pos().getZ()
            ).withStyle(ChatFormatting.AQUA));
            tooltipComponents.add(Component.translatable("remote.tooltip.hint").withStyle(ChatFormatting.GRAY));
        } else {
            tooltipComponents.add(Component.translatable("remote.tooltip.unbound").withStyle(ChatFormatting.GRAY));
        }
    }
}
