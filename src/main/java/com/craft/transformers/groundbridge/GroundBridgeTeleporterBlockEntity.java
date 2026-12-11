package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class GroundBridgeTeleporterBlockEntity extends BlockEntity {
    @Nullable
    private GlobalPos controlPanelPos;
    private int facingIndex;
    private int ticks;
    private int ticksSinceRefresh;
    private boolean closing;

    public GroundBridgeTeleporterBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.GROUND_BRIDGE_TELEPORTER.get(), pos, blockState);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        ticks++;
        if (!level.isClientSide) {
            ticksSinceRefresh++;
            if (ticksSinceRefresh == 6 && !closing) {
                closing = true;
                setChanged();
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
            } else if (ticksSinceRefresh >= 13) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        } else if (closing) {
            ticksSinceRefresh++;
        }
    }

    public void refreshFromPanel(GlobalPos panelPos, int facingIndex, int previousTicks) {
        boolean changed = this.closing || this.facingIndex != facingIndex || !panelPos.equals(this.controlPanelPos);
        this.controlPanelPos = panelPos;
        this.facingIndex = facingIndex;
        this.ticksSinceRefresh = 0;
        this.closing = false;
        if (previousTicks > this.ticks) {
            this.ticks = previousTicks;
        }
        setChanged();
        if (changed && level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public float getOpenScale(float partialTick) {
        if (closing || ticksSinceRefresh >= 6) {
            float closeProgress = Math.max(0.0F, (ticksSinceRefresh - 5 + partialTick) / 7.0F);
            return Mth.clamp(1.0F - closeProgress, 0.0F, 1.0F);
        }
        return Mth.clamp((ticks + partialTick) / 6.0F, 0.0F, 1.0F);
    }

    @Nullable
    public GlobalPos getControlPanelPos() {
        return controlPanelPos;
    }

    public int getFacingIndex() {
        return facingIndex;
    }

    public int getTicks() {
        return ticks;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("FacingIndex", facingIndex);
        tag.putInt("Ticks", ticks);
        tag.putBoolean("Closing", closing);
        if (controlPanelPos != null) {
            CompoundTag pTag = new CompoundTag();
            pTag.putInt("X", controlPanelPos.pos().getX());
            pTag.putInt("Y", controlPanelPos.pos().getY());
            pTag.putInt("Z", controlPanelPos.pos().getZ());
            pTag.putString("Dim", controlPanelPos.dimension().location().toString());
            tag.put("ControlPanel", pTag);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.facingIndex = tag.getInt("FacingIndex");
        this.ticks = tag.getInt("Ticks");
        this.closing = tag.getBoolean("Closing");
        if (this.closing && this.ticksSinceRefresh < 6) {
            this.ticksSinceRefresh = 6;
        }
        if (tag.contains("ControlPanel")) {
            CompoundTag pTag = tag.getCompound("ControlPanel");
            ResourceLocation dimLoc = ResourceLocation.tryParse(pTag.getString("Dim"));
            if (dimLoc != null) {
                ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, dimLoc);
                this.controlPanelPos = GlobalPos.of(dimKey, new BlockPos(pTag.getInt("X"), pTag.getInt("Y"), pTag.getInt("Z")));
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
