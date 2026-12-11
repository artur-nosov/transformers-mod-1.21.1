package com.craft.transformers.gestalt;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.CloudtrapController;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.transformer.TransformerArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Handles Omega Primus Gestalt transformation (~7.5-8 blocks tall),
 * native 1.21.1 attribute scaling, headroom/suit/energy validation, and survival EmB upkeep.
 */
public final class GestaltController {
    public static final double TARGET_SCALE_BONUS = 2.8D;

    private static final ResourceLocation MOD_SCALE = id("gestalt_scale");
    private static final ResourceLocation MOD_STEP = id("gestalt_step_height");
    private static final ResourceLocation MOD_ENTITY_REACH = id("gestalt_entity_reach");
    private static final ResourceLocation MOD_BLOCK_REACH = id("gestalt_block_reach");
    private static final ResourceLocation MOD_SAFE_FALL = id("gestalt_safe_fall");
    private static final ResourceLocation MOD_KNOCKBACK_RES = id("gestalt_knockback_res");
    private static final ResourceLocation MOD_ATTACK_DAMAGE = id("gestalt_attack_damage");
    private static final ResourceLocation MOD_JUMP_STRENGTH = id("gestalt_jump_strength");

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, path);
    }

    public static void tryToggleGestalt(ServerPlayer player) {
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        if (data.isGestaltMode()) {
            deactivateGestalt(player, data, "message.transformers.gestalt.separated");
            return;
        }

        if (TransformerArmorItem.getFullSetType(player) == null) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.need_suit").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        boolean hasEnigma = hasItemType(player, EnigmaOfCombinationItem.class);
        boolean hasCore = hasItemType(player, GestaltCoreItem.class);
        if (!hasEnigma && !hasCore && !player.getAbilities().instabuild) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.need_item").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        if (!hasHeadroom(player.serverLevel(), player.blockPosition())) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.no_space").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        boolean columnPowered = data.isOvercharged() && data.getOverchargeSource() == TFPlayerData.OVERCHARGE_COLUMN;
        if (!player.getAbilities().instabuild && !columnPowered && getTotalCanisterEnergy(player) < 100) {
            player.displayClientMessage(
                    Component.translatable("message.transformers.gestalt.need_energy").withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }

        int source = hasEnigma ? TFPlayerData.GESTALT_MOB_MERGE : TFPlayerData.GESTALT_CORE;

        data.setVehicleMode(false);
        data.setStealthForce(false);
        data.setJetpacking(false);
        data.setTransformTicks(0);
        data.setForwardKmph(0.0);
        data.setGestaltMode(true);
        data.setGestaltSource(source);

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.75F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9F, 0.55F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.1F, 0.7F);

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.5, player.getZ(), 45, 1.2, 1.8, 1.2, 0.25);
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.0, 1.0, 1.0, 0.12);

        player.displayClientMessage(
                Component.translatable("message.transformers.gestalt.combined").withStyle(ChatFormatting.GOLD),
                true
        );
        CloudtrapController.syncIfServer(player, data);
    }

    public static void deactivateGestalt(ServerPlayer player, TFPlayerData data, String messageKey) {
        data.setGestaltMode(false);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 0.85F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 2.0, player.getZ(), 32, 1.0, 1.8, 1.0, 0.18);
        if (messageKey != null) {
            ChatFormatting color = "message.transformers.gestalt.out_of_energy".equals(messageKey)
                    ? ChatFormatting.RED
                    : ChatFormatting.AQUA;
            player.displayClientMessage(Component.translatable(messageKey).withStyle(color), true);
        }
        CloudtrapController.syncIfServer(player, data);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) return;
        TFPlayerData data = serverPlayer.getData(ModAttachments.PLAYER_DATA);

        if (data.isGestaltMode() && TransformerArmorItem.getFullSetType(serverPlayer) == null) {
            data.setGestaltMode(false);
            data.setGestaltTicks(0);
            data.setGestaltSource(TFPlayerData.GESTALT_NONE);
            removeGestaltModifiers(serverPlayer);
            CloudtrapController.syncIfServer(serverPlayer, data);
            return;
        }

        float progress = data.getGestaltProgress(1.0F);
        if (progress > 0.001F) {
            applyTransient(serverPlayer, Attributes.SCALE, MOD_SCALE, progress * TARGET_SCALE_BONUS);
            if (data.getGestaltTicks() >= 6) {
                applyTransient(serverPlayer, Attributes.STEP_HEIGHT, MOD_STEP, 2.0D);
                applyTransient(serverPlayer, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH, 4.5D);
                applyTransient(serverPlayer, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH, 4.0D);
                applyTransient(serverPlayer, Attributes.SAFE_FALL_DISTANCE, MOD_SAFE_FALL, 18.0D);
                applyTransient(serverPlayer, Attributes.KNOCKBACK_RESISTANCE, MOD_KNOCKBACK_RES, 1.0D);
                applyTransient(serverPlayer, Attributes.ATTACK_DAMAGE, MOD_ATTACK_DAMAGE, 8.0D);
                applyTransient(serverPlayer, Attributes.JUMP_STRENGTH, MOD_JUMP_STRENGTH, 0.25D);
            } else {
                removeCombatModifiers(serverPlayer);
            }
        } else {
            removeGestaltModifiers(serverPlayer);
        }

        if (data.isGestaltMode() && !serverPlayer.getAbilities().instabuild && serverPlayer.tickCount % 20 == 0) {
            boolean columnPowered = data.isOvercharged() && data.getOverchargeSource() == TFPlayerData.OVERCHARGE_COLUMN;
            if (!columnPowered && !drainEnergon(serverPlayer, 25)) {
                deactivateGestalt(serverPlayer, data, "message.transformers.gestalt.out_of_energy");
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            TFPlayerData data = sp.getData(ModAttachments.PLAYER_DATA);
            if (data.isGestaltMode() || data.getGestaltTicks() > 0) {
                data.setGestaltMode(false);
                data.setGestaltTicks(0);
                data.setGestaltSource(TFPlayerData.GESTALT_NONE);
                removeGestaltModifiers(sp);
                CloudtrapController.syncIfServer(sp, data);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            TFPlayerData data = sp.getData(ModAttachments.PLAYER_DATA);
            if (data.isGestaltMode() || data.getGestaltTicks() > 0) {
                data.setGestaltMode(false);
                data.setGestaltTicks(0);
                data.setGestaltSource(TFPlayerData.GESTALT_NONE);
                removeGestaltModifiers(sp);
            }
        }
    }

    private static boolean hasHeadroom(ServerLevel level, BlockPos base) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 2; dy <= 7; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean hasItemType(ServerPlayer player, Class<?> itemClass) {
        for (ItemStack s : player.getInventory().items) {
            if (itemClass.isInstance(s.getItem())) return true;
        }
        return itemClass.isInstance(player.getOffhandItem().getItem());
    }

    private static int getTotalCanisterEnergy(ServerPlayer player) {
        int total = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof PowerCanisterItem) {
                total += PowerCanisterItem.getStored(s);
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof PowerCanisterItem) {
            total += PowerCanisterItem.getStored(offhand);
        }
        return total;
    }

    private static boolean drainEnergon(ServerPlayer player, int amount) {
        if (getTotalCanisterEnergy(player) <= 0) return false;
        int remaining = amount;
        for (ItemStack s : player.getInventory().items) {
            if (remaining <= 0) break;
            if (s.getItem() instanceof PowerCanisterItem) {
                int stored = PowerCanisterItem.getStored(s);
                if (stored > 0) {
                    int take = Math.min(remaining, stored);
                    PowerCanisterItem.setStored(s, stored - take);
                    remaining -= take;
                }
            }
        }
        if (remaining > 0) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof PowerCanisterItem) {
                int stored = PowerCanisterItem.getStored(offhand);
                if (stored > 0) {
                    int take = Math.min(remaining, stored);
                    PowerCanisterItem.setStored(offhand, stored - take);
                    remaining -= take;
                }
            }
        }
        return remaining < amount;
    }

    private static void applyTransient(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id, double amount) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null) {
            inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeModifier(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null && inst.hasModifier(id)) {
            inst.removeModifier(id);
        }
    }

    private static void removeCombatModifiers(ServerPlayer player) {
        removeModifier(player, Attributes.STEP_HEIGHT, MOD_STEP);
        removeModifier(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH);
        removeModifier(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH);
        removeModifier(player, Attributes.SAFE_FALL_DISTANCE, MOD_SAFE_FALL);
        removeModifier(player, Attributes.KNOCKBACK_RESISTANCE, MOD_KNOCKBACK_RES);
        removeModifier(player, Attributes.ATTACK_DAMAGE, MOD_ATTACK_DAMAGE);
        removeModifier(player, Attributes.JUMP_STRENGTH, MOD_JUMP_STRENGTH);
    }

    public static void removeGestaltModifiers(ServerPlayer player) {
        removeModifier(player, Attributes.SCALE, MOD_SCALE);
        removeCombatModifiers(player);
    }

    private GestaltController() {}
}
