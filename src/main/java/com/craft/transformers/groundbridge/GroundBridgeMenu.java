package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class GroundBridgeMenu extends AbstractContainerMenu {
    private static final int DATA_COUNT = 13;

    private final GlobalPos panelPos;
    private final Container container;
    private final ContainerData data;
    @Nullable
    private final GroundBridgeControlPanelBlockEntity serverPanel;
    private ResourceLocation clientDimId = Level.OVERWORLD.location();
    private final GlobalPos[] clientBookmarks = new GlobalPos[GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT];

    // Client constructor (via IMenuTypeExtension)
    public GroundBridgeMenu(int containerId, Inventory playerInv, RegistryFriendlyByteBuf extraData) {
        this(
                containerId,
                playerInv,
                null,
                new SimpleContainer(GroundBridgeControlPanelBlockEntity.CONTAINER_SIZE),
                new SimpleContainerData(DATA_COUNT),
                GlobalPos.STREAM_CODEC.decode(extraData)
        );
        BlockPos target = extraData.readBlockPos();
        int modY = extraData.readInt();
        this.clientDimId = extraData.readResourceLocation();
        int exitDir = extraData.readInt();
        boolean active = extraData.readBoolean();
        int energy = extraData.readInt();
        int err = extraData.readInt();
        encodeCoordIntoData(0, target.getX());
        this.data.set(2, target.getY());
        encodeCoordIntoData(3, target.getZ());
        this.data.set(5, modY);
        this.data.set(6, exitDir);
        this.data.set(7, active ? 1 : 0);
        this.data.set(8, energy);
        this.data.set(9, err);
        int mask = 0;
        for (int i = 0; i < GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT; i++) {
            boolean present = extraData.readBoolean();
            if (present) {
                clientBookmarks[i] = GlobalPos.STREAM_CODEC.decode(extraData);
                extraData.readInt(); // direction preserved server-side
                mask |= (1 << i);
            }
        }
        this.data.set(12, mask);
    }

    // Server constructor
    public GroundBridgeMenu(int containerId, Inventory playerInv, GroundBridgeControlPanelBlockEntity panel, GlobalPos panelPos) {
        this(containerId, playerInv, panel, panel.getInventory(), createServerData(panel), panelPos);
    }

    private GroundBridgeMenu(
            int containerId,
            Inventory playerInv,
            @Nullable GroundBridgeControlPanelBlockEntity serverPanel,
            Container container,
            ContainerData data,
            GlobalPos panelPos
    ) {
        super(ModMenus.GROUND_BRIDGE_MENU.get(), containerId);
        this.serverPanel = serverPanel;
        this.container = container;
        this.data = data;
        this.panelPos = panelPos;

        // Slot 0: Energon Fuel slot
        this.addSlot(new Slot(container, GroundBridgeControlPanelBlockEntity.SLOT_FUEL, 12, 58) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GroundBridgeControlPanelBlockEntity.getFuelEnergonValue(stack) > 0;
            }
        });

        // Slots 1..3: Data Core upgrade slots
        for (int i = 0; i < 3; i++) {
            final int slotIdx = GroundBridgeControlPanelBlockEntity.SLOT_CORE_1 + i;
            this.addSlot(new Slot(container, slotIdx, 116 + i * 18, 58) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof DataCoreItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        // Player inventory (starts at y = 92)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        // Hotbar (y = 150)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 150));
        }

        this.addDataSlots(data);
    }

    private static ContainerData createServerData(GroundBridgeControlPanelBlockEntity panel) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                BlockPos t = panel.getTargetPos();
                return switch (index) {
                    case 0 -> t.getX() & 0xFFFF;
                    case 1 -> (t.getX() >> 16) & 0xFFFF;
                    case 2 -> t.getY();
                    case 3 -> t.getZ() & 0xFFFF;
                    case 4 -> (t.getZ() >> 16) & 0xFFFF;
                    case 5 -> panel.getModifiedDestY();
                    case 6 -> panel.getExitDirectionIndex();
                    case 7 -> panel.isLeverActive() ? 1 : 0;
                    case 8 -> panel.getEnergy();
                    case 9 -> panel.getActiveError().ordinal();
                    case 10 -> encodeStandardDim(panel.getDestDimension());
                    case 11 -> (panel.hasUpgrade(DataCoreType.SPACE_BRIDGE) ? 1 : 0)
                            | (panel.hasUpgrade(DataCoreType.LEVELER) ? 2 : 0)
                            | (panel.hasUpgrade(DataCoreType.RANGE) ? 4 : 0);
                    case 12 -> panel.getBookmarkMask();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    private static int encodeStandardDim(ResourceKey<Level> dim) {
        if (dim.equals(Level.OVERWORLD)) return 0;
        if (dim.equals(Level.NETHER)) return 1;
        if (dim.equals(Level.END)) return 2;
        return 3;
    }

    private void encodeCoordIntoData(int baseIdx, int value) {
        this.data.set(baseIdx, (short) (value & 0xFFFF));
        this.data.set(baseIdx + 1, (short) ((value >> 16) & 0xFFFF));
    }

    public int getTargetX() {
        int lo = data.get(0) & 0xFFFF;
        int hi = data.get(1) & 0xFFFF;
        return (hi << 16) | lo;
    }

    public int getTargetY() {
        return data.get(2);
    }

    public int getTargetZ() {
        int lo = data.get(3) & 0xFFFF;
        int hi = data.get(4) & 0xFFFF;
        return (hi << 16) | lo;
    }

    public int getModifiedDestY() {
        return data.get(5);
    }

    public int getExitDirectionIndex() {
        return data.get(6);
    }

    public boolean isLeverActive() {
        return data.get(7) != 0;
    }

    public int getEnergy() {
        return data.get(8);
    }

    public GroundBridgeError getActiveError() {
        int ord = data.get(9);
        GroundBridgeError[] vals = GroundBridgeError.values();
        return (ord >= 0 && ord < vals.length) ? vals[ord] : GroundBridgeError.NONE;
    }

    public String getDimensionDisplayName() {
        return switch (data.get(10)) {
            case 0 -> "Overworld";
            case 1 -> "The Nether";
            case 2 -> "The End";
            default -> clientDimId.getPath();
        };
    }

    public boolean hasSpaceBridgeUpgrade() {
        return (data.get(11) & 1) != 0;
    }

    public boolean hasLevelerUpgrade() {
        return (data.get(11) & 2) != 0;
    }

    public ResourceKey<Level> getCurrentDimensionKey() {
        return switch (data.get(10)) {
            case 0 -> Level.OVERWORLD;
            case 1 -> Level.NETHER;
            case 2 -> Level.END;
            default -> ResourceKey.create(Registries.DIMENSION, clientDimId);
        };
    }

    @Nullable
    public GlobalPos getBookmark(int slot) {
        if (slot < 0 || slot >= GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT) return null;
        if (serverPanel != null) return serverPanel.getBookmark(slot);
        return clientBookmarks[slot];
    }

    public boolean hasBookmark(int slot) {
        if (slot < 0 || slot >= GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT) return false;
        return (data.get(12) & (1 << slot)) != 0 || getBookmark(slot) != null;
    }

    public void setClientBookmark(int slot, @Nullable GlobalPos pos) {
        if (slot >= 0 && slot < GroundBridgeControlPanelBlockEntity.BOOKMARK_COUNT) {
            clientBookmarks[slot] = pos;
            int mask = data.get(12);
            if (pos != null) mask |= (1 << slot);
            else mask &= ~(1 << slot);
            data.set(12, mask);
        }
    }

    public GlobalPos getPanelPos() {
        return panelPos;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack raw = slot.getItem();
            result = raw.copy();
            int containerSlots = GroundBridgeControlPanelBlockEntity.CONTAINER_SIZE;
            if (index < containerSlots) {
                if (!this.moveItemStackTo(raw, containerSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (raw.getItem() instanceof DataCoreItem) {
                    if (!this.moveItemStackTo(raw, 1, 4, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (GroundBridgeControlPanelBlockEntity.getFuelEnergonValue(raw) > 0) {
                    if (!this.moveItemStackTo(raw, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }

            if (raw.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        // Valid both directly next to the panel AND remotely when holding Ground Bridge Remote!
        if (serverPanel != null && serverPanel.isRemoved()) {
            return false;
        }
        if (player.getMainHandItem().getItem() instanceof GroundBridgeRemoteItem
                || player.getOffhandItem().getItem() instanceof GroundBridgeRemoteItem) {
            return true;
        }
        if (!player.level().dimension().equals(panelPos.dimension())) {
            return false;
        }
        return player.distanceToSqr(
                panelPos.pos().getX() + 0.5,
                panelPos.pos().getY() + 0.5,
                panelPos.pos().getZ() + 0.5
        ) <= 64.0;
    }
}
