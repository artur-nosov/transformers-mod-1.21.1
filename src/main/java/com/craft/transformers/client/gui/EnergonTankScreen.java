package com.craft.transformers.client.gui;

import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.energy.EnergonFluidTankBlockEntity;
import com.craft.transformers.energy.EnergonTankMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class EnergonTankScreen extends AbstractContainerScreen<EnergonTankMenu> {
    public EnergonTankScreen(EnergonTankMenu menu, Inventory inv, Component title) {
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

        drawSlot(g, x + 43, y + 20, 0xFF00C8FF); // Drain -> Tank
        drawSlot(g, x + 43, y + 50, 0xFFFF5555); // Fill <- Tank

        // Fluid Tank Gauge
        g.fill(x + 76, y + 18, x + 106, y + 70, 0xFF0A0E14);
        g.renderOutline(x + 76, y + 18, 30, 52, 0xFF5FEEEE);
        int total = menu.getTotalMb();
        if (total > 0) {
            int h = Math.clamp(total * 48 / EnergonFluidTankBlockEntity.CAPACITY, 1, 48);
            int rgb = new EnergonFluidData(menu.getBlueMb(), menu.getRedMb(), EnergonFluidTankBlockEntity.CAPACITY).getBlendedRgb();
            g.fill(x + 78, y + 68 - h, x + 104, y + 68, 0xDD000000 | rgb);
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF3A424D);
        }
        for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 141, 0xFF3A424D);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + 76 && mouseX < leftPos + 106 && mouseY >= topPos + 18 && mouseY < topPos + 70) {
            g.renderTooltip(this.font, Component.literal(
                    menu.getTotalMb() + " / " + EnergonFluidTankBlockEntity.CAPACITY + " mB"
            ), mouseX, mouseY);
        }
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 4, 0x5FEEEE, false);
        g.drawString(this.font, "IN ->", 12, 25, 0x5FEEEE, false);
        g.drawString(this.font, "<- OUT", 10, 55, 0xFF7777, false);
        g.drawString(this.font, "Blue: " + menu.getBlueMb(), 112, 26, 0x33BBFF, false);
        g.drawString(this.font, "Red:  " + menu.getRedMb(), 112, 42, 0xFF5555, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, 74, 0x99AAB5, false);
    }

    private static void drawSlot(GuiGraphics g, int sx, int sy, int color) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C1016);
        g.renderOutline(sx, sy, 18, 18, color);
    }
}
