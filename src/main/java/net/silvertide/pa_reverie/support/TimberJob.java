package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class TimberJob {

    public static final int PROCESS_INTERVAL_TICKS = 2;
    private static final int DURABILITY_LEFT_ON_AXE_WHEN_FELLING_STOPS = 1;
    private static boolean fellingWaveInProgress = false;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final ItemStack axe;
    private final Block logBlock;
    private final List<BlockPos> logsFromTopDown;
    private final int logsPerWave;
    private final boolean deliverLogsToPlayer;
    private int nextIndex = 0;

    public TimberJob(ServerPlayer player, Set<BlockPos> logs, Block logBlock, int fellDurationTicks,
                     boolean deliverLogsToPlayer) {
        this.player = player;
        this.level = player.serverLevel();
        this.axe = player.getMainHandItem();
        this.logBlock = logBlock;
        this.deliverLogsToPlayer = deliverLogsToPlayer;
        this.logsFromTopDown = logs.stream()
                .sorted(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed())
                .toList();
        int waveCount = Math.max(1, fellDurationTicks / PROCESS_INTERVAL_TICKS);
        this.logsPerWave = Math.max(1, (logsFromTopDown.size() + waveCount - 1) / waveCount);
    }

    public static boolean isFellingWaveInProgress() {
        return fellingWaveInProgress;
    }

    public boolean processWave() {
        fellingWaveInProgress = true;
        try {
            return fellWaveAndReportLogsRemain();
        } finally {
            fellingWaveInProgress = false;
        }
    }

    public boolean finishedWithoutInterruption() {
        return nextIndex >= logsFromTopDown.size();
    }

    private boolean fellWaveAndReportLogsRemain() {
        for (int i = 0; i < logsPerWave && nextIndex < logsFromTopDown.size(); i++) {
            if (!canKeepFelling()) {
                return false;
            }
            fellIfStillSameLog(logsFromTopDown.get(nextIndex++));
        }
        return nextIndex < logsFromTopDown.size();
    }

    private boolean canKeepFelling() {
        return player.isAlive()
                && !player.hasDisconnected()
                && player.serverLevel() == level
                && !axe.isEmpty()
                && player.getMainHandItem() == axe
                && !isAxeAboutToBreak(axe);
    }

    public static boolean isAxeAboutToBreak(ItemStack axe) {
        return axe.isDamageableItem()
                && axe.getMaxDamage() - axe.getDamageValue() <= DURABILITY_LEFT_ON_AXE_WHEN_FELLING_STOPS;
    }

    private void fellIfStillSameLog(BlockPos pos) {
        if (level.getBlockState(pos).is(logBlock)) {
            PlayerBlockBreaker.destroyAsPlayer(player, pos, deliverLogsToPlayer);
        }
    }
}
