package com.craft.transformers.client.gui;

import com.craft.transformers.TransformersMod;
import com.craft.transformers.assembly.AssemblyTableMenu;
import com.craft.transformers.assembly.AssemblyTableRecipes;
import com.craft.transformers.assembly.AssemblyTableRecipes.AssemblyRecipe;
import com.craft.transformers.network.MachineActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Assembly Table 5x5 + 3-Dye screen with an interactive Recipe Guide:
 * live search, craftability filter, smart missing-item ghost overlay, and one-click auto-fill.
 */
public class AssemblyTableScreen extends AbstractContainerScreen<AssemblyTableMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TransformersMod.MOD_ID, "textures/gui/container/assembly_table.png");

    private static final int RECIPES_PER_PAGE = 16;
    private static final int SIDEBAR_W = 122;

    private boolean showGuide = true;
    private boolean craftableOnly = false;
    private int guidePage = 0;
    private int selectedGlobalIndex = -1;
    @Nullable
    private AssemblyRecipe selectedRecipe = null;
    private long lastClickMs = 0L;
    private int lastClickedIdx = -1;

    private Button guideToggleBtn;
    private Button filterBtn;
    private EditBox searchBox;
    private Button prevPageBtn;
    private Button nextPageBtn;
    private Button fillBtn;
    private Button clearBtn;

    private record RecipeEntry(int globalIndex, AssemblyRecipe recipe, boolean craftable) {}

    public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int sx = leftPos + imageWidth + 2;
        int sy = topPos + 2;

        guideToggleBtn = this.addRenderableWidget(Button.builder(
                Component.literal("?"),
                b -> toggleGuide()
        ).bounds(leftPos + 155, topPos + 5, 16, 16).build());

        filterBtn = this.addRenderableWidget(Button.builder(
                Component.literal("All"),
                b -> {
                    craftableOnly = !craftableOnly;
                    guidePage = 0;
                    updateGuideWidgets();
                }
        ).bounds(sx + SIDEBAR_W - 26, sy + 4, 22, 14).build());

        String prevSearch = searchBox != null ? searchBox.getValue() : "";
        searchBox = new EditBox(this.font, sx + 6, sy + 21, SIDEBAR_W - 12, 14, Component.empty());
        searchBox.setMaxLength(40);
        searchBox.setHint(Component.translatable("gui.transformers.assembly_search"));
        searchBox.setValue(prevSearch);
        searchBox.setResponder(s -> guidePage = 0);
        this.addRenderableWidget(searchBox);

        prevPageBtn = this.addRenderableWidget(Button.builder(
                Component.literal("<"),
                b -> guidePage = Math.max(0, guidePage - 1)
        ).bounds(sx + 6, sy + 156, 20, 16).build());

        nextPageBtn = this.addRenderableWidget(Button.builder(
                Component.literal(">"),
                b -> {
                    int totalFiltered = getFilteredRecipes().size();
                    int maxPage = Math.max(0, (totalFiltered - 1) / RECIPES_PER_PAGE);
                    guidePage = Math.min(maxPage, guidePage + 1);
                }
        ).bounds(sx + SIDEBAR_W - 26, sy + 156, 20, 16).build());

        fillBtn = this.addRenderableWidget(Button.builder(
                Component.translatable("gui.transformers.assembly_fill"),
                b -> sendFillSelected()
        ).bounds(sx + 6, sy + 180, SIDEBAR_W - 34, 18).build());

        clearBtn = this.addRenderableWidget(Button.builder(
                Component.literal("X"),
                b -> PacketDistributor.sendToServer(new MachineActionPayload(
                        menu.getBlockPos(), MachineActionPayload.ACTION_ASSEMBLY_CLEAR_GRID, 0, 0))
        ).bounds(sx + SIDEBAR_W - 24, sy + 180, 18, 18).build());

        updateGuideWidgets();
    }

    private void sendFillSelected() {
        if (selectedGlobalIndex >= 0) {
            PacketDistributor.sendToServer(new MachineActionPayload(
                    menu.getBlockPos(),
                    MachineActionPayload.ACTION_ASSEMBLY_FILL_RECIPE,
                    selectedGlobalIndex,
                    Screen.hasShiftDown() ? 1 : 0
            ));
        }
    }

    private void toggleGuide() {
        showGuide = !showGuide;
        if (!showGuide) {
            selectedRecipe = null;
            selectedGlobalIndex = -1;
            if (searchBox != null) searchBox.setFocused(false);
        }
        updateGuideWidgets();
    }

    private void updateGuideWidgets() {
        if (filterBtn == null) return;
        filterBtn.visible = showGuide;
        filterBtn.setMessage(Component.literal(craftableOnly ? "OK" : "All"));
        searchBox.visible = showGuide;
        prevPageBtn.visible = showGuide;
        nextPageBtn.visible = showGuide;
        fillBtn.visible = showGuide;
        clearBtn.visible = showGuide;
        fillBtn.active = showGuide && selectedRecipe != null && selectedGlobalIndex >= 0;
    }

    private Map<Item, Integer> collectAvailableCounts(boolean includeMatrix) {
        Map<Item, Integer> counts = new HashMap<>();
        Player player = minecraft != null ? minecraft.player : null;
        if (player == null) return counts;
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty()) {
                counts.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }
        if (includeMatrix) {
            for (int i = 0; i < 25; i++) {
                ItemStack s = menu.craftMatrix.getItem(i);
                if (!s.isEmpty()) {
                    counts.merge(s.getItem(), s.getCount(), Integer::sum);
                }
            }
        }
        return counts;
    }

    private boolean canCraft(AssemblyRecipe recipe, Map<Item, Integer> available) {
        Player player = minecraft != null ? minecraft.player : null;
        if (player != null && player.getAbilities().instabuild) {
            return true;
        }
        Map<Item, Integer> needed = new HashMap<>();
        for (ItemStack dye : recipe.getRequiredDyes()) {
            if (!dye.isEmpty()) {
                needed.merge(dye.getItem(), dye.getCount(), Integer::sum);
            }
        }
        ItemStack[] grid = recipe.getFullGrid25();
        for (int i = 0; i < 25; i++) {
            if (i == 0 || i == 4 || i == 20 || i == 24) continue;
            if (!grid[i].isEmpty()) {
                needed.merge(grid[i].getItem(), grid[i].getCount(), Integer::sum);
            }
        }
        for (Map.Entry<Item, Integer> e : needed.entrySet()) {
            if (available.getOrDefault(e.getKey(), 0) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    private List<RecipeEntry> getFilteredRecipes() {
        List<AssemblyRecipe> all = AssemblyTableRecipes.getAllRecipes();
        Map<Item, Integer> available = collectAvailableCounts(true);
        String query = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";

        List<RecipeEntry> result = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            AssemblyRecipe recipe = all.get(i);
            ItemStack out = recipe.getResult();
            if (!query.isEmpty()) {
                String name = out.getHoverName().getString().toLowerCase(Locale.ROOT);
                String path = BuiltInRegistries.ITEM.getKey(out.getItem()).getPath();
                if (!name.contains(query) && !path.contains(query)) {
                    continue;
                }
            }
            boolean craftable = canCraft(recipe, available);
            if (craftableOnly && !craftable) {
                continue;
            }
            result.add(new RecipeEntry(i, recipe, craftable));
        }
        return result;
    }

    private static ItemStack getGhostStackForMatrixSlot(AssemblyRecipe recipe, int matrixIdx) {
        List<ItemStack> dyes = recipe.getRequiredDyes();
        if (matrixIdx == 0) return dyes.size() > 0 ? dyes.get(0) : ItemStack.EMPTY;
        if (matrixIdx == 4) return dyes.size() > 1 ? dyes.get(1) : ItemStack.EMPTY;
        if (matrixIdx == 20) return dyes.size() > 2 ? dyes.get(2) : ItemStack.EMPTY;
        if (matrixIdx == 24) return ItemStack.EMPTY;
        return recipe.getFullGrid25()[matrixIdx];
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (showGuide) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            g.fill(sx, sy, sx + SIDEBAR_W, sy + imageHeight - 4, 0xEE141820);
            g.renderOutline(sx, sy, SIDEBAR_W, imageHeight - 4, 0xFF2FA8CC);
            g.drawString(font, Component.translatable("gui.transformers.assembly_guide"), sx + 6, sy + 7, 0x5FEEEE, false);

            List<RecipeEntry> filtered = getFilteredRecipes();
            int maxPage = Math.max(0, (filtered.size() - 1) / RECIPES_PER_PAGE);
            if (guidePage > maxPage) guidePage = maxPage;

            int start = guidePage * RECIPES_PER_PAGE;
            for (int i = 0; i < RECIPES_PER_PAGE && start + i < filtered.size(); i++) {
                RecipeEntry entry = filtered.get(start + i);
                int col = i % 4;
                int row = i / 4;
                int bx = sx + 9 + col * 27;
                int by = sy + 41 + row * 26;
                boolean selected = entry.globalIndex() == selectedGlobalIndex;
                int fill = selected ? 0x992099CC : (entry.craftable() ? 0x441B8A4E : 0x660A0E14);
                int border = selected ? 0xFF5FEEEE : (entry.craftable() ? 0xFF33DD77 : 0xFF3A424D);
                g.fill(bx, by, bx + 22, by + 22, fill);
                g.renderOutline(bx, by, 22, 22, border);
                g.renderItem(entry.recipe().getResult(), bx + 3, by + 3);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateGuideWidgets();
        super.render(g, mouseX, mouseY, partialTick);

        if (showGuide) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            List<RecipeEntry> filtered = getFilteredRecipes();
            int total = AssemblyTableRecipes.getAllRecipes().size();
            int pageCount = Math.max(1, (filtered.size() + RECIPES_PER_PAGE - 1) / RECIPES_PER_PAGE);
            if (guidePage >= pageCount) guidePage = pageCount - 1;

            g.drawCenteredString(font, (guidePage + 1) + "/" + pageCount, sx + SIDEBAR_W / 2, sy + 160, 0xCCDDEE);
            g.drawCenteredString(font, filtered.size() + "/" + total, sx + SIDEBAR_W / 2, sy + 203, 0x8AA0B8);

            int start = guidePage * RECIPES_PER_PAGE;
            for (int i = 0; i < RECIPES_PER_PAGE && start + i < filtered.size(); i++) {
                RecipeEntry entry = filtered.get(start + i);
                int col = i % 4;
                int row = i / 4;
                int bx = sx + 9 + col * 27;
                int by = sy + 41 + row * 26;
                if (mouseX >= bx && mouseX < bx + 22 && mouseY >= by && mouseY < by + 22) {
                    List<Component> tip = new ArrayList<>();
                    tip.add(entry.recipe().getResult().getHoverName());
                    tip.add(Component.translatable(entry.craftable()
                                    ? "gui.transformers.assembly_craftable"
                                    : "gui.transformers.assembly_missing")
                            .withStyle(entry.craftable() ? ChatFormatting.GREEN : ChatFormatting.RED));
                    tip.add(Component.translatable("gui.transformers.assembly_click_hint").withStyle(ChatFormatting.GRAY));
                    g.renderComponentTooltip(font, tip, mouseX, mouseY);
                }
            }
        }

        // Hover tooltip on empty matrix slot when ghost item is active
        if (selectedRecipe != null && this.hoveredSlot != null && !this.hoveredSlot.hasItem()
                && this.hoveredSlot.index >= 1 && this.hoveredSlot.index <= 24) {
            ItemStack ghost = getGhostStackForMatrixSlot(selectedRecipe, this.hoveredSlot.getContainerSlot());
            if (!ghost.isEmpty()) {
                boolean creative = minecraft != null && minecraft.player != null && minecraft.player.getAbilities().instabuild;
                int have = collectAvailableCounts(true).getOrDefault(ghost.getItem(), 0);
                List<Component> tip = new ArrayList<>();
                tip.add(ghost.getHoverName());
                tip.add(Component.translatable("gui.transformers.assembly_req_count", ghost.getCount(), have)
                        .withStyle((creative || have >= ghost.getCount()) ? ChatFormatting.GREEN : ChatFormatting.RED));
                g.renderComponentTooltip(font, tip, mouseX, mouseY);
            }
        }

        if (guideToggleBtn != null && guideToggleBtn.isHoveredOrFocused()) {
            g.renderTooltip(font, Component.translatable("gui.transformers.assembly_guide_hint"), mouseX, mouseY);
        } else if (showGuide && filterBtn != null && filterBtn.isHoveredOrFocused()) {
            g.renderTooltip(font, Component.translatable("gui.transformers.assembly_filter_hint"), mouseX, mouseY);
        } else if (showGuide && fillBtn != null && fillBtn.isHoveredOrFocused()) {
            g.renderTooltip(font, Component.translatable("gui.transformers.assembly_fill_hint"), mouseX, mouseY);
        } else if (showGuide && clearBtn != null && clearBtn.isHoveredOrFocused()) {
            g.renderTooltip(font, Component.translatable("gui.transformers.assembly_clear_hint"), mouseX, mouseY);
        }

        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 6, 0x404040, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0x404040, false);

        if (selectedRecipe != null) {
            boolean creative = minecraft != null && minecraft.player != null && minecraft.player.getAbilities().instabuild;
            Map<Item, Integer> remaining = collectAvailableCounts(false);

            // Smart Ghost Overlay: cyan when available in inventory, red when missing
            for (int slotIdx = 1; slotIdx <= 24; slotIdx++) {
                Slot slot = menu.slots.get(slotIdx);
                if (slot.hasItem()) continue;

                ItemStack ghost = getGhostStackForMatrixSlot(selectedRecipe, slot.getContainerSlot());
                if (!ghost.isEmpty()) {
                    int avail = remaining.getOrDefault(ghost.getItem(), 0);
                    boolean hasEnough = creative || avail >= ghost.getCount();
                    if (hasEnough && !creative) {
                        remaining.put(ghost.getItem(), avail - ghost.getCount());
                    }
                    g.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, hasEnough ? 0x4400C8FF : 0x55FF3344);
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
        if (searchBox != null && showGuide && !searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setFocused(false);
        }

        if (showGuide && button == 0) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            List<RecipeEntry> filtered = getFilteredRecipes();
            int start = guidePage * RECIPES_PER_PAGE;
            for (int i = 0; i < RECIPES_PER_PAGE && start + i < filtered.size(); i++) {
                int col = i % 4;
                int row = i / 4;
                int bx = sx + 9 + col * 27;
                int by = sy + 41 + row * 26;
                if (mouseX >= bx && mouseX < bx + 22 && mouseY >= by && mouseY < by + 22) {
                    RecipeEntry entry = filtered.get(start + i);
                    long now = Util.getMillis();
                    boolean doubleClick = entry.globalIndex() == lastClickedIdx && (now - lastClickMs) <= 350L;
                    lastClickMs = now;
                    lastClickedIdx = entry.globalIndex();

                    selectedGlobalIndex = entry.globalIndex();
                    selectedRecipe = entry.recipe();
                    if (doubleClick) {
                        sendFillSelected();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (showGuide) {
            int sx = leftPos + imageWidth + 2;
            int sy = topPos + 2;
            if (mouseX >= sx && mouseX <= sx + SIDEBAR_W && mouseY >= sy && mouseY <= sy + imageHeight - 4) {
                int maxPage = Math.max(0, (getFilteredRecipes().size() - 1) / RECIPES_PER_PAGE);
                if (scrollY < 0) {
                    guidePage = Math.min(maxPage, guidePage + 1);
                } else if (scrollY > 0) {
                    guidePage = Math.max(0, guidePage - 1);
                }
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showGuide && searchBox != null && searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            searchBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
