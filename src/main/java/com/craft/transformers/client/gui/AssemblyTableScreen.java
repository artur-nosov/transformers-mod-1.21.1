package com.craft.transformers.client.gui;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableMenu;
import com.craft.transformers.assembly.AssemblyTableRecipes;
import com.craft.transformers.assembly.AssemblyTableRecipes.AssemblyRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Assembly Table 5x5 + 3-Dye screen with an optional built-in Ghost Overlay Recipe Guide.
 */
public class AssemblyTableScreen extends AbstractContainerScreen<AssemblyTableMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/gui/container/assembly_table.png");

    private static final int RECIPES_PER_PAGE = 20;
    private static final int SIDEBAR_W = 112;

    private boolean showGuide = false;
    private int guidePage = 0;
    @Nullable
    private AssemblyRecipe selectedRecipe = null;

    private Button guideToggleBtn;
    private Button prevPageBtn;
    private Button nextPageBtn;

    public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        guideToggleBtn = this.addRenderableWidget(Button.builder(
                Component.literal("?"),
                b -> toggleGuide()
        ).bounds(leftPos + 155, topPos + 5, 16, 16).build());

        prevPageBtn = this.addRenderableWidget(Button.builder(
                Component.literal("<"),
                b -> guidePage = Math.max(0, guidePage - 1)
        ).bounds(leftPos + imageWidth + 8, topPos + 196, 20, 16).build());

        nextPageBtn = this.addRenderableWidget(Button.builder(
                Component.literal(">"),
                b -> {
                    int maxPage = Math.max(0, (AssemblyTableRecipes.getAllRecipes().size() - 1) / RECIPES_PER_PAGE);
                    guidePage = Math.min(maxPage, guidePage + 1);
                }
        ).bounds(leftPos + imageWidth + SIDEBAR_W - 24, topPos + 196, 20, 16).build());

        updateGuideButtons();
    }

    private void toggleGuide() {
        showGuide = !showGuide;
        if (!showGuide) {
            selectedRecipe = null;
        }
        updateGuideButtons();
    }

    private void updateGuideButtons() {
        prevPageBtn.visible = showGuide;
        nextPageBtn.visible = showGuide;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (showGuide) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            g.fill(sx, sy, sx + SIDEBAR_W, sy + imageHeight - 4, 0xEE141820);
            g.renderOutline(sx, sy, SIDEBAR_W, imageHeight - 4, 0xFF2FA8CC);
            g.drawString(font, Component.translatable("gui.transformers.assembly_guide"), sx + 8, sy + 7, 0x5FEEEE, false);

            List<AssemblyRecipe> all = AssemblyTableRecipes.getAllRecipes();
            int start = guidePage * RECIPES_PER_PAGE;
            for (int i = 0; i < RECIPES_PER_PAGE && start + i < all.size(); i++) {
                AssemblyRecipe recipe = all.get(start + i);
                int col = i % 4;
                int row = i / 4;
                int bx = sx + 10 + col * 24;
                int by = sy + 24 + row * 28;
                boolean selected = recipe == selectedRecipe;
                g.fill(bx, by, bx + 20, by + 20, selected ? 0x992099CC : 0x660A0E14);
                g.renderOutline(bx, by, 20, 20, selected ? 0xFF5FEEEE : 0xFF3A424D);
                g.renderItem(recipe.getResult(), bx + 2, by + 2);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        if (showGuide) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            int maxPage = Math.max(1, (AssemblyTableRecipes.getAllRecipes().size() + RECIPES_PER_PAGE - 1) / RECIPES_PER_PAGE);
            g.drawCenteredString(font, (guidePage + 1) + "/" + maxPage, sx + SIDEBAR_W / 2, topPos + 200, 0xCCDDEE);

            List<AssemblyRecipe> all = AssemblyTableRecipes.getAllRecipes();
            int start = guidePage * RECIPES_PER_PAGE;
            for (int i = 0; i < RECIPES_PER_PAGE && start + i < all.size(); i++) {
                AssemblyRecipe recipe = all.get(start + i);
                int col = i % 4;
                int row = i / 4;
                int bx = sx + 10 + col * 24;
                int by = sy + 24 + row * 28;
                if (mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + 20) {
                    g.renderTooltip(font, recipe.getResult(), mouseX, mouseY);
                }
            }
        }

        if (guideToggleBtn != null && guideToggleBtn.isHoveredOrFocused()) {
            g.renderTooltip(font, Component.translatable("gui.transformers.assembly_guide_hint"), mouseX, mouseY);
        }

        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 6, 0x404040, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0x404040, false);

        if (selectedRecipe != null) {
            ItemStack[] grid = selectedRecipe.getFullGrid25();
            List<ItemStack> dyes = selectedRecipe.getRequiredDyes();

            // Draw ghost overlay for each container slot belonging to craftMatrix
            for (int slotIdx = 1; slotIdx <= 24; slotIdx++) {
                Slot slot = menu.slots.get(slotIdx);
                if (slot.hasItem()) continue;

                ItemStack ghost = ItemStack.EMPTY;
                int matrixIdx = slot.getContainerSlot();
                if (matrixIdx == 0 && dyes.size() > 0) ghost = dyes.get(0);
                else if (matrixIdx == 4 && dyes.size() > 1) ghost = dyes.get(1);
                else if (matrixIdx == 20 && dyes.size() > 2) ghost = dyes.get(2);
                else if (matrixIdx != 0 && matrixIdx != 4 && matrixIdx != 20 && matrixIdx != 24) {
                    ghost = grid[matrixIdx];
                }

                if (!ghost.isEmpty()) {
                    g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x4400C8FF);
                    g.renderFakeItem(ghost, slot.x, slot.y);
                    if (ghost.getCount() > 1) {
                        g.renderItemDecorations(font, ghost, slot.x, slot.y, String.valueOf(ghost.getCount()));
                    }
                }
            }

            // Show ghost preview in result slot if empty
            Slot resSlot = menu.slots.get(0);
            if (!resSlot.hasItem()) {
                g.fill(resSlot.x, resSlot.y, resSlot.x + 16, resSlot.y + 16, 0x4400FFAA);
                g.renderFakeItem(selectedRecipe.getResult(), resSlot.x, resSlot.y);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (showGuide && button == 0) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            List<AssemblyRecipe> all = AssemblyTableRecipes.getAllRecipes();
            int start = guidePage * RECIPES_PER_PAGE;
            for (int i = 0; i < RECIPES_PER_PAGE && start + i < all.size(); i++) {
                int col = i % 4;
                int row = i / 4;
                int bx = sx + 10 + col * 24;
                int by = sy + 24 + row * 28;
                if (mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + 20) {
                    AssemblyRecipe clicked = all.get(start + i);
                    selectedRecipe = (selectedRecipe == clicked) ? null : clicked;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
        boolean outside = super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button);
        if (showGuide && mouseX >= leftPos + imageWidth + 2 && mouseX <= leftPos + imageWidth + 2 + SIDEBAR_W
                && mouseY >= topPos && mouseY <= topPos + imageHeight) {
            return false;
        }
        return outside;
    }
}
