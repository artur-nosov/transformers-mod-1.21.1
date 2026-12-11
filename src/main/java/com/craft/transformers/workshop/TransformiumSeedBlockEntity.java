package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TransformiumSeedBlockEntity extends BlockEntity {
    public TransformiumSeedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRANSFORMIUM_SEED.get(), pos, state);
    }
}
