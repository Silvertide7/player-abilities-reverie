package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAttributes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Stream;

final class StakedSurvey {
    final BoundingBox box;
    final List<ItemStack> finds = new ArrayList<>();
    final boolean hasEnoughEarthForFinds;
    final Optional<SurveySoil> soil;
    final Queue<BlockPos> crumblingBlocks = new ArrayDeque<>();
    BlockPos posThatClearsItIfTappedAgain;
    BlockPos looseBlock;
    int serverTickLooseBlockSettles;
    boolean lastBlocksWereTried;
    boolean isCrumbling;
    boolean isBeingExcavated;
    int blocksDug;
    int jackpots;
    final Set<BlockPos> columnsLoosened = new HashSet<>();
    double looseSecondsEarned;
    long gameTimeItSettles;
    private int blocksThatPayNoBonus;
    private BlockPos lastBlockFoundToDig;
    private boolean hasHadSomethingToDig;
    private boolean wasClearAtLastCheck;

    StakedSurvey(ServerLevel level, BoundingBox box) {
        this.box = box;
        hasHadSomethingToDig = hasSomethingToDig(level);
        List<BlockState> naturalEarth = blocksLeft(level)
                .filter(pos -> level.isLoaded(pos) && isNaturalEarth(level, pos))
                .map(level::getBlockState).toList();
        hasEnoughEarthForFinds = naturalEarth.size() >= ServerConfigs.GRIT_SURVEY_FEWEST_BLOCKS_FOR_FINDS.get();
        soil = SurveySoil.mostCommonIn(naturalEarth);
    }

    double strengthOfSoil(SurveySoil wantedSoil, ServerPlayer player, BlockPos dugPos) {
        return soil.filter(wantedSoil::equals).isPresent()
                && SurveySoil.of(player.serverLevel().getBlockState(dugPos)).equals(soil)
                ? player.getAttributeValue(ReverieAttributes.GRIT_READ_THE_SOIL) : 0;
    }

    void countDugBlock() {
        blocksDug++;
        hasHadSomethingToDig = true;
    }

    void rememberItWasExcavated() {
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

    boolean hasFinds() {
        return !finds.isEmpty();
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
        return !isInALoadedChunk || level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS);
    }

    static boolean isNaturalEarth(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(GritAbility.GRIT_BLOCKS) && !PlacedBlocks.isPlaced(level, pos);
    }
}
