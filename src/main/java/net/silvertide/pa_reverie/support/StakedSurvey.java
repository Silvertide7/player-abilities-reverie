package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.silvertide.pa_reverie.ability.GritAbility;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.stream.Stream;

final class StakedSurvey {
    final BoundingBox box;
    final List<ItemStack> finds = new ArrayList<>();
    final Queue<BlockPos> crumblingBlocks = new ArrayDeque<>();
    BlockPos posThatClearsItIfTappedAgain;
    BlockPos looseBlock;
    int serverTickLooseBlockSettles;
    boolean lastBlocksWereTried;
    boolean isCrumbling;
    int blocksDug;
    private int blocksUndermined;
    private BlockPos lastBlockFoundToDig;
    private boolean hasHadSomethingToDig;
    private boolean wasClearAtLastCheck;

    StakedSurvey(ServerLevel level, BoundingBox box) {
        this.box = box;
        hasHadSomethingToDig = hasSomethingToDig(level);
    }

    void countDugBlock() {
        blocksDug++;
        hasHadSomethingToDig = true;
    }

    void countUnderminedBlock() {
        blocksUndermined++;
        hasHadSomethingToDig = true;
    }

    FinishedSurvey finished() {
        return new FinishedSurvey(blocksDug + blocksUndermined, blocksDug);
    }

    boolean hasStayedClearSinceLastCheck(ServerLevel level) {
        boolean wasAlreadyClear = wasClearAtLastCheck;
        wasClearAtLastCheck = hasHadSomethingToDig && !hasSomethingToDig(level) && !hasBlocksFallingThrough(level);
        return wasClearAtLastCheck && wasAlreadyClear;
    }

    Stream<BlockPos> blocksLeft(ServerLevel level) {
        return BlockPos.betweenClosedStream(box).filter(pos -> isStillToDig(level, pos)).map(BlockPos::immutable);
    }

    private boolean hasSomethingToDig(ServerLevel level) {
        if (lastBlockFoundToDig == null || !isStillToDig(level, lastBlockFoundToDig)) {
            lastBlockFoundToDig = blocksLeft(level).findFirst().orElse(null);
        }
        return lastBlockFoundToDig != null;
    }

    private boolean hasBlocksFallingThrough(ServerLevel level) {
        return !level.getEntitiesOfClass(FallingBlockEntity.class, AABB.of(box)).isEmpty();
    }

    private static boolean isStillToDig(ServerLevel level, BlockPos pos) {
        return !level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
                || level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS);
    }
}
