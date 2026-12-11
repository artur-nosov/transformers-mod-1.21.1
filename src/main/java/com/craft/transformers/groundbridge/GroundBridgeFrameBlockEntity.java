package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class GroundBridgeFrameBlockEntity extends BlockEntity {
    public GroundBridgeFrameBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.GROUND_BRIDGE_FRAME.get(), pos, blockState);
    }
}
