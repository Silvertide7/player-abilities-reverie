package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class SurveyBox {

    private SurveyBox() {
    }

    public static BoundingBox between(BlockPos corner, BlockPos oppositeCorner, int blocksBelowTheCorners) {
        BoundingBox box = BoundingBox.fromCorners(corner, oppositeCorner);
        return new BoundingBox(box.minX(), box.minY() - blocksBelowTheCorners, box.minZ(),
                box.maxX(), box.maxY(), box.maxZ());
    }

    public static int blocksIn(BoundingBox box) {
        long blocks = (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
        return (int) Math.min(Integer.MAX_VALUE, blocks);
    }

    public static int clampDepth(int blocksBelowTheCorners, int mostBlocks) {
        return Mth.clamp(blocksBelowTheCorners, 0, mostBlocks - 1);
    }
}
