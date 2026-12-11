package com.craft.transformers.groundbridge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public class GroundBridgeFrameBlock extends Block implements EntityBlock {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final BooleanProperty INVERTED_FACING = BooleanProperty.create("inverted");

    public GroundBridgeFrameBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FORMED, false)
                .setValue(INVERTED_FACING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED, INVERTED_FACING);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        updateFormedState(level, pos, state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        updateFormedState(level, pos, state);
    }

    private void updateFormedState(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        boolean isBaseCenter = GroundBridgeMultiblock.detectFrameSpanAxis(level, pos) != null;
        if (state.getValue(FORMED) != isBaseCenter) {
            level.setBlock(pos, state.setValue(FORMED, isBaseCenter), Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        Direction.Axis axis = GroundBridgeMultiblock.detectFrameSpanAxis(level, pos);
        if (axis != null) {
            if (!level.isClientSide) {
                boolean next = !state.getValue(INVERTED_FACING);
                level.setBlock(pos, state.setValue(FORMED, true).setValue(INVERTED_FACING, next), Block.UPDATE_ALL);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public static int getPortalFacingIndex(Level level, BlockPos baseCenter) {
        Direction.Axis span = GroundBridgeMultiblock.detectFrameSpanAxis(level, baseCenter);
        if (span == null) return -1;
        BlockState state = level.getBlockState(baseCenter);
        boolean inverted = state.is(level.getBlockState(baseCenter).getBlock())
                && state.hasProperty(INVERTED_FACING)
                && state.getValue(INVERTED_FACING);
        if (span == Direction.Axis.X) {
            return inverted ? 2 : 0; // 0 = NORTH, 2 = SOUTH
        } else {
            return inverted ? 3 : 1; // 1 = EAST, 3 = WEST
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GroundBridgeFrameBlockEntity(pos, state);
    }
}
