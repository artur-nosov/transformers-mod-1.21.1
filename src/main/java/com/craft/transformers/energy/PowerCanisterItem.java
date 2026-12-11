package com.craft.transformers.energy;

import com.craft.transformers.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/**
 * Portable Energon (EmB) battery cell in 4 tiers (Iron 4k, Gold 8k, Diamond 16k, Emerald 32k).
 */
public class PowerCanisterItem extends Item {
    private final int capacity;

    public PowerCanisterItem(int capacity, Properties properties) {
        super(properties);
        this.capacity = capacity;
    }

    public int getCapacity() {
        return capacity;
    }

    public static int getStored(ItemStack stack) {
        if (stack.getItem() instanceof PowerCanisterItem item) {
            return Math.clamp(stack.getOrDefault(ModDataComponents.STORED_ENERGON.get(), 0), 0, item.capacity);
        }
        return 0;
    }

    public static void setStored(ItemStack stack, int amount) {
        if (stack.getItem() instanceof PowerCanisterItem item) {
            stack.set(ModDataComponents.STORED_ENERGON.get(), Math.clamp(amount, 0, item.capacity));
        }
    }

    public ItemStack createFullStack() {
        ItemStack stack = new ItemStack(this);
        setStored(stack, capacity);
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        BlockEntity be = level.getBlockEntity(pos);

        if (be instanceof IEnergonReceiver receiver && player != null) {
            if (!level.isClientSide) {
                int stored = getStored(stack);
                if (player.isShiftKeyDown() && be instanceof EnergyColumnBlockEntity column) {
                    int drawn = column.extractEnergon(Math.min(2000, capacity - stored));
                    if (drawn > 0) {
                        setStored(stack, stored + drawn);
                        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.3F);
                    }
                } else if (!player.isShiftKeyDown() && stored > 0 && receiver.canReceiveEnergon()) {
                    int sent = receiver.receiveEnergon(Math.min(2000, stored), false);
                    if (sent > 0) {
                        setStored(stack, stored - sent);
                        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 0.9F);
                    }
                }
                player.displayClientMessage(Component.translatable("message.transformers.power_canister_status",
                        getStored(stack), capacity), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(context);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStored(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getStored(stack) / Math.max(1, capacity));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x00E5FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.power_canister.stored", getStored(stack), capacity)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.transformers.power_canister.hint")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.transformers.power_canister.overcharge_hint")
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
