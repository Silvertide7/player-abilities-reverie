package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;

import java.util.function.Predicate;

public final class CubeShell {

    private CubeShell() {
    }

    public static void visitUntilDone(BlockPos center, int radius, int mostBlocksUpOrDown,
                                      Predicate<BlockPos.MutableBlockPos> visitAndKeepGoing) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int verticalReach = Math.min(radius, mostBlocksUpOrDown);
        for (int dy = -verticalReach; dy <= verticalReach; dy++) {
            boolean onTopOrBottomFace = Math.abs(dy) == radius;
            for (int dx = -radius; dx <= radius; dx++) {
                if (onTopOrBottomFace || Math.abs(dx) == radius) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (!visitAndKeepGoing.test(cursor.set(center.getX() + dx, center.getY() + dy,
                                center.getZ() + dz))) {
                            return;
                        }
                    }
                } else if (!visitAndKeepGoing.test(cursor.set(center.getX() + dx, center.getY() + dy,
                        center.getZ() - radius))
                        || !visitAndKeepGoing.test(cursor.set(center.getX() + dx, center.getY() + dy,
                        center.getZ() + radius))) {
                    return;
                }
            }
        }
    }
}
