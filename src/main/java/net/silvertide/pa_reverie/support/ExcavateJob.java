package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.ExcavateAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;
import java.util.Optional;

public final class ExcavateJob {

    public static final int PROCESS_INTERVAL_TICKS = 4;
    private static final int TARGET_DURATION_TICKS = 40;
    private static final int TARGET_WAVE_COUNT = TARGET_DURATION_TICKS / PROCESS_INTERVAL_TICKS;
    private static final int MAX_BLOCKS_PER_WAVE = 16;
    private static final TagKey<Block> BOULDERS =
            TagKey.create(Registries.BLOCK, PAReverie.id("excavate_boulders"));
    private static final double BOULDER_COST_MULTIPLIER = 2;
    private static boolean waveInProgress;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final List<BlockPos> positions;
    private final boolean teleportDropsToPlayer;
    private final Optional<BoundingBox> surveyBeingDug;
    private final boolean breaksBoulders;
    private int nextIndex = 0;
    private boolean hasReachedTheBoulders;
    private final GritPayment payment = new GritPayment();

    public ExcavateJob(ServerPlayer player, List<BlockPos> positions, boolean teleportDropsToPlayer) {
        this.player = player;
        this.level = player.serverLevel();
        this.positions = positions;
        this.teleportDropsToPlayer = teleportDropsToPlayer;
        this.surveyBeingDug = stakedSurvey();
        this.breaksBoulders = canBreakBouldersInASurvey(player);
    }

    public static boolean canBreakBouldersInASurvey(ServerPlayer player) {
        return player.getAttributeValue(ReverieAttributes.EXCAVATE_BOULDER_BREAKER) >= 1
                && ReverieAbilities.GRIT.get().surveys().surveyOf(player).isPresent();
    }

    public static boolean isWaveInProgress() {
        return waveInProgress;
    }

    public static boolean isHoldingAShovel(ServerPlayer player) {
        return player.getMainHandItem().is(ItemTags.SHOVELS);
    }

    public boolean processWave() {
        boolean blocksRemain = isPlayerStillValid() && !hasSurveyBeingDugEnded() && digWaveAndReportBlocksRemain();
        if (surveyBeingDug.isPresent()) {
            ReverieAbilities.GRIT.get().surveys().holdOpenWhileExcavating(player, blocksRemain);
        }
        return blocksRemain;
    }

    private boolean digWaveAndReportBlocksRemain() {
        waveInProgress = true;
        try {
            if (!digWaveUnlessGritRunsOut()) {
                return false;
            }
        } finally {
            waveInProgress = false;
        }
        if (isDone() && surveyBeingDug.isPresent()) {
            ReverieAbilities.GRIT.get().surveys().rememberItWasExcavated(player);
            refundIfTheSurveyIsSweptClean();
        }
        return !isDone();
    }

    private boolean digWaveUnlessGritRunsOut() {
        int blocksThisWave = Math.clamp((positions.size() + TARGET_WAVE_COUNT - 1) / TARGET_WAVE_COUNT,
                1, MAX_BLOCKS_PER_WAVE);
        int blocksTried = 0;
        while (blocksTried < blocksThisWave && !isDone()) {
            BlockPos pos = positions.get(nextIndex);
            if (canBreak(pos)) {
                refundTheEarthBeforeTheFirstBoulder(pos);
                if (!payment.canPay(player, gritCost(player, pos))) {
                    return false;
                }
                digAndPay(pos);
                blocksTried++;
            }
            nextIndex++;
        }
        return true;
    }

    private boolean canBreak(BlockPos pos) {
        return canDig(level, pos) || breaksBoulders && canBreakBoulder(level, pos);
    }

    private void refundTheEarthBeforeTheFirstBoulder(BlockPos pos) {
        if (hasReachedTheBoulders || canDig(level, pos)) {
            return;
        }
        hasReachedTheBoulders = true;
        refundIfTheSurveyIsSweptClean();
        payment.forgetGritSpent();
    }

    private void refundIfTheSurveyIsSweptClean() {
        double shareRefunded = player.getAttributeValue(ReverieAttributes.EXCAVATE_CLEAN_SWEEP);
        if (shareRefunded <= 0 || !ReverieAbilities.GRIT.get().surveys().hasNothingLeftToDig(player)) {
            return;
        }
        int gritRefunded = payment.refund(player, shareRefunded);
        if (gritRefunded > 0) {
            AbilityAPI.showMessage(player,
                    Component.translatable("message.pa_reverie.excavate_clean_sweep", gritRefunded));
        }
    }

    public static double gritCost(ServerPlayer player, BlockPos pos) {
        double gritPerBlock = ExcavateAbility.gritPerBlock(player);
        return ExcavateVolume.isExcavatable(player.serverLevel(), pos) ? gritPerBlock : gritPerBlock * BOULDER_COST_MULTIPLIER;
    }

    public static boolean canBreakBoulder(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && isBoulder(level, pos) && !PlacedBlocks.isPlaced(level, pos)
                && !PlayerBlockBreaker.holdsBackFluid(level, pos);
    }

    private static boolean isBoulder(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BOULDERS) && !state.is(BurrowPocket.SPARED_BLOCKS)
                && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0;
    }

    public static boolean canDig(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && ExcavateVolume.isExcavatable(level, pos)
                && !PlayerBlockBreaker.holdsBackFluid(level, pos);
    }

    private boolean isDone() {
        return nextIndex >= positions.size();
    }

    private boolean isPlayerStillValid() {
        return player.isAlive() && !player.hasDisconnected() && player.serverLevel() == level
                && isHoldingAShovel(player);
    }

    private boolean hasSurveyBeingDugEnded() {
        return surveyBeingDug.isPresent() && !surveyBeingDug.equals(stakedSurvey());
    }

    private Optional<BoundingBox> stakedSurvey() {
        return ReverieAbilities.GRIT.get().surveys().surveyOf(player);
    }

    private void digAndPay(BlockPos pos) {
        double gritCost = gritCost(player, pos);
        boolean isNaturalEarth = StakedSurvey.isNaturalEarth(level, pos);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        double findChance = isNaturalEarth
                ? surveys.findChance(player, pos) * player.getAttributeValue(ReverieAttributes.EXCAVATE_KEEN_SPADE) : 0;
        if (!PlayerBlockBreaker.destroyAsPlayerSparingTheTool(player, pos, teleportDropsToPlayer)) {
            return;
        }
        payment.pay(player, gritCost);
        if (isNaturalEarth) {
            surveys.countBlockThatPaysNoBonus(player, pos);
        }
        surveys.maybeUnearthSomething(player, pos, findChance);
    }
}
