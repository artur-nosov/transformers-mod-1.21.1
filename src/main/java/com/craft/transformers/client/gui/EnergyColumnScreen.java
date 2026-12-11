package com.craft.transformers.client.gui;

import com.craft.transformers.energy.EnergyColumnBlockEntity;
import com.craft.transformers.energy.EnergyColumnMenu;
import com.craft.transformers.network.MachineActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class EnergyColumnScreen extends AbstractContainerScreen<EnergyColumnMenu> {
    private Button redstoneBtn;
    private Button targetBtn;

    public EnergyColumnScreen(EnergyColumnMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        redstoneBtn = addRenderableWidget(Button.builder(getRedstoneLabel(), b ->
                PacketDistributor.sendToServer(new MachineActionPayload(menu.getPos(), MachineActionPayload.ACTION_ENERGY_CYCLE_REDSTONE, 0, 0)))
                .bounds(leftPos + 92, topPos + 20, 76, 18).build());

        targetBtn = addRenderableWidget(Button.builder(getTargetLabel(), b ->
                PacketDistributor.sendToServer(new MachineActionPayload(menu.getPos(), MachineActionPayload.ACTION_ENERGY_CYCLE_TARGET, 0, 0)))
                .bounds(leftPos + 92, topPos + 46, 76, 18).build());
    }

    private Component getRedstoneLabel() {
        return Component.translatable("gui.transformers.redstone_" + menu.getRedstoneMode());
    }

    private Component getTargetLabel() {
        int idx = menu.getTargetFilterIndex();
        return idx < 0
                ? Component.translatable("gui.transformers.target_auto", menu.getCandidateCount())
                : Component.translatable("gui.transformers.target_single", idx + 1, menu.getCandidateCount());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (redstoneBtn != null) redstoneBtn.setMessage(getRedstoneLabel());
        if (targetBtn != null) targetBtn.setMessage(getTargetLabel());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE161B22);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF2FA8CC);
        g.fill(x + 6, y + 14, x + imageWidth - 6, y + 74, 0xAA0C1016);

        // EmB Vertical Energy Bar
        g.fill(x + 22, y + 18, x + 46, y + 70, 0xFF0A0E14);
        g.renderOutline(x + 22, y + 18, 24, 52, 0xFF5FEEEE);
        int energy = menu.getEnergy();
        if (energy > 0) {
            int h = Math.clamp((int) ((long) energy * 48L / EnergyColumnBlockEntity.MAX_ENERGY), 1, 48);
            g.fill(x + 24, y + 68 - h, x + 44, y + 68, 0xFF00D8FF);
        }

        // Canister Charge (top) & Discharge (bottom) slots
        drawSlot(g, x + 61, y + 21, 0xFF00C8FF);
        drawSlot(g, x + 61, y + 49, 0xFF33FF88);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF3A424D);
        }
        for (int col = 0; col < 9; col++) drawSlot(g, x + 7 + col * 18, y + 141, 0xFF3A424D);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + 22 && mouseX < leftPos + 46 && mouseY >= topPos + 18 && mouseY < topPos + 70) {
            g.renderTooltip(this.font, Component.literal(
                    menu.getEnergy() + " / " + EnergyColumnBlockEntity.MAX_ENERGY + " EmB"
            ), mouseX, mouseY);
        }
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 4, 0x5FEEEE, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, 74, 0x99AAB5, false);
    }

    private static void drawSlot(GuiGraphics g, int sx, int sy, int color) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C1016);
        g.renderOutline(sx, sy, 18, 18, color);
    }
}
