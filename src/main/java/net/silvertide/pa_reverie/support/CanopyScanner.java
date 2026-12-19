package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Collections;
import java.util.Comparator;
import java.util.Set;

public final class CanopyScanner {

    public enum Result { SUCCESS, NOT_A_TREE, OUT_OF_REACH }

    public record CanopyTop(Result result, BlockPos top) {
        private static CanopyTop failure(Result result) {
            return new CanopyTop(result, null);
        }
    }

    private static final int CANOPY_GAP_TOLERANCE = 2;
    private static final int LARGEST_TREE_LOGS_WALKED_TO_FIND_CROWN = 256;

    private CanopyScanner() {}

    public static CanopyTop findCanopyTop(ServerLevel level, BlockPos hit, int climbCap) {
        int maxY = Math.min(hit.getY() + climbCap, level.getMaxBuildHeight() - 1);
        BlockPos highestLog = highestLogOfTreeOrHit(level, hit);
        CanopyTop topAboveHighestLog = climbColumn(level, highestLog, maxY);
        if (topAboveHighestLog.result() == Result.SUCCESS || highestLog.equals(hit)) {
            return topAboveHighestLog;
        }
        return climbColumn(level, hit, maxY);
    }

    private static CanopyTop climbColumn(ServerLevel level, BlockPos climbStart, int maxY) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        boolean sawNaturalLeaf = false;
        boolean canopyEnded = false;
        BlockPos highest = climbStart.immutable();
        int consecutiveAir = 0;
        for (int y = climbStart.getY(); y <= maxY; y++) {
            cursor.set(climbStart.getX(), y, climbStart.getZ());
            BlockState state = level.getBlockState(cursor);
            if (state.is(BlockTags.LOGS)) {
                highest = cursor.immutable();
                consecutiveAir = 0;
            } else if (state.is(BlockTags.LEAVES)) {
                highest = cursor.immutable();
                consecutiveAir = 0;
                if (isNaturalLeaf(state)) {
                    sawNaturalLeaf = true;
                }
            } else {
                consecutiveAir++;
                if (consecutiveAir > CANOPY_GAP_TOLERANCE) {
                    canopyEnded = true;
                    break;
                }
            }
        }
        if (!canopyEnded) {
            return CanopyTop.failure(Result.OUT_OF_REACH);
        }
        if (!sawNaturalLeaf) {
            return CanopyTop.failure(Result.NOT_A_TREE);
        }
        return new CanopyTop(Result.SUCCESS, highest);
    }

    private static BlockPos highestLogOfTreeOrHit(ServerLevel level, BlockPos hit) {
        if (!level.getBlockState(hit).is(BlockTags.LOGS)) {
            return hit;
        }
        Set<BlockPos> logs = TreeScanner.collectConnectedLogs(level, hit,
                LARGEST_TREE_LOGS_WALKED_TO_FIND_CROWN + 1, TreeScanner.FACE_EDGE_AND_CORNER_NEIGHBORS);
        if (logs.size() > LARGEST_TREE_LOGS_WALKED_TO_FIND_CROWN) {
            return hit;
        }
        return Collections.max(logs, Comparator.comparingInt(BlockPos::getY));
    }

    private static boolean isNaturalLeaf(BlockState state) {
        if (!state.hasProperty(BlockStateProperties.PERSISTENT)) {
            return true;
        }
        return !state.getValue(BlockStateProperties.PERSISTENT);
    }
}
