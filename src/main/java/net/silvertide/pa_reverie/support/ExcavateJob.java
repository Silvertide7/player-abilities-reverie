package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class ExcavateJob {

    public static final int PROCESS_INTERVAL_TICKS = 4;
    private static final int TARGET_DURATION_TICKS = 40;
    private static final int TARGET_WAVE_COUNT = TARGET_DURATION_TICKS / PROCESS_INTERVAL_TICKS;
    private static final int MAX_BLOCKS_PER_WAVE = 16;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final List<BlockPos> positions;
    private final boolean teleportDropsToPlayer;
    private int nextIndex = 0;

    public ExcavateJob(ServerPlayer player, ServerLevel level, List<BlockPos> positions,
            boolean teleportDropsToPlayer) {
        this.player = player;
        this.level = level;
        this.positions = positions;
        this.teleportDropsToPlayer = teleportDropsToPlayer;
    }

    public boolean processWave() {
        if (!isPlayerStillValid()) {
            return false;
        }
        int blocksThisWave = Math.clamp((positions.size() + TARGET_WAVE_COUNT - 1) / TARGET_WAVE_COUNT,
                1, MAX_BLOCKS_PER_WAVE);
        for (int i = 0; i < blocksThisWave && !isDone(); i++) {
            processOne();
        }
        return !isDone();
    }

    private boolean isDone() {
        return nextIndex >= positions.size();
    }

    private boolean isPlayerStillValid() {
        return player.isAlive() && !player.hasDisconnected() && player.serverLevel() == level;
    }

    private void processOne() {
        BlockPos pos = positions.get(nextIndex++);
        if (ExcavateVolume.isExcavatable(level, pos)) {
            PlayerBlockBreaker.destroyAsPlayerSparingTheTool(player, pos, teleportDropsToPlayer);
        }
    }
}
