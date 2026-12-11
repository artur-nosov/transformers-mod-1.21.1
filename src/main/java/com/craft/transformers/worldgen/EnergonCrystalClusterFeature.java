package com.craft.transformers.worldgen;

import com.craft.transformers.groundbridge.EnergonCrystalBlock;
import com.craft.transformers.registry.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates glowing 3D Blue & Red Energon Crystal clusters on underground cave walls, floors, and ceilings.
 */
public class EnergonCrystalClusterFeature extends Feature<NoneFeatureConfiguration> {
    public EnergonCrystalClusterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos origin = ctx.origin();
        RandomSource rand = ctx.random();

        if (!level.isEmptyBlock(origin)) {
            return false;
        }

        boolean isRed = origin.getY() < 0 && rand.nextFloat() < 0.25F;
        Block crystalBlock = isRed ? ModBlocks.RED_ENERGON_CRYSTAL.get() : ModBlocks.ENERGON_CRYSTAL.get();
        int placed = 0;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < 18 && placed < 4; attempt++) {
            int ox = origin.getX() + rand.nextInt(5) - 2;
            int oy = origin.getY() + rand.nextInt(5) - 2;
            int oz = origin.getZ() + rand.nextInt(5) - 2;
            cursor.set(ox, oy, oz);

            if (!level.isEmptyBlock(cursor)) continue;

            Direction[] dirs = Direction.values();
            for (int i = dirs.length - 1; i > 0; i--) {
                int j = rand.nextInt(i + 1);
                Direction tmp = dirs[i];
                dirs[i] = dirs[j];
                dirs[j] = tmp;
            }
            for (Direction dir : dirs) {
                BlockPos support = cursor.relative(dir.getOpposite());
                BlockState supportState = level.getBlockState(support);
                if (isNaturalCaveWall(supportState) && supportState.isFaceSturdy(level, support, dir)) {
                    BlockState crystalState = crystalBlock.defaultBlockState().setValue(EnergonCrystalBlock.FACING, dir);
                    level.setBlock(cursor, crystalState, Block.UPDATE_CLIENTS);
                    placed++;
                    break;
                }
            }
        }
        return placed > 0;
    }

    private static boolean isNaturalCaveWall(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.TUFF)
                || state.is(Blocks.GRANITE)
                || state.is(Blocks.DIORITE)
                || state.is(Blocks.ANDESITE);
    }
}
