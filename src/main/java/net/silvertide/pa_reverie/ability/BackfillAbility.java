package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.network.LastBackfillPacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.BackfillJob;
import net.silvertide.pa_reverie.support.BackfillPlan;
import net.silvertide.pa_reverie.support.CarriedEarth;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityTickJobs;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public final class BackfillAbility extends HarvestAbility {
    private static final int COOLDOWN_TICKS = 20;
    private static final int TICKS_BETWEEN_CAUSEWAY_STEPS = 2;
    private static final double[] SHARE_OF_GRIT_SAVED_BY_LEVEL = {0.0, 0.2, 0.4};

    private final Map<ServerPlayer, BackfillJob> lastJobByPlayer = new WeakHashMap<>();

    @Override
    public boolean isDisabledInAdventureMode() {
        return true;
    }

    @Override
    public boolean isDisabledInProtectedStructures() {
        return true;
    }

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

    public static double gritPerBlock(Player player) {
        int level = Math.clamp(AbilityAPI.getLevel(player, ReverieAbilities.BACKFILL.get()),
                1, SHARE_OF_GRIT_SAVED_BY_LEVEL.length);
        return ServerConfigs.BACKFILL_GRIT_PER_BLOCK.get() * (1 - SHARE_OF_GRIT_SAVED_BY_LEVEL[level - 1]);
    }

    private Optional<String> reasonItCannotBuild(ServerPlayer player, int level) {
        BackfillPlan plan = planFor(player, level);
        if (isStillPlacingLastJob(player) && plan.shape() != BackfillPlan.Shape.LANDING) {
            return Optional.of("backfill_still_building");
        }
        if (plan.blocks().isEmpty()) {
            return Optional.of(player.isPassenger() ? "backfill_while_riding" : "backfill_nothing_to_fill");
        }
        if (CarriedEarth.count(player, plan.mayUseFallingEarth()) == 0) {
            return Optional.of(plan.mayUseFallingEarth() ? "backfill_needs_earth" : "backfill_needs_firm_earth");
        }
        return GritPayment.mostPaymentsAffordable(player, gritPerBlock(player)) > 0
                ? Optional.empty() : Optional.of("backfill_needs_grit");
    }

    @Override
    public void onUse(ServerPlayer player, int level) {
        Optional<BackfillJob> jobToTakeBack = jobToTakeBack(player);
        if (jobToTakeBack.isPresent()) {
            jobToTakeBack.get().takeBack(player);
            forgetLastBuild(player);
            PacketDistributor.sendToPlayer(player, new LastBackfillPacket(List.of(), false));
            return;
        }
        BackfillPlan plan = planFor(player, level);
        BackfillJob job = new BackfillJob(player, plan);
        boolean blocksRemain = job.placeNextBlocks(player);
        if (!blocksRemain && !job.hasPlacedSomething()) {
            player.displayClientMessage(Component.translatable("message.pa_reverie.backfill_refused"), true);
            return;
        }
        forgetLastBuild(player);
        lastJobByPlayer.put(player, job);
        PacketDistributor.sendToPlayer(player, new LastBackfillPacket(plan.blocks(), false));
        if (blocksRemain) {
            AbilityTickJobs.schedule(player, 1, this::placeNextBlocks);
        } else {
            tellTheBuildHasEnded(player);
        }
        if (job.canBecomeACauseway(player)) {
            AbilityTickJobs.schedule(player, TICKS_BETWEEN_CAUSEWAY_STEPS,
                    serverPlayer -> growCausewayWhileItLasts(serverPlayer, job));
        }
    }

    public boolean placeNextBlocks(ServerPlayer player) {
        BackfillJob lastJob = lastJobByPlayer.get(player);
        boolean blocksRemain = lastJob != null && lastJob.placeNextBlocks(player);
        if (!blocksRemain) {
            tellTheBuildHasEnded(player);
        }
        return blocksRemain;
    }

    private static void tellTheBuildHasEnded(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new LastBackfillPacket(List.of(), true));
    }

    private boolean growCausewayWhileItLasts(ServerPlayer player, BackfillJob job) {
        if (lastJobByPlayer.get(player) != job || !job.canCausewayGrow(player)) {
            return false;
        }
        List<BlockPos> newSteps = job.growCauseway(player);
        if (!newSteps.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new LastBackfillPacket(newSteps, true));
        }
        return true;
    }

    public boolean isLandingSoftlyOnLastBuild(ServerPlayer player) {
        BackfillJob lastJob = lastJobByPlayer.get(player);
        return lastJob != null && player.getAttributeValue(ReverieAttributes.BACKFILL_SOFT_LANDING) >= 1
                && lastJob.isHoldingUp(player);
    }

    public void forgetLastBuild(ServerPlayer player) {
        lastJobByPlayer.remove(player);
    }

    private boolean isStillPlacingLastJob(ServerPlayer player) {
        BackfillJob lastJob = lastJobByPlayer.get(player);
        return lastJob != null && lastJob.isStillPlacing(player);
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
