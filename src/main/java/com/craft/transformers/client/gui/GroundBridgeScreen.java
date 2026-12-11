package com.craft.transformers.client.gui;

import com.craft.transformers.groundbridge.GroundBridgeControlPanelBlockEntity;
import com.craft.transformers.groundbridge.GroundBridgeError;
import com.craft.transformers.groundbridge.GroundBridgeMenu;
import com.craft.transformers.network.GroundBridgeActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class GroundBridgeScreen extends AbstractContainerScreen<GroundBridgeMenu> {
    private static final String[] DIR_LABELS = {"N", "E", "S", "W"};

    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private Button dimPrevBtn;
    private Button dimNextBtn;
    private Button dirBtn;
    private Button activateBtn;
    private Button deactivateBtn;
    private final Button[] bmLoadBtns = new Button[GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT];
    private final Button[] bmSaveBtns = new Button[GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT];
    private final Button[] bmClearBtns = new Button[GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT];

    private int lastSyncedX = Integer.MIN_VALUE;
    private int lastSyncedY = Integer.MIN_VALUE;
    private int lastSyncedZ = Integer.MIN_VALUE;

    public GroundBridgeScreen(GroundBridgeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 174;
        this.inventoryLabelY = 81;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos;
        int y = this.topPos;

        xBox = createCoordBox(x + 8, y + 18, 50, menu.getTargetX());
        yBox = createCoordBox(x + 63, y + 18, 50, menu.getTargetY());
        zBox = createCoordBox(x + 118, y + 18, 50, menu.getTargetZ());
        this.addRenderableWidget(xBox);
        this.addRenderableWidget(yBox);
        this.addRenderableWidget(zBox);

        lastSyncedX = menu.getTargetX();
        lastSyncedY = menu.getTargetY();
        lastSyncedZ = menu.getTargetZ();

        dimPrevBtn = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            commitCoordEditsIfChanged();
            PacketDistributor.sendToServer(GroundBridgeActionPayload.cycleDim(menu.getPanelPos(), -1));
        }).bounds(x + 8, y + 36, 16, 16).build());

        dimNextBtn = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            commitCoordEditsIfChanged();
            PacketDistributor.sendToServer(GroundBridgeActionPayload.cycleDim(menu.getPanelPos(), 1));
        }).bounds(x + 110, y + 36, 16, 16).build());

        dirBtn = this.addRenderableWidget(Button.builder(Component.literal("N"), b -> {
            commitCoordEditsIfChanged();
            PacketDistributor.sendToServer(GroundBridgeActionPayload.cycleDir(menu.getPanelPos()));
        }).bounds(x + 132, y + 36, 36, 16).build());

        activateBtn = this.addRenderableWidget(Button.builder(Component.translatable("ground_bridge.activate"), b -> {
            commitCoordEditsIfChanged();
            if (!menu.isLeverActive()) {
                PacketDistributor.sendToServer(GroundBridgeActionPayload.toggleLever(menu.getPanelPos()));
            }
        }).bounds(x + 34, y + 56, 38, 18).build());

        deactivateBtn = this.addRenderableWidget(Button.builder(Component.translatable("ground_bridge.deactivate"), b -> {
            if (menu.isLeverActive()) {
                PacketDistributor.sendToServer(GroundBridgeActionPayload.toggleLever(menu.getPanelPos()));
            }
        }).bounds(x + 74, y + 56, 38, 18).build());

        for (int i = 0; i < GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT; i++) {
            final int slot = i;
            int rowY = y + 16 + i * 19;
            bmLoadBtns[i] = this.addRenderableWidget(Button.builder(Component.literal("#" + (i + 1)), b -> {
                PacketDistributor.sendToServer(GroundBridgeActionPayload.loadBookmark(menu.getPanelPos(), slot));
                GlobalPos bm = menu.getBookmark(slot);
                if (bm != null && !menu.isLeverActive()) {
                    lastSyncedX = bm.pos().getX();
                    lastSyncedY = bm.pos().getY();
                    lastSyncedZ = bm.pos().getZ();
                    xBox.setValue(Integer.toString(lastSyncedX));
                    yBox.setValue(Integer.toString(lastSyncedY));
                    zBox.setValue(Integer.toString(lastSyncedZ));
                }
            }).bounds(x - 72, rowY, 36, 16).build());

            bmSaveBtns[i] = this.addRenderableWidget(Button.builder(Component.literal("S"), b -> {
                commitCoordEditsIfChanged();
                PacketDistributor.sendToServer(GroundBridgeActionPayload.saveBookmark(menu.getPanelPos(), slot));
                Integer px = parseOrNull(xBox.getValue());
                Integer py = parseOrNull(yBox.getValue());
                Integer pz = parseOrNull(zBox.getValue());
                BlockPos target = new BlockPos(
                        px != null ? px : menu.getTargetX(),
                        py != null ? py : menu.getTargetY(),
                        pz != null ? pz : menu.getTargetZ()
                );
                menu.setClientBookmark(slot, GlobalPos.of(menu.getCurrentDimensionKey(), target));
            }).bounds(x - 34, rowY, 14, 16).build());

            bmClearBtns[i] = this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                PacketDistributor.sendToServer(GroundBridgeActionPayload.clearBookmark(menu.getPanelPos(), slot));
                menu.setClientBookmark(slot, null);
            }).bounds(x - 18, rowY, 12, 16).build());
        }

        refreshWidgetStates();
    }

    private EditBox createCoordBox(int x, int y, int width, int initialVal) {
        EditBox box = new EditBox(this.font, x, y, width, 14, Component.empty());
        box.setMaxLength(9);
        box.setValue(Integer.toString(initialVal));
        box.setFilter(s -> s.isEmpty() || s.equals("-") || s.matches("-?\\d+"));
        box.setResponder(s -> commitCoordEditsIfChanged());
        return box;
    }

    private void commitCoordEditsIfChanged() {
        if (menu.isLeverActive()) return;
        Integer px = parseOrNull(xBox.getValue());
        Integer py = parseOrNull(yBox.getValue());
        Integer pz = parseOrNull(zBox.getValue());
        if (px != null && py != null && pz != null) {
            if (px != lastSyncedX || py != lastSyncedY || pz != lastSyncedZ) {
                lastSyncedX = px;
                lastSyncedY = py;
                lastSyncedZ = pz;
                PacketDistributor.sendToServer(GroundBridgeActionPayload.setCoords(menu.getPanelPos(), px, py, pz));
            }
        }
    }

    private static Integer parseOrNull(String s) {
        if (s == null || s.isEmpty() || s.equals("-")) return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        // Update text boxes if coordinates changed externally (e.g. via CSD) while not focused
        if (!xBox.isFocused() && !yBox.isFocused() && !zBox.isFocused()) {
            int tx = menu.getTargetX();
            int ty = menu.getTargetY();
            int tz = menu.getTargetZ();
            if (tx != lastSyncedX || ty != lastSyncedY || tz != lastSyncedZ) {
                lastSyncedX = tx;
                lastSyncedY = ty;
                lastSyncedZ = tz;
                xBox.setValue(Integer.toString(tx));
                yBox.setValue(Integer.toString(ty));
                zBox.setValue(Integer.toString(tz));
            }
        }
        refreshWidgetStates();
    }

    private void refreshWidgetStates() {
        boolean active = menu.isLeverActive();
        boolean canEdit = !active;
        xBox.setEditable(canEdit);
        yBox.setEditable(canEdit);
        zBox.setEditable(canEdit);

        dimPrevBtn.active = canEdit && menu.hasSpaceBridgeUpgrade();
        dimNextBtn.active = canEdit && menu.hasSpaceBridgeUpgrade();
        dirBtn.active = canEdit;
        dirBtn.setMessage(Component.literal("Dir: " + DIR_LABELS[Math.floorMod(menu.getExitDirectionIndex(), 4)]));

        activateBtn.active = !active && menu.getActiveError() == GroundBridgeError.NONE;
        deactivateBtn.active = active;

        for (int i = 0; i < GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT; i++) {
            boolean saved = menu.hasBookmark(i);
            bmLoadBtns[i].active = !active && saved;
            bmLoadBtns[i].setMessage(Component.literal((saved ? "* #" : "#") + (i + 1)));
            bmSaveBtns[i].active = true;
            bmClearBtns[i].active = saved;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Clean Cybertronian dark-steel sci-fi panel background
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE181C22);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF3E8E7E);

        // Top control area inset
        g.fill(x + 4, y + 14, x + imageWidth - 4, y + 78, 0xAA0E1116);

        // Dimension readout box between < and >
        g.fill(x + 26, y + 36, x + 108, y + 52, 0xFF101820);
        g.renderOutline(x + 26, y + 36, 82, 16, menu.hasSpaceBridgeUpgrade() ? 0xFF5FEEEE : 0xFF3A4450);

        // Slot frames (Fuel slot + 3 Data Core slots + Player inventory slots)
        drawSlotFrame(g, x + 11, y + 57, 0xFF2CC9A8);
        for (int i = 0; i < 3; i++) {
            drawSlotFrame(g, x + 115 + i * 18, y + 57, 0xFF5FEEEE);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(g, x + 7 + col * 18, y + 91 + row * 18, 0xFF3A424D);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(g, x + 7 + col * 18, y + 149, 0xFF3A424D);
        }

        // Left-side Bookmarks Panel
        int bmX = x - 76;
        int bmY = y;
        int bmW = 72;
        int bmH = 114;
        g.fill(bmX, bmY, bmX + bmW, bmY + bmH, 0xEE181C22);
        g.renderOutline(bmX, bmY, bmW, bmH, 0xFF3E8E7E);

        // Right-side vertical Energon bar
        int barX = x + imageWidth + 4;
        int barY = y + 4;
        int barH = 86;
        g.fill(barX, barY, barX + 16, barY + barH, 0xEE12161C);
        g.renderOutline(barX, barY, 16, barH, 0xFF3E8E7E);
        int energy = menu.getEnergy();
        int filled = Math.clamp((int) ((long) energy * (barH - 4) / GroundBridgeControlPanelBlockEntity.MAX_ENERGY), 0, barH - 4);
        if (filled > 0) {
            int barColor = menu.hasSpaceBridgeUpgrade() ? 0xFF5FEEEE : 0xFF2CE69B;
            g.fill(barX + 2, barY + barH - 2 - filled, barX + 14, barY + barH - 2, barColor);
        }
    }

    private static void drawSlotFrame(GuiGraphics g, int sx, int sy, int borderColor) {
        g.fill(sx, sy, sx + 18, sy + 18, 0xFF0C0F14);
        g.renderOutline(sx, sy, 18, 18, borderColor);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, Component.translatable("ground_bridge.bookmarks"), -70, 5, 0x5FEEEE, false);
        g.drawString(this.font, this.title, 8, 4, 0x5FEEEE, false);

        // Dimension name centered between < and >
        String dimText = menu.getDimensionDisplayName();
        if (menu.hasLevelerUpgrade()) {
            dimText += " (Y->" + menu.getModifiedDestY() + ")";
        }
        int dimWidth = this.font.width(dimText);
        g.drawString(this.font, dimText, 67 - dimWidth / 2, 40, menu.hasSpaceBridgeUpgrade() ? 0x5FEEEE : 0xB8C4D0, false);

        // Status / Error banner at y = 80
        GroundBridgeError err = menu.getActiveError();
        if (menu.isLeverActive()) {
            g.drawString(this.font, Component.translatable("ground_bridge.status.active"), 70, 80, 0x35F29B, false);
        } else if (err == GroundBridgeError.NONE) {
            g.drawString(this.font, Component.translatable("ground_bridge.status.ready"), 70, 80, 0x5FEEEE, false);
        } else {
            g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x808890, false);
        }
        if (menu.isLeverActive() || err == GroundBridgeError.NONE) {
            g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xA0AAB4, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        // Render error banner above GUI if present
        GroundBridgeError err = menu.getActiveError();
        if (err != GroundBridgeError.NONE && !menu.isLeverActive()) {
            Component errComp = Component.translatable(err.getTranslationKey(), 24);
            int w = this.font.width(errComp) + 12;
            int bx = this.leftPos + (this.imageWidth - w) / 2;
            int by = this.topPos - 18;
            g.fill(bx, by, bx + w, by + 14, 0xDD2B0B0E);
            g.renderOutline(bx, by, w, 14, 0xFFE04040);
            g.drawString(this.font, errComp, bx + 6, by + 3, 0xFF7070, false);
        }

        // Energon bar hover tooltip
        int barX = this.leftPos + this.imageWidth + 4;
        int barY = this.topPos + 4;
        if (mouseX >= barX && mouseX < barX + 16 && mouseY >= barY && mouseY < barY + 86) {
            g.renderTooltip(this.font, Component.literal(
                    "Energon: " + menu.getEnergy() + " / " + GroundBridgeControlPanelBlockEntity.MAX_ENERGY + " EmB"
            ), mouseX, mouseY);
        }

        // Bookmark button tooltips
        for (int i = 0; i < GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT; i++) {
            int rowY = this.topPos + 16 + i * 19;
            if (mouseY >= rowY && mouseY < rowY + 16) {
                if (mouseX >= this.leftPos - 72 && mouseX < this.leftPos - 36) {
                    GlobalPos bm = menu.getBookmark(i);
                    Component tip = bm != null
                            ? Component.translatable("ground_bridge.bookmark.saved",
                                    bm.dimension().location().getPath(), bm.pos().getX(), bm.pos().getY(), bm.pos().getZ())
                            : Component.translatable("ground_bridge.bookmark.empty");
                    g.renderTooltip(this.font, tip, mouseX, mouseY);
                } else if (mouseX >= this.leftPos - 34 && mouseX < this.leftPos - 20) {
                    g.renderTooltip(this.font, Component.translatable("ground_bridge.bookmark.save_hint", i + 1), mouseX, mouseY);
                } else if (mouseX >= this.leftPos - 18 && mouseX < this.leftPos - 6) {
                    g.renderTooltip(this.font, Component.translatable("ground_bridge.bookmark.clear_hint", i + 1), mouseX, mouseY);
                }
            }
        }

        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (xBox.isFocused() || yBox.isFocused() || zBox.isFocused()) {
            if (keyCode == 256) { // ESC
                this.onClose();
                return true;
            }
            if (xBox.keyPressed(keyCode, scanCode, modifiers)
                    || yBox.keyPressed(keyCode, scanCode, modifiers)
                    || zBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            // Prevent 'E' inventory key from closing screen while typing numbers/minus
            if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
