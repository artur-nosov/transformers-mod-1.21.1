package com.craft.transformers.assembly;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AssemblyTableMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerLevelAccess access;
    public final SimpleContainer craftMatrix;
    private final ResultContainer craftResult = new ResultContainer();

    public AssemblyTableMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, buf.readBlockPos());
    }

    public AssemblyTableMenu(int id, Inventory playerInv, BlockPos pos) {
        super(ModMenus.ASSEMBLY_TABLE_MENU.get(), id);
        this.pos = pos;
        this.access = ContainerLevelAccess.create(playerInv.player.level(), pos);
        this.craftMatrix = new SimpleContainer(25) {
            @Override
            public void setChanged() {
                super.setChanged();
                AssemblyTableMenu.this.slotsChanged(this);
            }
        };

        // Slot 0: Result (x=136, y=25)
        this.addSlot(new Slot(craftResult, 0, 136, 25) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack taken) {
                super.onTake(player, taken);
                consumeMatchingIngredients();
                AssemblyTableMenu.this.slotsChanged(craftMatrix);
            }
        });

        // Slots 1..3: Three Dye slots using corner indices 0, 4, 20
        this.addSlot(new Slot(craftMatrix, 0, 136, 56));
        this.addSlot(new Slot(craftMatrix, 4, 136, 74));
        this.addSlot(new Slot(craftMatrix, 20, 136, 92));

        // Slots 4..6: Top row (1, 2, 3)
        this.addSlot(new Slot(craftMatrix, 1, 42, 25));
        this.addSlot(new Slot(craftMatrix, 2, 60, 25));
        this.addSlot(new Slot(craftMatrix, 3, 78, 25));

        // Slots 7..9: Bottom row (21, 22, 23)
        this.addSlot(new Slot(craftMatrix, 21, 42, 105));
        this.addSlot(new Slot(craftMatrix, 22, 60, 105));
        this.addSlot(new Slot(craftMatrix, 23, 78, 105));

        // Slots 10..12: Left column (5, 10, 15)
        this.addSlot(new Slot(craftMatrix, 5, 20, 47));
        this.addSlot(new Slot(craftMatrix, 10, 20, 65));
        this.addSlot(new Slot(craftMatrix, 15, 20, 83));

        // Slots 13..15: Right column (9, 14, 19)
        this.addSlot(new Slot(craftMatrix, 9, 100, 47));
        this.addSlot(new Slot(craftMatrix, 14, 100, 65));
        this.addSlot(new Slot(craftMatrix, 19, 100, 83));

        // Slots 16..24: Inner 3x3 grid (6,7,8, 11,12,13, 16,17,18)
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                this.addSlot(new Slot(craftMatrix, 6 + c + r * 5, 42 + c * 18, 47 + r * 18));
            }
        }

        // Player Inventory (y=140, matching 176x222 texture)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        // Hotbar (y=198)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 198));
        }

        slotsChanged(craftMatrix);
    }

    private void consumeMatchingIngredients() {
        Optional<AssemblyTableRecipes.AssemblyMatch> matchOpt = AssemblyTableRecipes.findMatch(craftMatrix);
        if (matchOpt.isEmpty()) return;
        int[] consume = matchOpt.get().consumeCounts();
        for (int i = 0; i < 25; i++) {
            if (consume[i] > 0) {
                ItemStack s = craftMatrix.getItem(i);
                s.shrink(consume[i]);
                if (s.isEmpty()) {
                    craftMatrix.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        Optional<AssemblyTableRecipes.AssemblyMatch> match = AssemblyTableRecipes.findMatch(craftMatrix);
        craftResult.setItem(0, match.map(m -> m.recipe().getResult()).orElse(ItemStack.EMPTY));
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, craftMatrix);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            result = raw.copy();

            if (index == 0) {
                // Result slot: craft while matching and inventory has space
                if (!this.moveItemStackTo(raw, 25, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(raw, result);
            } else if (index >= 25) {
                if (!this.moveItemStackTo(raw, 1, 25, false)) {
                    if (index < 52) {
                        if (!this.moveItemStackTo(raw, 52, 61, false)) return ItemStack.EMPTY;
                    } else if (!this.moveItemStackTo(raw, 25, 52, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(raw, 25, this.slots.size(), false)) {
                return ItemStack.EMPTY;
            }

            if (raw.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (raw.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, raw);
        }
        return result;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.craftResult && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate(
                (level, p) -> level.getBlockState(p).is(ModBlocks.ASSEMBLY_TABLE.get())
                        && player.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= 64.0,
                true
        );
    }

    public BlockPos getBlockPos() {
        return pos;
    }

    public void clearGridToPlayer(Player player) {
        for (int i = 0; i < 25; i++) {
            ItemStack s = craftMatrix.getItem(i);
            if (!s.isEmpty()) {
                player.getInventory().add(s);
                craftMatrix.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
            }
        }
        slotsChanged(craftMatrix);
        broadcastChanges();
    }

    public void autoFillRecipe(ServerPlayer player, int recipeIndex, boolean fillMax) {
        List<AssemblyTableRecipes.AssemblyRecipe> all = AssemblyTableRecipes.getAllRecipes();
        if (recipeIndex < 0 || recipeIndex >= all.size()) return;

        clearGridToPlayer(player);
        AssemblyTableRecipes.AssemblyRecipe recipe = all.get(recipeIndex);

        Map<Integer, ItemStack> targets = new LinkedHashMap<>();
        List<ItemStack> dyes = recipe.getRequiredDyes();
        for (int d = 0; d < dyes.size() && d < AssemblyTableRecipes.DYE_SLOTS.length; d++) {
            ItemStack dyeReq = dyes.get(d);
            if (!dyeReq.isEmpty()) {
                targets.put(AssemblyTableRecipes.DYE_SLOTS[d], dyeReq);
            }
        }
        ItemStack[] grid = recipe.getFullGrid25();
        for (int i = 0; i < 25; i++) {
            if (i == 0 || i == 4 || i == 20 || i == 24) continue;
            if (!grid[i].isEmpty()) {
                targets.put(i, grid[i]);
            }
        }

        if (fillMax && !player.getAbilities().instabuild && hasInventoryForPass(player, targets)) {
            for (int iter = 0; iter < 64; iter++) {
                if (!canFitOnePass(targets) || !hasInventoryForPass(player, targets)) break;
                for (Map.Entry<Integer, ItemStack> e : targets.entrySet()) {
                    int idx = e.getKey();
                    ItemStack req = e.getValue();
                    int got = pullFromInventory(player, req.getItem(), req.getCount());
                    if (got > 0) {
                        placeIntoMatrix(idx, req.getItem(), got);
                    }
                }
            }
        } else {
            for (Map.Entry<Integer, ItemStack> e : targets.entrySet()) {
                int idx = e.getKey();
                ItemStack req = e.getValue();
                if (!canFitSingleSlot(idx, req)) continue;
                int got = pullFromInventory(player, req.getItem(), req.getCount());
                if (got < req.getCount() && player.getAbilities().instabuild) {
                    got = req.getCount();
                }
                if (got > 0) {
                    placeIntoMatrix(idx, req.getItem(), got);
                }
            }
        }

        slotsChanged(craftMatrix);
        broadcastChanges();
    }

    private boolean canFitSingleSlot(int idx, ItemStack req) {
        ItemStack cur = craftMatrix.getItem(idx);
        return cur.isEmpty() || (ItemStack.isSameItemSameComponents(cur, req) && cur.getCount() + req.getCount() <= req.getMaxStackSize());
    }

    private boolean canFitOnePass(Map<Integer, ItemStack> targets) {
        for (Map.Entry<Integer, ItemStack> e : targets.entrySet()) {
            if (!canFitSingleSlot(e.getKey(), e.getValue())) {
                return false;
            }
        }
        return true;
    }

    private boolean hasInventoryForPass(Player player, Map<Integer, ItemStack> targets) {
        Map<Item, Integer> needed = new HashMap<>();
        for (ItemStack req : targets.values()) {
            needed.merge(req.getItem(), req.getCount(), Integer::sum);
        }
        Map<Item, Integer> available = new HashMap<>();
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty() && needed.containsKey(s.getItem())) {
                available.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }
        for (Map.Entry<Item, Integer> e : needed.entrySet()) {
            if (available.getOrDefault(e.getKey(), 0) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    private int pullFromInventory(Player player, Item item, int needed) {
        int remaining = needed;
        for (int i = 0; i < player.getInventory().items.size() && remaining > 0; i++) {
            ItemStack s = player.getInventory().items.get(i);
            if (!s.isEmpty() && s.is(item)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
                if (s.isEmpty()) {
                    player.getInventory().items.set(i, ItemStack.EMPTY);
                }
            }
        }
        return needed - remaining;
    }

    private void placeIntoMatrix(int idx, Item item, int count) {
        ItemStack cur = craftMatrix.getItem(idx);
        if (cur.isEmpty()) {
            craftMatrix.setItem(idx, new ItemStack(item, count));
        } else {
            cur.grow(count);
        }
    }
}
