package net.silvertide.pa_reverie.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.silvertide.pa_reverie.support.BurrowDive;
import net.silvertide.pa_reverie.support.BurrowPath;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.config.AbilityConfigs;
import net.silvertide.player_abilities.api.AbilityTickJobs;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BurrowAbility extends HarvestAbility {
    private static final int[] COOLDOWN_SECONDS_BY_LEVEL = {10, 8, 6};
    private static final int COOLDOWN_TICKS_WITHOUT_GOING_UNDER = 40;
    private static final double[] BLOCKS_PER_SECOND_BY_LEVEL = {6.0, 7.0, 8.0};

    private final Map<UUID, BurrowDive> diveByPlayer = new HashMap<>();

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
        return byLevel(level, COOLDOWN_SECONDS_BY_LEVEL) * TICKS_PER_SECOND;
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        return isDiving(player) || !player.isPassenger() && !player.isShiftKeyDown() && !BurrowDive.cannotFall(player)
                && BurrowDive.canPayForASecond(player) && hasEarthToDiveInto(player);
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        if (player.isPassenger()) {
            return Component.translatable("message.pa_reverie.burrow_while_riding");
        }
        if (player.isShiftKeyDown()) {
            return Component.translatable("message.pa_reverie.burrow_while_sneaking");
        }
        return BurrowDive.canPayForASecond(player)
                ? Component.translatable("message.pa_reverie.burrow_no_earth")
                : BurrowDive.needsGritMessage(player);
    }

    @Override
    public void onUse(ServerPlayer player, int level) {
        if (isDiving(player)) {
            diveByPlayer.get(player.getUUID()).stop();
            return;
        }
        double blocksPerSecond = BLOCKS_PER_SECOND_BY_LEVEL[Math.clamp(level, 1, getMaxLevel()) - 1];
        diveByPlayer.put(player.getUUID(), new BurrowDive(player, blocksPerSecond));
        AbilityTickJobs.schedule(player, 1, this::allowASecondPressToStop);
        AbilityTickJobs.schedule(player, 1, diver -> tickDive(diver, level));
    }

    public boolean tickDive(ServerPlayer player, int level) {
        BurrowDive dive = diveByPlayer.get(player.getUUID());
        if (dive == null || dive.tickAndReportStillDiving()) {
            return dive != null;
        }
        forgetDive(player);
        if (!player.isCreative()) {
            AbilityAPI.setCooldown(player, this, dive.hasBeenUnderground()
                    ? AbilityConfigs.cooldownTicks(player, this, level) : COOLDOWN_TICKS_WITHOUT_GOING_UNDER);
        }
        return false;
    }

    public void forgetDive(ServerPlayer player) {
        BurrowDive dive = diveByPlayer.remove(player.getUUID());
        if (dive != null) {
            dive.stopFalling();
        }
    }

    public boolean isDiving(ServerPlayer player) {
        return diveByPlayer.containsKey(player.getUUID());
    }

    private boolean allowASecondPressToStop(ServerPlayer player) {
        AbilityAPI.setCooldown(player, this, 0);
        return false;
    }

    private static boolean hasEarthToDiveInto(ServerPlayer player) {
        return !player.onGround() || BurrowPath.findDiveDirection(player, BurrowPath.DIVE_REACH_BLOCKS).isPresent();
    }
}
