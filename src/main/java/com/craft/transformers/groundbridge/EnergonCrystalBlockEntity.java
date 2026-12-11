package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class EnergonCrystalBlockEntity extends BlockEntity {
    public EnergonCrystalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGON_CRYSTAL.get(), pos, state);
    }
}
