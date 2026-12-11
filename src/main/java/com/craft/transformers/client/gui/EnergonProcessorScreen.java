package com.craft.transformers.client.gui;

import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.energy.EnergonProcessorBlockEntity;
import com.craft.transformers.energy.EnergonProcessorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class EnergonProcessorScreen extends AbstractContainerScreen<EnergonProcessorMenu> {
    public EnergonProcessorScreen(EnergonProcessorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE161B22);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF2FA8CC);
        g.fill(x + 6, y + 14, x + imageWidth - 6, y + 74, 0xAA0C1016);

        // Slot borders
        drawSlot(g, x + 23, y + 16, 0xFF0099FF); // Crystal
        drawSlot(g, x + 23, y + 52, 0xFFFF7722); // Fuel
        drawSlot(g, x + 133, y + 34, 0xFF5FEEEE); // Canister
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF3A424D);
        }
        for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 141, 0xFF3A424D);

        // Power flame bar between crystal & fuel
        g.fill(x + 25, y + 37, x + 39, y + 48, 0xFF10141A);
        if (menu.getPowerTime() > 0) {
            int h = Math.clamp(menu.getPowerTime() * 11 / menu.getMaxPowerTime(), 1, 11);
            g.fill(x + 25, y + 48 - h, x + 39, y + 48, 0xFFFF8822);
        }

        // Extraction progress bar (Crystal -> Tank)
        g.fill(x + 46, y + 38, x + 72, y + 46, 0xFF10141A);
        int burnW = Math.clamp(menu.getBurnTime() * 26 / EnergonProcessorBlockEntity.MAX_PROCESS_TIME, 0, 26);
        if (burnW > 0) g.fill(x + 46, y + 38, x + 46 + burnW, y + 46, 0xFF00C8FF);

        // Central glowing Liquid Energon Tank (x+78..102, y+18..68)
        g.fill(x + 78, y + 18, x + 102, y + 68, 0xFF0A0E14);
        g.renderOutline(x + 78, y + 18, 24, 50, 0xFF5FEEEE);
        int totalMb = menu.getTotalMb();
        if (totalMb > 0) {
            int fillH = Math.clamp(totalMb * 46 / EnergonProcessorBlockEntity.TANK_CAPACITY, 1, 46);
            int rgb = new EnergonFluidData(menu.getBlueMb(), menu.getRedMb(), EnergonProcessorBlockEntity.TANK_CAPACITY).getBlendedRgb();
            g.fill(x + 80, y + 66 - fillH, x + 100, y + 66, 0xDD000000 | rgb);
        }

        // Canister fill progress bar (Tank -> Canister)
        g.fill(x + 106, y + 38, x + 128, y + 46, 0xFF10141A);
        int fillW = Math.clamp(menu.getFillTime() * 22 / EnergonProcessorBlockEntity.MAX_FILL_TIME, 0, 22);
        if (fillW > 0) g.fill(x + 106, y + 38, x + 106 + fillW, y + 46, 0xFF5FEEEE);
    }

    private static void drawSlot(GuiGraphics g, int sx, int sy, int color) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C1016);
        g.renderOutline(sx, sy, 18, 18, color);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 4, 0x5FEEEE, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, 73, 0x99AAB5, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + 78 && mouseX < leftPos + 102 && mouseY >= topPos + 18 && mouseY < topPos + 68) {
            g.renderTooltip(this.font, Component.literal(
                    menu.getTotalMb() + " / " + EnergonProcessorBlockEntity.TANK_CAPACITY + " mB Energon"
            ), mouseX, mouseY);
        }
        this.renderTooltip(g, mouseX, mouseY);
    }
}
