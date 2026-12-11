package com.craft.transformers.groundbridge;

import com.craft.transformers.energy.IEnergonReceiver;
import com.craft.transformers.registry.ModBlockEntities;
import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class GroundBridgeControlPanelBlockEntity extends BlockEntity implements MenuProvider, IEnergonReceiver {
    public static final int MAX_ENERGY = 20000;
    public static final int SLOT_FUEL = 0;
    public static final int SLOT_CORE_1 = 1;
    public static final int SLOT_CORE_2 = 2;
    public static final int SLOT_CORE_3 = 3;
    public static final int CONTAINER_SIZE = 4;
    public static final int BOOKMARK_COUNT = 5;

    private final GlobalPos[] bookmarks = new GlobalPos[BOOKMARK_COUNT];
    private final int[] bookmarkDirs = new int[BOOKMARK_COUNT];

    private final SimpleContainer inventory = new SimpleContainer(CONTAINER_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            GroundBridgeControlPanelBlockEntity.this.setChanged();
            GroundBridgeControlPanelBlockEntity.this.syncToClients();
        }
    };

    private int energy = 4000; // Pre-charged starter reserve so players can test immediately!
    private BlockPos targetPos = new BlockPos(0, 70, 128);
    private int modifiedDestY = 70;
    private ResourceKey<Level> destDimension = Level.OVERWORLD;
    private int exitDirectionIndex = 0; // 0=N, 1=E, 2=S, 3=W
    private boolean leverActive = false;

    @Nullable
    private BlockPos linkedFramePos;
    private int frameFacingIndex = 0;
    private GroundBridgeError activeError = GroundBridgeError.NO_PORTAL_LINKED;

    @Nullable
    private ResourceKey<Level> forcedDim;
    @Nullable
    private ChunkPos forcedChunk;

    // Client animation state for 3D Control Panel model
    public float animPortalDirection;
    public float prevAnimPortalDirection;
    public float activationLeverTimer;
    public float prevActivationLeverTimer;
    public float activationLeverCoverTimer;
    public float prevActivationLeverCoverTimer;
    public final int[][] switches = new int[3][4];

    private int scanCooldown = 0;

    public GroundBridgeControlPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GROUND_BRIDGE_CONTROL_PANEL.get(), pos, state);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) {
            tickClientAnimations();
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        boolean dirtySync = false;

        // 1. Charge Energon from fuel slot or adjacent Energon Cube blocks
        dirtySync |= chargeEnergon(serverLevel, pos);

        // 2. Scan for nearest valid 7x7 Ground Bridge Frame arch when idle or unlinked
        if (!leverActive || linkedFramePos == null || GroundBridgeMultiblock.detectFrameSpanAxis(serverLevel, linkedFramePos) == null) {
            if (--scanCooldown <= 0) {
                scanCooldown = 15;
                BlockPos found = scanForNearestFrame(serverLevel, pos, hasUpgrade(DataCoreType.RANGE) ? 48 : 24);
                if ((found == null) != (linkedFramePos == null) || (found != null && !found.equals(linkedFramePos))) {
                    linkedFramePos = found;
                    dirtySync = true;
                }
            }
        }

        if (linkedFramePos != null) {
            int facing = GroundBridgeFrameBlock.getPortalFacingIndex(serverLevel, linkedFramePos);
            if (facing < 0) {
                linkedFramePos = null;
                dirtySync = true;
            } else if (!leverActive && frameFacingIndex != facing) {
                frameFacingIndex = facing;
                dirtySync = true;
            }
        }

        // 3. Validate errors & compute effective Y
        GroundBridgeError prevError = activeError;
        int prevModY = modifiedDestY;
        activeError = evaluateAndPrepareDestination(serverLevel);
        if (prevError != activeError || prevModY != modifiedDestY) {
            dirtySync = true;
        }

        // 4. Maintain portals & forced destination chunk while active
        if (leverActive && activeError == GroundBridgeError.NONE && linkedFramePos != null) {
            int drainPerTick = hasUpgrade(DataCoreType.RANGE) ? 1 : 2;
            if (destDimension != serverLevel.dimension()) {
                drainPerTick *= 2;
            }
            if (energy >= drainPerTick) {
                energy -= drainPerTick;
                ServerLevel destLevel = serverLevel.getServer().getLevel(destDimension);
                if (destLevel != null) {
                    updateForcedChunk(serverLevel.getServer(), destDimension, new ChunkPos(getEffectiveDestination()));
                    boolean isSpaceBridge = hasUpgrade(DataCoreType.SPACE_BRIDGE);
                    GlobalPos selfGlobal = GlobalPos.of(serverLevel.dimension(), pos);

                    // Spawn source portal inside linked 7x7 frame
                    GroundBridgeMultiblock.spawnOrRefreshPortal(
                            serverLevel, linkedFramePos, frameFacingIndex, false, isSpaceBridge, selfGlobal);

                    // Spawn freestanding 5x5 return portal at destination
                    BlockPos returnBase = new BlockPos(targetPos.getX(), modifiedDestY - 1, targetPos.getZ());
                    GroundBridgeMultiblock.spawnOrRefreshPortal(
                            destLevel, returnBase, exitDirectionIndex, true, isSpaceBridge, selfGlobal);
                }
            } else {
                leverActive = false;
                activeError = GroundBridgeError.NOT_ENOUGH_ENERGY;
                releaseForcedChunk();
                dirtySync = true;
            }
        } else {
            if (leverActive && activeError != GroundBridgeError.NONE) {
                leverActive = false;
                dirtySync = true;
            }
            releaseForcedChunk();
        }

        if (dirtySync) {
            setChanged();
            syncToClients();
        }
    }

    private boolean chargeEnergon(ServerLevel level, BlockPos pos) {
        boolean changed = false;
        // Passive trickle if placed adjacent to an Energon Cube or Red Energon Cube!
        if (energy < MAX_ENERGY && level.getGameTime() % 5L == 0L) {
            for (Direction dir : Direction.values()) {
                BlockState adj = level.getBlockState(pos.relative(dir));
                if (adj.is(ModBlocks.ENERGON_CUBE.get()) || adj.is(ModBlocks.RED_ENERGON_CUBE.get())) {
                    energy = Math.min(MAX_ENERGY, energy + 25);
                    changed = true;
                    break;
                }
            }
        }

        if (energy < MAX_ENERGY) {
            ItemStack fuel = inventory.getItem(SLOT_FUEL);
            if (!fuel.isEmpty()) {
                int gain = getFuelEnergonValue(fuel);
                if (gain > 0 && energy + Math.min(gain, 500) <= MAX_ENERGY) {
                    energy = Math.min(MAX_ENERGY, energy + gain);
                    fuel.shrink(1);
                    inventory.setItem(SLOT_FUEL, fuel);
                    changed = true;
                }
            }
        }
        return changed;
    }

    public static int getFuelEnergonValue(ItemStack stack) {
        if (stack.is(ModItems.ENERGON_DUST.get())) return 400;
        if (stack.is(ModItems.ENERGON_CRYSTAL_SHARD.get())) return 1000;
        if (stack.is(ModItems.RED_ENERGON_CRYSTAL_SHARD.get())) return 1800;
        if (stack.is(ModBlocks.ENERGON_CUBE.get().asItem())) return 9000;
        if (stack.is(ModBlocks.RED_ENERGON_CUBE.get().asItem())) return 15000;
        return 0;
    }

    @Nullable
    private BlockPos scanForNearestFrame(ServerLevel level, BlockPos origin, int radius) {
        BlockPos best = null;
        double bestDistSq = (double) radius * radius;
        Block frameBlock = ModBlocks.GROUND_BRIDGE_FRAME.get();

        int minY = Math.max(level.getMinBuildHeight(), origin.getY() - 12);
        int maxY = Math.min(level.getMaxBuildHeight() - 7, origin.getY() + 12);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dSq = dx * dx + (y - origin.getY()) * (y - origin.getY()) + dz * dz;
                    if (dSq > bestDistSq) continue;
                    cursor.set(origin.getX() + dx, y, origin.getZ() + dz);
                    if (level.isLoaded(cursor) && level.getBlockState(cursor).is(frameBlock)) {
                        if (GroundBridgeMultiblock.detectFrameSpanAxis(level, cursor) != null) {
                            bestDistSq = dSq;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    private GroundBridgeError evaluateAndPrepareDestination(ServerLevel level) {
        if (linkedFramePos == null) {
            return GroundBridgeError.NO_PORTAL_LINKED;
        }
        Direction.Axis frameAxis = GroundBridgeMultiblock.detectFrameSpanAxis(level, linkedFramePos);
        if (frameAxis == null || !GroundBridgeMultiblock.isInteriorClear(level, linkedFramePos, frameAxis)) {
            return GroundBridgeError.PORTAL_OBSTRUCTED;
        }

        if (!destDimension.equals(level.dimension()) && !hasUpgrade(DataCoreType.SPACE_BRIDGE)) {
            return GroundBridgeError.CROSS_DIM_LOCKED;
        }

        ServerLevel destLevel = level.getServer().getLevel(destDimension);
        if (destLevel == null) {
            return GroundBridgeError.CROSS_DIM_LOCKED;
        }

        Direction.Axis exitSpanAxis = GroundBridgeMultiblock.spanAxisForFacingIndex(exitDirectionIndex);
        if (hasUpgrade(DataCoreType.LEVELER)) {
            modifiedDestY = GroundBridgeMultiblock.findLevelerY(destLevel, targetPos.getX(), targetPos.getY(), targetPos.getZ(), exitSpanAxis);
        } else {
            modifiedDestY = targetPos.getY();
        }

        if (modifiedDestY < destLevel.getMinBuildHeight() + 1 || modifiedDestY + 5 >= destLevel.getMaxBuildHeight()) {
            return GroundBridgeError.OUT_OF_BOUNDS;
        }

        if (destDimension.equals(level.dimension()) && !hasUpgrade(DataCoreType.RANGE)) {
            double dist = Math.sqrt(linkedFramePos.distSqr(new BlockPos(targetPos.getX(), modifiedDestY, targetPos.getZ())));
            if (dist < 24.0) {
                return GroundBridgeError.INVALID_COORDS;
            }
        }

        BlockPos returnBase = new BlockPos(targetPos.getX(), modifiedDestY - 1, targetPos.getZ());
        if (destLevel.isLoaded(returnBase) && !GroundBridgeMultiblock.isInteriorClear(destLevel, returnBase, exitSpanAxis)) {
            return GroundBridgeError.NOT_ENOUGH_SPACE;
        }

        if (energy < 10) {
            return GroundBridgeError.NOT_ENOUGH_ENERGY;
        }

        return GroundBridgeError.NONE;
    }

    private void tickClientAnimations() {
        prevActivationLeverTimer = activationLeverTimer;
        prevActivationLeverCoverTimer = activationLeverCoverTimer;
        prevAnimPortalDirection = animPortalDirection;

        boolean coverOpen = leverActive || activeError == GroundBridgeError.NONE;
        activationLeverTimer = Mth.clamp(activationLeverTimer + (leverActive ? 0.125F : -0.125F), 0.0F, 1.0F);
        activationLeverCoverTimer = Mth.clamp(activationLeverCoverTimer + (coverOpen ? 0.1F : -0.1F), 0.0F, 1.0F);

        int dir = exitDirectionIndex == 0 && animPortalDirection > 0
                ? (animPortalDirection == 0 ? 0 : 4)
                : exitDirectionIndex;
        if (animPortalDirection < dir) {
            animPortalDirection = Math.min(dir, animPortalDirection + 0.2F);
        } else if (animPortalDirection > dir) {
            animPortalDirection = Math.max(dir, animPortalDirection - 0.2F);
        }
        if (animPortalDirection > 3.0F) {
            animPortalDirection -= 4.0F;
            prevAnimPortalDirection -= 4.0F;
        }

        updateSwitchVisualsFromCoords();
    }

    private void updateSwitchVisualsFromCoords() {
        int[] vals = {targetPos.getX(), targetPos.getY(), targetPos.getZ()};
        for (int row = 0; row < 3; row++) {
            int v = Math.abs(vals[row]);
            for (int col = 0; col < 4; col++) {
                switches[row][col] = (v / (int) Math.pow(10, col)) % 10;
            }
        }
    }

    private void updateForcedChunk(MinecraftServer server, ResourceKey<Level> dim, ChunkPos pos) {
        if (dim.equals(forcedDim) && pos.equals(forcedChunk)) {
            return;
        }
        releaseForcedChunk();
        ServerLevel targetLvl = server.getLevel(dim);
        if (targetLvl != null) {
            targetLvl.setChunkForced(pos.x, pos.z, true);
            forcedDim = dim;
            forcedChunk = pos;
        }
    }

    public void releaseForcedChunk() {
        if (forcedDim != null && forcedChunk != null && level instanceof ServerLevel serverLevel) {
            ServerLevel targetLvl = serverLevel.getServer().getLevel(forcedDim);
            if (targetLvl != null) {
                targetLvl.setChunkForced(forcedChunk.x, forcedChunk.z, false);
            }
        }
        forcedDim = null;
        forcedChunk = null;
    }

    public boolean hasUpgrade(DataCoreType coreType) {
        for (int slot = SLOT_CORE_1; slot <= SLOT_CORE_3; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof DataCoreItem dataCore && dataCore.getCoreType() == coreType) {
                return true;
            }
        }
        return false;
    }

    public void loadTargetFromGlobalPos(GlobalPos pos) {
        if (leverActive) return;
        this.targetPos = pos.pos();
        if (hasUpgrade(DataCoreType.SPACE_BRIDGE) || (level != null && pos.dimension().equals(level.dimension()))) {
            this.destDimension = pos.dimension();
        }
        setChanged();
        syncToClients();
    }

    public void setTargetCoordinates(int x, int y, int z) {
        if (leverActive) return;
        this.targetPos = new BlockPos(
                Mth.clamp(x, -29999984, 29999984),
                Mth.clamp(y, -64, 320),
                Mth.clamp(z, -29999984, 29999984)
        );
        setChanged();
        syncToClients();
    }

    public void cycleDimension(int delta) {
        if (leverActive || !(level instanceof ServerLevel serverLevel) || !hasUpgrade(DataCoreType.SPACE_BRIDGE)) {
            return;
        }
        List<ResourceKey<Level>> dims = new ArrayList<>(serverLevel.getServer().levelKeys());
        if (dims.isEmpty()) return;
        int idx = dims.indexOf(destDimension);
        if (idx < 0) idx = 0;
        idx = Math.floorMod(idx + delta, dims.size());
        this.destDimension = dims.get(idx);
        setChanged();
        syncToClients();
    }

    public void cycleExitDirection() {
        if (leverActive) return;
        this.exitDirectionIndex = (this.exitDirectionIndex + 1) % 4;
        setChanged();
        syncToClients();
    }

    public void toggleLever() {
        if (!leverActive) {
            if (level instanceof ServerLevel serverLevel) {
                activeError = evaluateAndPrepareDestination(serverLevel);
            }
            if (activeError == GroundBridgeError.NONE) {
                leverActive = true;
            }
        } else {
            leverActive = false;
            releaseForcedChunk();
        }
        setChanged();
        syncToClients();
    }

    public boolean summonBridgeTo(ServerLevel requesterLevel, BlockPos destPos, Direction facing) {
        if (!requesterLevel.dimension().equals(this.level != null ? this.level.dimension() : Level.OVERWORLD)
                && !hasUpgrade(DataCoreType.SPACE_BRIDGE)) {
            return false;
        }
        this.leverActive = false;
        this.destDimension = requesterLevel.dimension();
        this.targetPos = destPos;
        this.exitDirectionIndex = GroundBridgeMultiblock.indexFromDirection(facing);
        if (this.level instanceof ServerLevel panelServerLevel) {
            this.activeError = evaluateAndPrepareDestination(panelServerLevel);
            if (this.activeError == GroundBridgeError.NONE) {
                this.leverActive = true;
                setChanged();
                syncToClients();
                return true;
            }
        }
        setChanged();
        syncToClients();
        return false;
    }

    public void openMenuFor(ServerPlayer player) {
        if (level == null) return;
        GlobalPos panelGlobal = GlobalPos.of(level.dimension(), worldPosition);
        player.openMenu(this, buf -> {
            GlobalPos.STREAM_CODEC.encode(buf, panelGlobal);
            buf.writeBlockPos(targetPos);
            buf.writeInt(modifiedDestY);
            buf.writeResourceLocation(destDimension.location());
            buf.writeInt(exitDirectionIndex);
            buf.writeBoolean(leverActive);
            buf.writeInt(energy);
            buf.writeInt(activeError.ordinal());
            for (int i = 0; i < BOOKMARK_COUNT; i++) {
                GlobalPos bm = bookmarks[i];
                buf.writeBoolean(bm != null);
                if (bm != null) {
                    GlobalPos.STREAM_CODEC.encode(buf, bm);
                    buf.writeInt(bookmarkDirs[i]);
                }
            }
        });
    }

    @Nullable
    public GlobalPos getBookmark(int slot) {
        return (slot >= 0 && slot < BOOKMARK_COUNT) ? bookmarks[slot] : null;
    }

    public int getBookmarkDir(int slot) {
        return (slot >= 0 && slot < BOOKMARK_COUNT) ? bookmarkDirs[slot] : 0;
    }

    public int getBookmarkMask() {
        int mask = 0;
        for (int i = 0; i < BOOKMARK_COUNT; i++) {
            if (bookmarks[i] != null) mask |= (1 << i);
        }
        return mask;
    }

    public void saveBookmark(int slot) {
        if (slot < 0 || slot >= BOOKMARK_COUNT) return;
        bookmarks[slot] = GlobalPos.of(destDimension, targetPos);
        bookmarkDirs[slot] = exitDirectionIndex;
        setChanged();
        syncToClients();
    }

    public void loadBookmark(int slot) {
        if (leverActive || slot < 0 || slot >= BOOKMARK_COUNT) return;
        GlobalPos bm = bookmarks[slot];
        if (bm == null) return;
        this.targetPos = bm.pos();
        this.destDimension = bm.dimension();
        this.exitDirectionIndex = Math.floorMod(bookmarkDirs[slot], 4);
        updateSwitchVisualsFromCoords();
        setChanged();
        syncToClients();
    }

    public void clearBookmark(int slot) {
        if (slot < 0 || slot >= BOOKMARK_COUNT) return;
        bookmarks[slot] = null;
        bookmarkDirs[slot] = 0;
        setChanged();
        syncToClients();
    }

    public void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public SimpleContainer getInventory() {
        return inventory;
    }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> drops = NonNullList.create();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            if (!s.isEmpty()) drops.add(s);
        }
        return drops;
    }

    public boolean isPortalActive() {
        return leverActive && activeError == GroundBridgeError.NONE && linkedFramePos != null;
    }

    public boolean isLeverActive() {
        return leverActive;
    }

    public int getEnergy() {
        return energy;
    }

    @Override
    public int receiveEnergon(int maxReceive, boolean simulate) {
        int accepted = Math.min(Math.max(0, maxReceive), MAX_ENERGY - energy);
        if (!simulate && accepted > 0) {
            energy += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public int getEnergonStored() {
        return energy;
    }

    @Override
    public int getMaxEnergonStored() {
        return MAX_ENERGY;
    }

    @Override
    public Vec3 getEnergyInputOffset() {
        return new Vec3(0.0, 0.35, 0.0);
    }

    public BlockPos getTargetPos() {
        return targetPos;
    }

    public BlockPos getEffectiveDestination() {
        return new BlockPos(targetPos.getX(), modifiedDestY, targetPos.getZ());
    }

    public int getModifiedDestY() {
        return modifiedDestY;
    }

    public ResourceKey<Level> getDestDimension() {
        return destDimension;
    }

    public int getExitDirectionIndex() {
        return exitDirectionIndex;
    }

    @Nullable
    public BlockPos getLinkedFramePos() {
        return linkedFramePos;
    }

    public int getFrameFacingIndex() {
        return frameFacingIndex;
    }

    public GroundBridgeError getActiveError() {
        return activeError;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("ground_bridge.title");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        GlobalPos selfPos = GlobalPos.of(level != null ? level.dimension() : Level.OVERWORLD, worldPosition);
        return new GroundBridgeMenu(containerId, playerInventory, this, selfPos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.putInt("TargetX", targetPos.getX());
        tag.putInt("TargetY", targetPos.getY());
        tag.putInt("TargetZ", targetPos.getZ());
        tag.putInt("ModifiedDestY", modifiedDestY);
        tag.putString("DestDim", destDimension.location().toString());
        tag.putInt("ExitDir", exitDirectionIndex);
        tag.putBoolean("LeverActive", leverActive);
        tag.putInt("FrameFacing", frameFacingIndex);
        tag.putInt("Error", activeError.ordinal());
        if (linkedFramePos != null) {
            tag.putLong("LinkedFrame", linkedFramePos.asLong());
        }
        NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < CONTAINER_SIZE; i++) {
            items.set(i, inventory.getItem(i));
        }
        ContainerHelper.saveAllItems(tag, items, registries);
        CompoundTag bmTag = new CompoundTag();
        for (int i = 0; i < BOOKMARK_COUNT; i++) {
            if (bookmarks[i] != null) {
                CompoundTag entry = new CompoundTag();
                entry.putInt("X", bookmarks[i].pos().getX());
                entry.putInt("Y", bookmarks[i].pos().getY());
                entry.putInt("Z", bookmarks[i].pos().getZ());
                entry.putString("Dim", bookmarks[i].dimension().location().toString());
                entry.putInt("Dir", bookmarkDirs[i]);
                bmTag.put("B" + i, entry);
            }
        }
        tag.put("Bookmarks", bmTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.energy = tag.getInt("Energy");
        this.targetPos = new BlockPos(tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ"));
        this.modifiedDestY = tag.contains("ModifiedDestY") ? tag.getInt("ModifiedDestY") : targetPos.getY();
        ResourceLocation dimLoc = ResourceLocation.tryParse(tag.getString("DestDim"));
        if (dimLoc != null) {
            this.destDimension = ResourceKey.create(Registries.DIMENSION, dimLoc);
        }
        this.exitDirectionIndex = tag.getInt("ExitDir");
        this.leverActive = tag.getBoolean("LeverActive");
        this.frameFacingIndex = tag.getInt("FrameFacing");
        int errOrd = tag.getInt("Error");
        GroundBridgeError[] errs = GroundBridgeError.values();
        this.activeError = (errOrd >= 0 && errOrd < errs.length) ? errs[errOrd] : GroundBridgeError.NONE;
        this.linkedFramePos = tag.contains("LinkedFrame") ? BlockPos.of(tag.getLong("LinkedFrame")) : null;

        NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int i = 0; i < CONTAINER_SIZE; i++) {
            inventory.setItem(i, items.get(i));
        }
        updateSwitchVisualsFromCoords();
        CompoundTag bmTag = tag.getCompound("Bookmarks");
        for (int i = 0; i < BOOKMARK_COUNT; i++) {
            String key = "B" + i;
            if (bmTag.contains(key)) {
                CompoundTag entry = bmTag.getCompound(key);
                ResourceLocation dLoc = ResourceLocation.tryParse(entry.getString("Dim"));
                ResourceKey<Level> dKey = dLoc != null ? ResourceKey.create(Registries.DIMENSION, dLoc) : Level.OVERWORLD;
                bookmarks[i] = GlobalPos.of(dKey, new BlockPos(entry.getInt("X"), entry.getInt("Y"), entry.getInt("Z")));
                bookmarkDirs[i] = entry.getInt("Dir");
            } else {
                bookmarks[i] = null;
                bookmarkDirs[i] = 0;
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
