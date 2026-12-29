package net.silvertide.pa_reverie.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.silvertide.pa_reverie.aura.RainDanceAura;
import net.silvertide.pa_reverie.registry.ReverieAuras;
import net.silvertide.player_abilities.api.AbilityUseType;
import net.silvertide.player_abilities.api.aura.AuraAPI;

public final class RainDanceAbility extends HarvestAbility {
    private static final int COOLDOWN_SECONDS = 1800;
    private static final int[] DURATION_SECONDS_BY_LEVEL = {20, 30, 40};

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
        return AbilityUseType.CHARGED;
    }

    @Override
    public int getUseTicks(int level) {
        return 20;
    }

    @Override
    public int getCooldownTicks(int level) {
        return COOLDOWN_SECONDS * TICKS_PER_SECOND;
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        return isAlreadyBeingUsedBy(player) || RainDanceAura.hasFieldAround(player.level(), player.blockPosition(),
                RainDanceAura.radiusForLevel(level));
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return Component.translatable("message.pa_reverie.rain_dance_no_field");
    }

    @Override
    public void onUseReleased(ServerPlayer player, int level) {
        AuraAPI.start(player, ReverieAuras.RAIN_DANCE.get(),
                byLevel(level, DURATION_SECONDS_BY_LEVEL) * TICKS_PER_SECOND, level);
    }
}
