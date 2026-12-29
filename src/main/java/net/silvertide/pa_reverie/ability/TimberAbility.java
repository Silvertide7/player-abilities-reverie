package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.TimberJob;
import net.silvertide.pa_reverie.support.TreeScanner;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResourceAmount;
import net.silvertide.player_abilities.api.AbilityResourceCost;
import net.silvertide.player_abilities.api.AbilityTickJobs;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.Optional;
import java.util.Set;

public final class TimberAbility extends HarvestAbility {

    private record TargetedTree(BlockPos targetedLog, Set<BlockPos> logs) {
    }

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
        return byLevel(level,
                ServerConfigs.TIMBER_COOLDOWN_SECONDS_LEVEL_1.get(),
                ServerConfigs.TIMBER_COOLDOWN_SECONDS_LEVEL_2.get(),
                ServerConfigs.TIMBER_COOLDOWN_SECONDS_LEVEL_3.get()) * TICKS_PER_SECOND;
    }

    @Override
    public int adjustCooldownTicks(ServerPlayer player, int level, int resolvedTicks) {
        if (!(AbilityAPI.getUseData(player) instanceof TargetedTree tree)) {
            return resolvedTicks;
        }
        double cooldownFraction = Math.clamp(tree.logs().size() / (double) levelMaxLogs(level),
                ServerConfigs.TIMBER_MIN_COOLDOWN_FRACTION.get(), 1.0);
        return (int) (resolvedTicks * cooldownFraction);
    }

    @Override
    public int adjustMaxCharges(ServerPlayer player, int level, int resolvedCharges) {
        return resolvedCharges + (int) player.getAttributeValue(ReverieAttributes.FELLING_BLOW_CHARGES);
    }

    @Override
    public Optional<AbilityResourceCost> getResourceCost(int level) {
        return Optional.of(new AbilityResourceCost(ReverieAbilities.FELLERS_MOMENTUM.get(),
                AbilityResourceAmount.FULL, AbilityResourceAmount.FULL));
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        ServerLevel serverLevel = player.serverLevel();
        BlockPos targetedBlock = raycastBlock(player, player.blockInteractionRange());
        if (targetedBlock == null || !serverLevel.getBlockState(targetedBlock).is(BlockTags.LOGS)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.timber_no_tree");
            return false;
        }
        if (player.blockActionRestricted(serverLevel, targetedBlock, player.gameMode.getGameModeForPlayer())
                || !serverLevel.mayInteract(player, targetedBlock)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.timber_protected");
            return false;
        }
        if (!player.getMainHandItem().is(ItemTags.AXES)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.timber_no_axe");
            return false;
        }
        if (TimberJob.isAxeAboutToBreak(player.getMainHandItem())) {
            AbilityAPI.setUseData(player, "message.pa_reverie.timber_axe_worn");
            return false;
        }
        int largestFellableTreeLogs = levelMaxLogs(level)
                + (int) player.getAttributeValue(ReverieAttributes.FELLING_BLOW_EXTRA_LOGS);
        Set<BlockPos> logs = TreeScanner.collectConnectedLogs(serverLevel, targetedBlock,
                largestFellableTreeLogs + 1, TreeScanner.FACE_EDGE_AND_CORNER_NEIGHBORS);
        if (logs.size() > largestFellableTreeLogs) {
            AbilityAPI.setUseData(player, "message.pa_reverie.timber_too_large");
            return false;
        }
        if (!TreeScanner.isValidGrownTree(serverLevel, logs)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.timber_not_living");
            return false;
        }
        AbilityAPI.setUseData(player, new TargetedTree(targetedBlock, logs));
        return true;
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return AbilityAPI.getUseData(player) instanceof String failureKey
                ? Component.translatable(failureKey)
                : Component.translatable("message.pa_reverie.timber_no_tree");
    }

    @Override
    public void onUse(ServerPlayer player, int level) {
        if (!(AbilityAPI.getUseData(player) instanceof TargetedTree tree)) {
            return;
        }
        ServerLevel serverLevel = player.serverLevel();
        player.swing(InteractionHand.MAIN_HAND, true);
        serverLevel.playSound(null, tree.targetedLog(),
                SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.PLAYERS, 1.0f, 0.6f);
        TimberJob job = new TimberJob(player, tree.logs(),
                serverLevel.getBlockState(tree.targetedLog()).getBlock(),
                ServerConfigs.TIMBER_FELL_DURATION_TICKS.get(),
                level >= ServerConfigs.TIMBER_DELIVER_LOGS_MIN_LEVEL.get());
        AbilityTickJobs.schedule(player, TimberJob.PROCESS_INTERVAL_TICKS, serverPlayer -> {
            boolean logsRemain = job.processWave();
            if (!logsRemain) {
                if (job.finishedWithoutInterruption()) {
                    refundMomentum(serverPlayer);
                }
                clearTargetedTreeSoLaterCooldownsAreUnscaled(serverPlayer, tree);
            }
            return logsRemain;
        });
    }

    private static int levelMaxLogs(int level) {
        return byLevel(level,
                ServerConfigs.TIMBER_MAX_LOGS_LEVEL_1.get(),
                ServerConfigs.TIMBER_MAX_LOGS_LEVEL_2.get(),
                ServerConfigs.TIMBER_MAX_LOGS_LEVEL_3.get());
    }

    private static void clearTargetedTreeSoLaterCooldownsAreUnscaled(ServerPlayer player, TargetedTree tree) {
        if (AbilityAPI.getUseData(player) == tree) {
            AbilityAPI.setUseData(player, null);
        }
    }

    private static void refundMomentum(ServerPlayer player) {
        AbilityAPI.addResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(),
                (int) player.getAttributeValue(ReverieAttributes.FELLING_BLOW_REFUND));
    }
}
