package com.craft.transformers.client.gui;

import com.craft.transformers.workshop.AlloyCrucibleBlockEntity;
import com.craft.transformers.workshop.AlloyCrucibleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class AlloyCrucibleScreen extends AbstractContainerScreen<AlloyCrucibleMenu> {
    private Button modeButton;

    public AlloyCrucibleScreen(AlloyCrucibleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = this.addRenderableWidget(Button.builder(getModeButtonLabel(), btn -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
        }).bounds(leftPos + 105, topPos + 53, 62, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) {
            modeButton.setMessage(getModeButtonLabel());
        }
    }

    private Component getModeButtonLabel() {
        return switch (menu.getMode()) {
            case ALLOY -> Component.translatable("gui.transformers.alloy_crucible.mode.alloy");
            case FURNACE -> Component.translatable("gui.transformers.alloy_crucible.mode.furnace");
            case BOTH -> Component.translatable("gui.transformers.alloy_crucible.mode.both");
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE161B22);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF2FA8CC);
        g.fill(x + 6, y + 14, x + imageWidth - 6, y + 76, 0xAA0C1016);

        // Energy bar (left) + Charge slot below it
        g.fill(x + 48, y + 19, x + 64, y + 71, 0xFF0A0E14);
        g.renderOutline(x + 48, y + 19, 16, 52, 0xFF5FEEEE);
        int energy = menu.getEnergy();
        if (energy > 0) {
            int fillH = Math.clamp(energy * 48 / menu.getMaxEnergy(), 1, 48);
            g.fill(x + 50, y + 69 - fillH, x + 62, y + 69, 0xFF00C8FF);
        }

        // Charge slot (4)
        drawSlot(g, x + 24, y + 54, 0xFF00C8FF);

        // Three input slots (0..2)
        for (int i = 0; i < 3; i++) {
            drawSlot(g, x + 72, y + 18 + i * 18, 0xFFFF8822);
        }

        // Progress arrow
        g.fill(x + 93, y + 32, x + 114, y + 40, 0xFF10141A);
        int smeltW = Math.clamp(menu.getSmeltTime() * 21 / menu.getSmeltTimeMax(), 0, 21);
        if (smeltW > 0) {
            g.fill(x + 93, y + 32, x + 93 + smeltW, y + 40, 0xFFFF9922);
        }

        // Output slot (3)
        drawSlot(g, x + 118, y + 27, 0xFF5FEEEE);

        // Player Inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF3A424D);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(g, x + 7 + col * 18, y + 141, 0xFF3A424D);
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
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + 48 && mouseX < leftPos + 64 && mouseY >= topPos + 19 && mouseY < topPos + 71) {
            g.renderComponentTooltip(this.font, List.of(
                    Component.literal(menu.getEnergy() + " / " + AlloyCrucibleBlockEntity.MAX_ENERGY + " EmB"),
                    Component.translatable("gui.transformers.alloy_crucible.energy_hint")
            ), mouseX, mouseY);
        }
        if (modeButton != null && modeButton.isHoveredOrFocused()) {
            g.renderTooltip(this.font, Component.translatable("gui.transformers.alloy_crucible.mode_tooltip"), mouseX, mouseY);
        }
        this.renderTooltip(g, mouseX, mouseY);
    }
}
