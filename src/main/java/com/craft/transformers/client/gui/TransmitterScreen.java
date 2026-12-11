package com.craft.transformers.client.gui;

import com.craft.transformers.energy.EnergonFluidData;
import com.craft.transformers.energy.EnergonTransmitterBlockEntity;
import com.craft.transformers.energy.TransmitterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class TransmitterScreen extends AbstractContainerScreen<TransmitterMenu> {
    public TransmitterScreen(TransmitterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE161B22);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF5FEEEE);
        g.fill(x + 6, y + 14, x + imageWidth - 6, y + 74, 0xAA0C1016);

        drawSlot(g, x + 25, y + 34, 0xFF00C8FF);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF3A424D);
        }
        for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 141, 0xFF3A424D);

        // Liquid Energon Tank (x+58..78, y+18..68)
        g.fill(x + 58, y + 18, x + 78, y + 68, 0xFF0A0E14);
        g.renderOutline(x + 58, y + 18, 20, 50, 0xFF2FA8CC);
        int totalMb = menu.getTotalMb();
        if (totalMb > 0) {
            int h = Math.clamp(totalMb * 46 / EnergonTransmitterBlockEntity.FLUID_CAPACITY, 1, 46);
            int rgb = new EnergonFluidData(menu.getBlueMb(), menu.getRedMb(), EnergonTransmitterBlockEntity.FLUID_CAPACITY).getBlendedRgb();
            g.fill(x + 60, y + 66 - h, x + 76, y + 66, 0xDD000000 | rgb);
        }

        // EmB Energy Bar (x+92..112, y+18..68)
        g.fill(x + 92, y + 18, x + 112, y + 68, 0xFF0A0E14);
        g.renderOutline(x + 92, y + 18, 20, 50, 0xFF5FEEEE);
        int energy = menu.getEnergy();
        if (energy > 0) {
            int h = Math.clamp(energy * 46 / EnergonTransmitterBlockEntity.MAX_ENERGY, 1, 46);
            g.fill(x + 94, y + 66 - h, x + 110, y + 66, 0xFF3AF5D0);
        }
    }

    private static void drawSlot(GuiGraphics g, int sx, int sy, int color) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C1016);
        g.renderOutline(sx, sy, 18, 18, color);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 4, 0x5FEEEE, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, 73, 0x99AAB5, false);

        g.drawString(this.font, "Links: " + menu.getLinkedCount(), 120, 24, 0x7BF2F8, false);
        g.drawString(this.font, menu.getEnergy() + "", 120, 38, 0x3AF5D0, false);
        g.drawString(this.font, "EmB", 120, 48, 0x88AAB8, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + 58 && mouseX < leftPos + 78 && mouseY >= topPos + 18 && mouseY < topPos + 68) {
            g.renderTooltip(this.font, Component.literal(
                    menu.getTotalMb() + " / " + EnergonTransmitterBlockEntity.FLUID_CAPACITY + " mB"
            ), mouseX, mouseY);
        } else if (mouseX >= leftPos + 92 && mouseX < leftPos + 112 && mouseY >= topPos + 18 && mouseY < topPos + 68) {
            g.renderTooltip(this.font, Component.literal(
                    menu.getEnergy() + " / " + EnergonTransmitterBlockEntity.MAX_ENERGY + " EmB"
            ), mouseX, mouseY);
        }
        this.renderTooltip(g, mouseX, mouseY);
    }
}
