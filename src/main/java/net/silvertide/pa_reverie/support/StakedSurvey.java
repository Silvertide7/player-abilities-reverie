package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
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
    BuriedFossil fossil;
    boolean hasHeldAFossil;
    int blocksDug;
    private int blocksThatPayNoBonus;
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

    void countBlockThatPaysNoBonus() {
        blocksThatPayNoBonus++;
        hasHadSomethingToDig = true;
    }

    int blocksCleared() {
        return blocksDug + blocksThatPayNoBonus;
    }

    FinishedSurvey finished() {
        return new FinishedSurvey(blocksCleared(), blocksDug);
    }

    boolean hasSomethingToLose() {
        return fossil != null || !finds.isEmpty();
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

    private boolean isStillToDig(ServerLevel level, BlockPos pos) {
        boolean isInALoadedChunk = level.hasChunk(
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        return !isFragile(pos) && (!isInALoadedChunk || level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS));
    }

    boolean canCrumble(ServerLevel level, BlockPos pos) {
        return isNaturalEarth(level, pos) && !isFragile(pos);
    }

    boolean isFragile(BlockPos pos) {
        return fossil != null && fossil.fragileBlocks.contains(pos);
    }

    static boolean isNaturalEarth(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(GritAbility.GRIT_BLOCKS) && !PlacedBlocks.isPlaced(level, pos);
    }

    static boolean isExposedOnceDug(ServerLevel level, BlockPos pos, BlockPos dugPos) {
        return Direction.stream().map(pos::relative)
                .anyMatch(side -> side.equals(dugPos) || !level.getBlockState(side).canOcclude());
    }
}
