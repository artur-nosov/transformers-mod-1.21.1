package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModDataComponents;
import com.craft.transformers.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Handheld Energon-powered scanner that detects Transformium Ore & Energon Ore within 12 blocks.
 */
public class TransformiumDetectorItem extends Item {
    public static final int MAX_FUEL = 64;
    public static final int FUEL_PER_SHARD = 8;
    public static final int SCAN_RADIUS = 12;

    public TransformiumDetectorItem(Properties properties) {
        super(properties);
    }

    public static int getFuel(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModDataComponents.DETECTOR_FUEL.get(), 0), 0, MAX_FUEL);
    }

    public static void setFuel(ItemStack stack, int fuel) {
        stack.set(ModDataComponents.DETECTOR_FUEL.get(), Math.clamp(fuel, 0, MAX_FUEL));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        int fuel = getFuel(stack);
        if (player.isShiftKeyDown()) {
            if (fuel > 0) {
                int shards = Math.max(1, fuel / FUEL_PER_SHARD);
                setFuel(stack, 0);
                ItemStack out = new ItemStack(ModItems.ENERGON_CRYSTAL_SHARD.get(), shards);
                if (!player.getInventory().add(out)) {
                    player.drop(out, false);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 0.85F);
                player.displayClientMessage(Component.translatable("message.transformers.detector.unloaded", shards), true);
                return InteractionResultHolder.consume(stack);
            }
            return InteractionResultHolder.pass(stack);
        }

        if (fuel >= MAX_FUEL) {
            player.displayClientMessage(Component.translatable("message.transformers.detector.full", fuel, MAX_FUEL), true);
            return InteractionResultHolder.pass(stack);
        }

        if (player.isCreative() || consumeOneShard(player.getInventory())) {
            int nextFuel = Math.min(MAX_FUEL, fuel + FUEL_PER_SHARD);
            setFuel(stack, nextFuel);
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65F, 1.35F);
            player.displayClientMessage(Component.translatable("message.transformers.detector.loaded", nextFuel, MAX_FUEL), true);
            return InteractionResultHolder.consume(stack);
        }

        player.displayClientMessage(Component.translatable("message.transformers.detector.no_shard"), true);
        return InteractionResultHolder.fail(stack);
    }

    private static boolean consumeOneShard(Inventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(ModItems.ENERGON_CRYSTAL_SHARD.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held) {
            return;
        }

        int fuel = getFuel(stack);
        boolean creative = player.isCreative();
        if (fuel <= 0 && !creative) {
            if (player.tickCount % 40 == 0) {
                player.displayClientMessage(Component.translatable("message.transformers.detector.empty_bar"), true);
            }
            return;
        }

        // Drain 1 fuel every 200 ticks (~10s) of active holding in Survival
        if (!creative && player.tickCount > 0 && player.tickCount % 200 == 0) {
            fuel = Math.max(0, fuel - 1);
            setFuel(stack, fuel);
        }

        ScanResult nearest = findNearestOre(level, player.blockPosition());
        if (nearest != null) {
            double dist = Math.sqrt(nearest.distSqr);
            int period = Math.max(4, (int) (dist * 2.5));
            if (player.tickCount % period == 0) {
                float pitch = Mth.clamp(2.0F - (float) (dist / (SCAN_RADIUS + 2.0)) * 1.3F, 0.6F, 2.0F);
                level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.55F, pitch);
            }
            if (player.tickCount % 10 == 0) {
                String arrow = getDirectionArrow(player, nearest.pos);
                int meters = Math.max(1, (int) Math.round(dist));
                Component oreName = Component.translatable(nearest.isEnergon
                        ? "block.transformers.energon_ore"
                        : "block.transformers.transformium_ore");
                String fuelStr = creative ? "INF" : (fuel + "/" + MAX_FUEL);
                player.displayClientMessage(Component.translatable(
                        "message.transformers.detector.found", oreName, meters, arrow, fuelStr
                ).withStyle(nearest.isEnergon ? ChatFormatting.AQUA : ChatFormatting.GOLD), true);
            }
        } else if (player.tickCount % 20 == 0) {
            String fuelStr = creative ? "INF" : (fuel + "/" + MAX_FUEL);
            player.displayClientMessage(Component.translatable(
                    "message.transformers.detector.scanning", fuelStr
            ).withStyle(ChatFormatting.GRAY), true);
        }
    }

    @Nullable
    private static ScanResult findNearestOre(Level level, BlockPos center) {
        double bestDist = Double.MAX_VALUE;
        BlockPos bestPos = null;
        boolean bestEnergon = false;

        int minY = Math.max(level.getMinBuildHeight(), center.getY() - SCAN_RADIUS);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + SCAN_RADIUS);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                if (dx * dx + dz * dz > SCAN_RADIUS * SCAN_RADIUS) continue;
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(center.getX() + dx, y, center.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    boolean isTrans = state.is(ModBlocks.TRANSFORMIUM_ORE.get());
                    boolean isEnergon = state.is(ModBlocks.ENERGON_ORE.get());
                    if (isTrans || isEnergon) {
                        double dy = y - center.getY();
                        double d2 = dx * dx + dy * dy + dz * dz;
                        if (d2 < bestDist) {
                            bestDist = d2;
                            bestPos = cursor.immutable();
                            bestEnergon = isEnergon;
                        }
                    }
                }
            }
        }
        return bestPos == null ? null : new ScanResult(bestPos, bestDist, bestEnergon);
    }

    private static String getDirectionArrow(Player player, BlockPos target) {
        double dx = (target.getX() + 0.5) - player.getX();
        double dz = (target.getZ() + 0.5) - player.getZ();
        double dy = (target.getY() + 0.5) - (player.getY() + 1.0);
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 1.5) {
            return dy >= 0 ? "▲" : "▼";
        }
        double targetAngle = Math.toDegrees(Math.atan2(-dx, dz));
        float rel = Mth.wrapDegrees((float) (targetAngle - player.getYRot()));
        String dir;
        if (rel >= -45 && rel <= 45) dir = "↑";
        else if (rel > 45 && rel < 135) dir = "→";
        else if (rel < -45 && rel > -135) dir = "←";
        else dir = "↓";

        if (dy > 2.5) return dir + "▲";
        if (dy < -2.5) return dir + "▼";
        return dir;
    }

    private record ScanResult(BlockPos pos, double distSqr, boolean isEnergon) {}

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getFuel(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getFuel(stack) / MAX_FUEL);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x00D8FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.transformers.detector.fuel", getFuel(stack), MAX_FUEL)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.transformers.detector.hint_load")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.transformers.detector.hint_unload")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
