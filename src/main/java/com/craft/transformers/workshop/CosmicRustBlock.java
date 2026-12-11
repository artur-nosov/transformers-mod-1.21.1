package com.craft.transformers.workshop;

import com.craft.transformers.registry.ModBlocks;
import com.craft.transformers.transformer.TransformerArmorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Cosmic Rust: spreads contagiously across Transformium Stone and metallic blocks,
 * corroding Transformer armor on contact!
 */
public class CosmicRustBlock extends Block {
    public static final BooleanProperty CORE = BooleanProperty.create("core");

    public CosmicRustBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CORE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CORE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, 30);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        spreadAndDecay(state, level, pos, random);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        spreadAndDecay(state, level, pos, random);
    }

    private void spreadAndDecay(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = pos.relative(dir);
            BlockState adj = level.getBlockState(adjPos);
            if (isCorrodible(adj)) {
                level.setBlock(adjPos, this.defaultBlockState().setValue(CORE, false), Block.UPDATE_ALL);
                level.scheduleTick(adjPos, this, 25 + random.nextInt(30));
            }
        }
        if (!state.getValue(CORE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static boolean isCorrodible(BlockState state) {
        return state.is(ModBlocks.TRANSFORMIUM_STONE.get())
                || state.is(Blocks.IRON_BLOCK)
                || state.is(Blocks.GOLD_BLOCK)
                || state.is(Blocks.COPPER_BLOCK)
                || state.is(ModBlocks.BLOCK_OF_TRANSFORMIUM_ALLOY.get())
                || state.is(ModBlocks.BLOCK_OF_CRUDE_FLUX_ALLOY.get())
                || state.is(ModBlocks.BLOCK_OF_REFINED_FLUX_ALLOY.get())
                || state.is(ModBlocks.BLOCK_OF_ENERGON_ALLOY.get());
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        applyRustCorrosion(level, pos, entity);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        applyRustCorrosion(level, pos, entity);
        super.entityInside(state, level, pos, entity);
    }

    private static void applyRustCorrosion(Level level, BlockPos pos, Entity entity) {
        if (entity instanceof LivingEntity living && TransformerArmorItem.hasAnyPiece(living)) {
            if (level.isClientSide) {
                if (level.random.nextFloat() < 0.35F) {
                    level.addParticle(
                            ParticleTypes.SMOKE,
                            entity.getX() + (level.random.nextDouble() - 0.5) * 0.5,
                            entity.getY() + 0.5,
                            entity.getZ() + (level.random.nextDouble() - 0.5) * 0.5,
                            0.0, 0.04, 0.0
                    );
                }
            } else if (living.tickCount % 10 == 0) {
                living.hurt(level.damageSources().wither(), 3.0F);
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    if (TransformerArmorItem.getPieceType(living.getItemBySlot(slot)) != null) {
                        living.getItemBySlot(slot).hurtAndBreak(2, living, slot);
                    }
                }
            }
        }
    }
}
