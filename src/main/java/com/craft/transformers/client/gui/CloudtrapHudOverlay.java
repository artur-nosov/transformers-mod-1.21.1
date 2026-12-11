package com.craft.transformers.client.gui;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.cloudtrap.TFPlayerData;
import com.craft.transformers.energy.PowerCanisterItem;
import com.craft.transformers.registry.ModAttachments;
import com.craft.transformers.registry.ModItems;
import com.craft.transformers.transformer.TransformerArmorItem;
import com.craft.transformers.transformer.TransformerType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Top-left sliding Transformers HUD overlay supporting all 5 Transformers.
 */
public final class CloudtrapHudOverlay implements LayeredDraw.Layer {
    public static final CloudtrapHudOverlay INSTANCE = new CloudtrapHudOverlay();
    private static final ResourceLocation SNIPER_SCOPE_TEX =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/misc/sniper_scope.png");
    private ItemStack missileIcon;
    private ItemStack shellIcon;
    private ItemStack shardIcon;

    private ItemStack getAmmoIcon(TransformerType type) {
        return switch (type.getWeaponKind()) {
            case TANK_SHELL -> shellIcon != null ? shellIcon : (shellIcon = new ItemStack(ModItems.TANK_SHELL.get()));
            case ENERGON_LASER -> shardIcon != null ? shardIcon : (shardIcon = new ItemStack(ModItems.ENERGON_CRYSTAL_SHARD.get()));
            case MISSILE -> missileIcon != null ? missileIcon : (missileIcon = new ItemStack(ModItems.MISSILE.get()));
        };
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;

        // Vurp's Sniper Scope Overlay (first-person while crouching)
        if (player.getMainHandItem().is(ModItems.VURPS_SNIPER.get())
                && player.isCrouching()
                && mc.options.getCameraType().isFirstPerson()) {
            int sw = g.guiWidth();
            int sh = g.guiHeight();
            RenderSystem.enableBlend();
            g.blit(SNIPER_SCOPE_TEX, 0, 0, 0, 0, sw, sh, sw, sh);
            RenderSystem.disableBlend();
        }

        TransformerType type = TransformerArmorItem.getFullSetType(player);
        if (type == null) return;

        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        TFPlayerData data = player.getData(ModAttachments.PLAYER_DATA);
        float progress = data.getTransformProgress(partialTick);
        boolean overcharged = data.isOvercharged();
        boolean inGestalt = data.isGestaltMode() || data.getGestaltTicks() > 0;
        Font font = mc.font;

        if (inGestalt) {
            int gx = 6;
            int gy = 6;
            int gw = 178;
            int gh = 42;
            int borderColor = ((player.tickCount / 10) % 2 == 0) ? 0xFFFFC838 : 0xFFE04828;
            g.fill(gx, gy, gx + gw, gy + gh, 0xAA10141C);
            g.renderOutline(gx, gy, gw, gh, borderColor);

            String titleStr = Component.translatable("hud.transformers.omega_primus").getString();
            g.drawString(font, titleStr, gx + 5, gy + 4, 0xFFE055, true);

            String badgeStr;
            int badgeColor;
            if (data.getGestaltSource() == TFPlayerData.GESTALT_MOB_MERGE) {
                badgeStr = Component.translatable("hud.transformers.gestalt.mob_merge", data.getMergedMobCount()).getString();
                badgeColor = 0x44FF77;
            } else {
                badgeStr = Component.translatable("hud.transformers.gestalt.core").getString();
                badgeColor = 0x5FEEEE;
            }
            int badgeW = font.width(badgeStr);
            g.drawString(font, badgeStr, gx + gw - badgeW - 5, gy + 4, badgeColor, true);

            String powerStr;
            int powerColor;
            if (data.getMergedMobCount() >= 4) {
                powerStr = Component.translatable("hud.transformers.gestalt.free").getString();
                powerColor = 0x44FF77;
            } else if (overcharged && data.getOverchargeSource() == TFPlayerData.OVERCHARGE_COLUMN) {
                powerStr = Component.translatable("hud.transformers.overcharge.column").getString();
                powerColor = 0x5FEEEE;
            } else {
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
                powerStr = "EmB: " + (total >= 1000 ? String.format("%.1fk", total / 1000.0F) : total);
                powerColor = total >= 100 ? 0x5FEEEE : 0xFF6655;
            }
            g.drawString(font, powerStr, gx + 5, gy + 16, powerColor, true);

            String controlsStr = Component.translatable("hud.transformers.gestalt.controls").getString();
            g.drawString(font, controlsStr, gx + 5, gy + 28, 0xA8B8C8, true);
        } else if (progress > 0.01F) {
            int slideOffset = Math.round((1.0F - progress) * 215.0F);
            int x = 6 - slideOffset;

            float nitro = data.getInterpolatedNitro(partialTick);
            double kmph = data.getInterpolatedKmph(partialTick);

            // Nitro Bar (Top)
            g.fill(x, 4, x + 202, 16, 0x66000000);
            int nitroW = Math.round(nitro * 200.0F);
            if (nitroW > 0) {
                g.fill(x + 1, 5, x + 1 + nitroW, 15, overcharged ? 0xCC33FFFF : 0x9900E5FF);
            }
            if (overcharged) {
                g.renderOutline(x, 4, 202, 12, 0xCC00E5FF);
            }
            String nitroLabel = Component.translatable("stats.transformers.nitro").getString();
            g.drawCenteredString(font, nitroLabel, x + 101, 6, 0xFFFFFF);

            // Speed Bar (Middle)
            g.fill(x, 18, x + 202, 30, 0x66000000);
            double maxKmph = Math.max(1.0, type.getNitroKmph());
            int speedW = (int) Math.min(200, Math.round((kmph / maxKmph) * 200.0));
            if (speedW > 0) {
                g.fill(x + 1, 19, x + 1 + speedW, 29, 0x99FF3333);
            }
            String speedLabel = (int) Math.round(kmph) + " km/h";
            g.drawCenteredString(font, speedLabel, x + 101, 20, 0xFFFFFF);

            // Shots Left + Ammo icon (Bottom)
            int yShots = 34;
            g.fill(x, yShots, x + 16, yShots + 16, 0x55000000);
            g.renderItem(getAmmoIcon(type), x, yShots);

            int shotsLeft = data.getShotsLeft();
            int textColor = shotsLeft > 0 ? 0xFFFFFF : 0xFF5555;
            String shotsText = Component.translatable("stats.transformers.shots_left").getString() + ": " + shotsLeft;
            g.drawString(font, shotsText, x + 20, yShots + 4, textColor, true);

            // Reload bar
            int cd = data.getShootCooldown();
            if (cd > 0) {
                int barW = Math.max(0, 50 - cd * 2);
                g.fill(x + 110, yShots + 2, x + 162, yShots + 14, 0x55000000);
                g.fill(x + 111, yShots + 3, x + 111 + barW, yShots + 13, overcharged ? 0xAA00E5FF : 0x88FF4444);
            }

            if (type.hasStealthForce() && data.isStealthForce()) {
                int bx = x + 6;
                int by = yShots + 20;
                g.fill(bx, by, bx + 104, by + 13, 0x77000000);
                g.renderOutline(bx, by, 104, 13, 0xFF00E5FF);
                g.drawCenteredString(font, "STEALTH FORCE", bx + 52, by + 2, 0x5FEEEE);
            }
        } else if (data.isJetpacking() && type.hasJetpack()) {
            g.fill(6, 6, 118, 20, 0x66000000);
            g.renderOutline(6, 6, 112, 14, 0xAAFF8822);
            g.drawString(font, "JETPACK ACTIVE", 14, 9, 0xFFCC44, true);
        }

        // Bottom-left Overcharge status bar (above Ultimate bar)
        if (overcharged) {
            int ox = 6;
            int oy = g.guiHeight() - 44;
            int ow = 148;
            int oh = 16;
            int borderColor = ((player.tickCount / 10) % 2 == 0) ? 0xFF00E5FF : 0xFF5FEEEE;
            g.fill(ox, oy, ox + ow, oy + oh, 0x88081822);
            g.renderOutline(ox, oy, ow, oh, borderColor);

            String ocLabel = Component.translatable("hud.transformers.overcharge").getString();
            g.drawString(font, ">> " + ocLabel, ox + 5, oy + 4, 0x5FEEEE, true);

            String srcStr;
            if (data.getOverchargeSource() == TFPlayerData.OVERCHARGE_COLUMN) {
                srcStr = Component.translatable("hud.transformers.overcharge.column").getString();
            } else {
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
                srcStr = total >= 1000 ? String.format("%.1fk EmB", total / 1000.0F) : total + " EmB";
            }
            int srcW = font.width(srcStr);
            g.drawString(font, srcStr, ox + ow - srcW - 5, oy + 4, 0x5FEEEE, true);
        }

        // Bottom-left Ultimate Ability status & cooldown bar [R]
        int ax = 6;
        int ay = g.guiHeight() - 24;
        int aw = 148;
        int ah = 18;
        int abCd = data.getAbilityCooldown();
        int abMax = Math.max(1, data.getAbilityMaxCooldown());
        boolean ready = abCd <= 0;
        g.fill(ax, ay, ax + aw, ay + ah, 0x880D1218);
        if (ready) {
            g.fill(ax + 1, ay + 1, ax + aw - 1, ay + ah - 1, inGestalt ? 0x44FFAA22 : 0x4400E5FF);
        } else {
            float ratio = Math.clamp(1.0F - (float) abCd / abMax, 0.0F, 1.0F);
            int fillW = Math.round((aw - 2) * ratio);
            if (fillW > 0) {
                g.fill(ax + 1, ay + 1, ax + 1 + fillW, ay + ah - 1, inGestalt ? 0x66CC7722 : 0x662FA8CC);
            }
        }
        g.renderOutline(ax, ay, aw, ah, ready ? (inGestalt ? 0xFFFFCC33 : 0xFF5FEEEE) : 0xFF3E4C5E);

        String abName = Component.translatable(
                inGestalt ? "ability.transformers.omega_primus" : "ability.transformers." + type.getId()
        ).getString();
        String statusStr = ready
                ? Component.translatable("hud.transformers.ready").getString()
                : String.format("%.1fs", abCd / 20.0F);
        g.drawString(font, "[R] " + abName, ax + 5, ay + 5, ready ? 0xFFFFFF : 0xB0C0D0, true);
        int stW = font.width(statusStr);
        g.drawString(font, statusStr, ax + aw - stW - 5, ay + 5, ready ? (inGestalt ? 0xFFFFCC33 : 0x5FEEEE) : 0xFFAA44, true);
    }
}
