package net.silvertide.pa_reverie.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.BackfillJob;
import net.silvertide.pa_reverie.support.BackfillPlan;
import net.silvertide.pa_reverie.support.CarriedEarth;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.player_abilities.api.AbilityTickJobs;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public final class BackfillAbility extends HarvestAbility {
    private static final int COOLDOWN_TICKS = 20;

    private final Map<ServerPlayer, BackfillJob> lastJobByPlayer = new WeakHashMap<>();

    @Override
    public AbilityUseType getUseType() {
        return AbilityUseType.INSTANT;
    }

    @Override
    public int getCooldownTicks(int level) {
        return COOLDOWN_TICKS;
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        return jobToTakeBack(player).isPresent() || reasonItCannotBuild(player, level).isEmpty();
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return reasonItCannotBuild(player, level)
                .map(reason -> Component.translatable("message.pa_reverie." + reason))
                .orElse(null);
    }

    private static Optional<String> reasonItCannotBuild(ServerPlayer player, int level) {
        BackfillPlan plan = planFor(player, level);
        if (plan.blocks().isEmpty()) {
            return Optional.of("backfill_nothing_to_fill");
        }
        if (CarriedEarth.count(player, plan.mayUseFallingEarth()) == 0) {
            return Optional.of(plan.mayUseFallingEarth() ? "backfill_needs_earth" : "backfill_needs_firm_earth");
        }
        return GritPayment.mostBlocksAffordable(player, ServerConfigs.BACKFILL_GRIT_PER_BLOCK.get()) > 0
                ? Optional.empty() : Optional.of("backfill_needs_grit");
    }

    @Override
    public void onUse(ServerPlayer player, int level) {
        Optional<BackfillJob> jobToTakeBack = jobToTakeBack(player);
        if (jobToTakeBack.isPresent()) {
            jobToTakeBack.get().takeBack(player);
            return;
        }
        BackfillJob job = new BackfillJob(player, planFor(player, level));
        lastJobByPlayer.put(player, job);
        if (job.placeFirstWaveLiftingThePlayer(player)) {
            AbilityTickJobs.schedule(player, BackfillJob.TICKS_BETWEEN_WAVES, job::placeNextWave);
        }
    }

    private Optional<BackfillJob> jobToTakeBack(ServerPlayer player) {
        return Optional.ofNullable(lastJobByPlayer.get(player))
                .filter(job -> player.isSecondaryUseActive()
                        && job.canBeTakenBackByAimingAt(player,
                                raycastBlock(player, BackfillPlan.AIM_REACH_BLOCKS)));
    }

    private static BackfillPlan planFor(ServerPlayer player, int level) {
        return BackfillPlan.aimedBy(player, level,
                ReverieAbilities.GRIT.get().surveys().surveyToBackfill(player));
    }
}
