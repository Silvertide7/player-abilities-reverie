package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

import java.util.List;
import java.util.Optional;

public final class ExcavateJob {

    public static final int PROCESS_INTERVAL_TICKS = 4;
    private static final int TARGET_DURATION_TICKS = 40;
    private static final int TARGET_WAVE_COUNT = TARGET_DURATION_TICKS / PROCESS_INTERVAL_TICKS;
    private static final int MAX_BLOCKS_PER_WAVE = 16;
    private static boolean waveInProgress;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final List<BlockPos> positions;
    private final boolean teleportDropsToPlayer;
    private final Optional<BoundingBox> surveyBeingDug;
    private int nextIndex = 0;
    private final GritPayment payment;

    public ExcavateJob(ServerPlayer player, List<BlockPos> positions, boolean teleportDropsToPlayer) {
        this.player = player;
        this.level = player.serverLevel();
        this.positions = positions;
        this.teleportDropsToPlayer = teleportDropsToPlayer;
        this.surveyBeingDug = stakedSurvey();
        this.payment = new GritPayment(ServerConfigs.EXCAVATE_GRIT_PER_BLOCK.get());
    }

    public static boolean isWaveInProgress() {
        return waveInProgress;
    }

    public static boolean isHoldingAShovel(ServerPlayer player) {
        return player.getMainHandItem().is(ItemTags.SHOVELS);
    }

    public boolean processWave() {
        if (!isPlayerStillValid() || hasSurveyBeingDugEnded()) {
            return false;
        }
        waveInProgress = true;
        try {
            return digWaveAndReportBlocksRemain();
        } finally {
            waveInProgress = false;
        }
    }

    private boolean digWaveAndReportBlocksRemain() {
        int blocksThisWave = Math.clamp((positions.size() + TARGET_WAVE_COUNT - 1) / TARGET_WAVE_COUNT,
                1, MAX_BLOCKS_PER_WAVE);
        for (int i = 0; i < blocksThisWave && !isDone(); i++) {
            if (!payment.canPayForABlock(player)) {
                return false;
            }
            digNextBlock();
        }
        return !isDone();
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

    private void digNextBlock() {
        BlockPos pos = positions.get(nextIndex++);
        if (canDig(level, pos) && PlayerBlockBreaker.destroyAsPlayerSparingTheTool(player, pos, teleportDropsToPlayer)) {
            payment.payForABlock(player);
            ReverieAbilities.GRIT.get().surveys().countBlockThatPaysNoBonus(player, pos);
        }
    }
}
