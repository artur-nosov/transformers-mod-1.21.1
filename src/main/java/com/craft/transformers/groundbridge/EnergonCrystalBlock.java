package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class EnergonCrystalBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final VoxelShape SHAPE_UP = Block.box(4.8, 0.0, 4.8, 11.2, 9.6, 11.2);
    private static final VoxelShape SHAPE_DOWN = Block.box(4.8, 6.4, 4.8, 11.2, 16.0, 11.2);
    private static final VoxelShape SHAPE_NORTH = Block.box(4.6, 3.2, 9.2, 11.4, 12.8, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(4.6, 3.2, 0.0, 11.4, 12.8, 6.8);
    private static final VoxelShape SHAPE_WEST = Block.box(9.2, 3.2, 4.6, 16.0, 12.8, 11.4);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0, 3.2, 4.6, 6.8, 12.8, 11.4);

    private final int colorRgb;

    public EnergonCrystalBlock(int colorRgb, Properties properties) {
        super(properties);
        this.colorRgb = colorRgb;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public int getColorRgb() {
        return colorRgb;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_UP;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        BlockState candidate = this.defaultBlockState().setValue(FACING, clicked);
        if (candidate.canSurvive(context.getLevel(), context.getClickedPos())) {
            return candidate;
        }
        for (Direction dir : Direction.values()) {
            BlockState fallback = this.defaultBlockState().setValue(FACING, dir);
            if (fallback.canSurvive(context.getLevel(), context.getClickedPos())) {
                return fallback;
            }
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergonCrystalBlockEntity(pos, state);
    }
}
