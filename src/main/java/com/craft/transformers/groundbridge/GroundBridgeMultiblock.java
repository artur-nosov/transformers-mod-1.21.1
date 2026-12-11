package com.craft.transformers.groundbridge;

import com.craft.transformers.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates and spawns the iconic 7x7 circular Ground Bridge frame arch (16 frame blocks)
 * and its 21-block 5x5 rounded portal interior (plus freestanding Return Portals).
 */
public final class GroundBridgeMultiblock {

    private static final int[][] FRAME_OFFSETS_2D = {
            {-1, 0}, {0, 0}, {1, 0},
            {-2, 1}, {2, 1},
            {-3, 2}, {3, 2},
            {-3, 3}, {3, 3},
            {-3, 4}, {3, 4},
            {-2, 5}, {2, 5},
            {-1, 6}, {0, 6}, {1, 6}
    };

    private static final List<int[]> INTERIOR_OFFSETS_2D = buildInteriorOffsets();

    private static List<int[]> buildInteriorOffsets() {
        List<int[]> list = new ArrayList<>(21);
        for (int dy = 1; dy <= 5; dy++) {
            int maxDx = (dy == 1 || dy == 5) ? 1 : 2;
            for (int dx = -maxDx; dx <= maxDx; dx++) {
                list.add(new int[]{dx, dy});
            }
        }
        return list;
    }

    /**
     * Checks if {@code baseCenter} is the bottom-center block of a complete 16-block 7x7 frame arch.
     * Returns {@link Direction.Axis#X} if the arch spans along X (portal faces North/South),
     * or {@link Direction.Axis#Z} if the arch spans along Z (portal faces East/West),
     * or {@code null} if incomplete.
     */
    @Nullable
    public static Direction.Axis detectFrameSpanAxis(LevelReader level, BlockPos baseCenter) {
        if (matchesFrame(level, baseCenter, Direction.Axis.X)) {
            return Direction.Axis.X;
        }
        if (matchesFrame(level, baseCenter, Direction.Axis.Z)) {
            return Direction.Axis.Z;
        }
        return null;
    }

    private static boolean matchesFrame(LevelReader level, BlockPos base, Direction.Axis spanAxis) {
        Block frame = ModBlocks.GROUND_BRIDGE_FRAME.get();
        for (int[] off : FRAME_OFFSETS_2D) {
            BlockPos p = offset2D(base, spanAxis, off[0], off[1]);
            if (!level.getBlockState(p).is(frame)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Converts a 0..3 portal facing index (0=North, 1=East, 2=South, 3=West) to the arch span axis.
     * A portal facing North/South (0 or 2) spans along X; facing East/West (1 or 3) spans along Z.
     */
    public static Direction.Axis spanAxisForFacingIndex(int facingIndex) {
        return (Math.floorMod(facingIndex, 4) % 2 == 0) ? Direction.Axis.X : Direction.Axis.Z;
    }

    public static Direction directionFromIndex(int index) {
        return switch (Math.floorMod(index, 4)) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            default -> Direction.WEST;
        };
    }

    public static int indexFromDirection(Direction dir) {
        return switch (dir) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    /**
     * Checks if the 21-block 5x5 interior of a frame (or destination return portal) is clear
     * of solid obstructions (air, replaceable blocks, or existing Ground Bridge teleporter blocks are allowed).
     */
    public static boolean isInteriorClear(LevelReader level, BlockPos baseCenter, Direction.Axis spanAxis) {
        Block teleporter = ModBlocks.GROUND_BRIDGE_TELEPORTER.get();
        for (int[] off : INTERIOR_OFFSETS_2D) {
            BlockPos p = offset2D(baseCenter, spanAxis, off[0], off[1]);
            BlockState state = level.getBlockState(p);
            if (!state.isAir() && !state.canBeReplaced() && !state.is(teleporter)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Computes a safe surface Y coordinate when the Leveler Data Core is installed.
     */
    public static int findLevelerY(ServerLevel destLevel, int x, int hintY, int z, Direction.Axis spanAxis) {
        int minY = destLevel.getMinBuildHeight() + 2;
        int maxY = destLevel.getMaxBuildHeight() - 7;
        int clamped = Math.clamp(hintY, minY, maxY);

        // Search outward from hintY for the closest solid floor with clear 5x5 portal space above it
        for (int delta = 0; delta <= 96; delta++) {
            for (int sign : new int[]{1, -1}) {
                if (delta == 0 && sign == -1) continue;
                int y = clamped + delta * sign;
                if (y < minY || y > maxY) continue;
                BlockPos floor = new BlockPos(x, y - 1, z);
                if (!destLevel.getBlockState(floor).isAir()
                        && isInteriorClear(destLevel, new BlockPos(x, y - 1, z), spanAxis)) {
                    return y;
                }
            }
        }
        return clamped;
    }

    /**
     * Spawns or refreshes all 21 blocks of a 5x5 Ground Bridge portal.
     *
     * @param level         Target world
     * @param baseCenter    Bottom-center block (for a framed portal: the bottom-center frame block;
     *                      for a freestanding return portal at destY: {@code (destX, destY - 1, destZ)})
     * @param facingIndex   0=North, 1=East, 2=South, 3=West
     * @param returnPortal  true if this is the destination Return Portal
     * @param spaceBridge   true if upgraded with Space Bridge Core (renders cyan vortex)
     * @param panelPos      GlobalPos of the controlling Ground Bridge Control Panel
     */
    public static void spawnOrRefreshPortal(
            Level level,
            BlockPos baseCenter,
            int facingIndex,
            boolean returnPortal,
            boolean spaceBridge,
            GlobalPos panelPos
    ) {
        Direction.Axis spanAxis = spanAxisForFacingIndex(facingIndex);
        Block teleporterBlock = ModBlocks.GROUND_BRIDGE_TELEPORTER.get();

        for (int[] off : INTERIOR_OFFSETS_2D) {
            boolean isCenter = (off[0] == 0 && off[1] == 3);
            BlockPos p = offset2D(baseCenter, spanAxis, off[0], off[1]);
            BlockState existing = level.getBlockState(p);
            int prevTicks = 0;

            if (existing.is(teleporterBlock)) {
                BlockEntity be = level.getBlockEntity(p);
                if (be instanceof GroundBridgeTeleporterBlockEntity teleBe) {
                    prevTicks = teleBe.getTicks();
                }
            } else if (!existing.isAir() && !existing.canBeReplaced()) {
                continue;
            }

            BlockState desired = teleporterBlock.defaultBlockState()
                    .setValue(GroundBridgeTeleporterBlock.SPAN_AXIS, spanAxis)
                    .setValue(GroundBridgeTeleporterBlock.CENTER, isCenter)
                    .setValue(GroundBridgeTeleporterBlock.RETURN_PORTAL, returnPortal)
                    .setValue(GroundBridgeTeleporterBlock.SPACE_BRIDGE, spaceBridge);

            if (!existing.equals(desired)) {
                level.setBlock(p, desired, Block.UPDATE_CLIENTS);
            }

            BlockEntity be = level.getBlockEntity(p);
            if (be instanceof GroundBridgeTeleporterBlockEntity teleBe) {
                teleBe.refreshFromPanel(panelPos, facingIndex, prevTicks);
            }
        }
    }

    public static BlockPos offset2D(BlockPos base, Direction.Axis spanAxis, int lateral, int up) {
        return spanAxis == Direction.Axis.X
                ? base.offset(lateral, up, 0)
                : base.offset(0, up, lateral);
    }

    private GroundBridgeMultiblock() {}
}
