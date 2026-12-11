package com.craft.transformers.client.gui;

import com.craft.transformers.network.MachineActionPayload;
import com.craft.transformers.transformer.DyeColorUtil;
import com.craft.transformers.workshop.DisplayStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class DisplayStationScreen extends AbstractContainerScreen<DisplayStationMenu> {
    public DisplayStationScreen(DisplayStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 174;
        this.inventoryLabelY = 82;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;

        addRenderableWidget(Button.builder(Component.translatable("gui.transformers.swap_suit"), b ->
                PacketDistributor.sendToServer(new MachineActionPayload(menu.getPos(), MachineActionPayload.ACTION_DISPLAY_SWAP_SUIT, 0, 0)))
                .bounds(x + 68, y + 12, 48, 16).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.transformers.preview"), b ->
                PacketDistributor.sendToServer(new MachineActionPayload(menu.getPos(), MachineActionPayload.ACTION_DISPLAY_TOGGLE_PREVIEW, 0, 0)))
                .bounds(x + 120, y + 12, 48, 16).build());

        for (int i = 0; i < Math.min(6, DyeColorUtil.PRESET_SCHEMES.length); i++) {
            final int[] scheme = DyeColorUtil.PRESET_SCHEMES[i];
            int bx = x + 68 + (i % 3) * 34;
            int by = y + 32 + (i / 3) * 14;
            addRenderableWidget(Button.builder(Component.literal(""), b ->
                    PacketDistributor.sendToServer(new MachineActionPayload(
                            menu.getPos(), MachineActionPayload.ACTION_DISPLAY_SET_COLORS, scheme[0], scheme[1])))
                    .bounds(bx, by, 31, 12).build());
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.transformers.clear_dye"), b ->
                PacketDistributor.sendToServer(new MachineActionPayload(menu.getPos(), MachineActionPayload.ACTION_DISPLAY_CLEAR_COLORS, 0, 0)))
                .bounds(x + 68, y + 63, 44, 16).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.transformers.reinforce"), b ->
                PacketDistributor.sendToServer(new MachineActionPayload(menu.getPos(), MachineActionPayload.ACTION_DISPLAY_REINFORCE, 0, 0)))
                .bounds(x + 116, y + 63, 52, 16).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE161B22);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF2FA8CC);
        g.fill(x + 6, y + 8, x + 62, y + 86, 0xAA0C1016);

        for (int i = 0; i < 4; i++) {
            drawSlot(g, x + 11, y + 9 + i * 18, 0xFF2FA8CC);
        }
        drawSlot(g, x + 43, y + 63, 0xFFE6A825); // Module slot

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 91 + row * 18, 0xFF3A424D);
        }
        for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 149, 0xFF3A424D);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        // Draw two-tone paint swatches on top of the 6 preset buttons
        for (int i = 0; i < Math.min(6, DyeColorUtil.PRESET_SCHEMES.length); i++) {
            int[] scheme = DyeColorUtil.PRESET_SCHEMES[i];
            int bx = leftPos + 68 + (i % 3) * 34;
            int by = topPos + 32 + (i / 3) * 14;
            g.fill(bx + 2, by + 2, bx + 15, by + 10, 0xFF000000 | scheme[0]);
            g.fill(bx + 15, by + 2, bx + 29, by + 10, 0xFF000000 | scheme[1]);
        }
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 34, 2, 0x5FEEEE, false);
    }

    private static void drawSlot(GuiGraphics g, int sx, int sy, int color) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C1016);
        g.renderOutline(sx, sy, 18, 18, color);
    }
}
