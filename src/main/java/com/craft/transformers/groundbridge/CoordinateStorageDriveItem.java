package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class CoordinateStorageDriveItem extends Item {
    public CoordinateStorageDriveItem(Properties properties) {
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

        if (player.isShiftKeyDown()) {
            GlobalPos toStore;
            if (state.getBlock() instanceof GroundBridgeControlPanelBlock) {
                BlockPos master = GroundBridgeControlPanelBlock.getMasterPos(state, clicked);
                BlockEntity be = level.getBlockEntity(master);
                if (be instanceof GroundBridgeControlPanelBlockEntity panel) {
                    toStore = GlobalPos.of(panel.getDestDimension(), panel.getTargetPos());
                } else {
                    toStore = GlobalPos.of(level.dimension(), clicked.above());
                }
            } else {
                toStore = GlobalPos.of(level.dimension(), clicked.above());
            }

            if (!level.isClientSide) {
                stack.set(ModDataComponents.STORED_TARGET.get(), toStore);
                player.displayClientMessage(Component.translatable(
                        "csd.save.success",
                        toStore.dimension().location().getPath(),
                        toStore.pos().getX(), toStore.pos().getY(), toStore.pos().getZ()
                ).withStyle(ChatFormatting.GREEN), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        GlobalPos stored = stack.get(ModDataComponents.STORED_TARGET.get());
        if (stored != null) {
            tooltipComponents.add(Component.translatable(
                    "csd.tooltip.coords",
                    stored.dimension().location().getPath(),
                    stored.pos().getX(), stored.pos().getY(), stored.pos().getZ()
            ).withStyle(ChatFormatting.GREEN));
        } else {
            tooltipComponents.add(Component.translatable("csd.tooltip.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
