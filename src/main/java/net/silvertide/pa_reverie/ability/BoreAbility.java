package net.silvertide.pa_reverie.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.BoreDig;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityEffect;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BoreAbility extends HarvestAbility {
    private final Map<UUID, BoreDig> digsByPlayer = new HashMap<>();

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
                ServerConfigs.BORE_COOLDOWN_SECONDS_LEVEL_1.get(),
                ServerConfigs.BORE_COOLDOWN_SECONDS_LEVEL_2.get(),
                ServerConfigs.BORE_COOLDOWN_SECONDS_LEVEL_3.get()) * TICKS_PER_SECOND;
    }

    @Override
    public int getMaxCharges(int level) {
        return byLevel(level,
                ServerConfigs.BORE_CHARGES_LEVEL_1.get(),
                ServerConfigs.BORE_CHARGES_LEVEL_2.get(),
                ServerConfigs.BORE_CHARGES_LEVEL_3.get());
    }

    @Override
    public int getEffectDurationTicks(int level) {
        return byLevel(level,
                ServerConfigs.BORE_DURATION_SECONDS_LEVEL_1.get(),
                ServerConfigs.BORE_DURATION_SECONDS_LEVEL_2.get(),
                ServerConfigs.BORE_DURATION_SECONDS_LEVEL_3.get()) * TICKS_PER_SECOND;
    }

    @Override
    public int adjustEffectDurationTicks(ServerPlayer player, int level, int resolvedTicks) {
        return resolvedTicks
                + (int) Math.round(player.getAttributeValue(ReverieAttributes.BORE_EXTRA_SECONDS) * TICKS_PER_SECOND);
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        return player.getMainHandItem().is(ItemTags.PICKAXES) && !digsByPlayer.containsKey(player.getUUID());
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return digsByPlayer.containsKey(player.getUUID())
                ? Component.translatable("message.pa_reverie.bore_already_drilling")
                : Component.translatable("message.pa_reverie.bore_needs_pickaxe");
    }

    @Override
    public void onEffectStart(ServerPlayer player, int level) {
        if (isResumingAfterRelogOrRespawn(player)) {
            AbilityAPI.removeEffect(player, this);
            return;
        }
        double budget = byLevel(level,
                ServerConfigs.BORE_BUDGET_LEVEL_1.get(),
                ServerConfigs.BORE_BUDGET_LEVEL_2.get(),
                ServerConfigs.BORE_BUDGET_LEVEL_3.get())
                + player.getAttributeValue(ReverieAttributes.BORE_EXTRA_BUDGET);
        int radius = ServerConfigs.BORE_RADIUS.get()
                + (int) player.getAttributeValue(ReverieAttributes.BORE_EXTRA_RADIUS);
        boolean deliversToInventory = player.getAttributeValue(ReverieAttributes.BORE_RUBBLE_SACK) > 0;
        boolean deepslateCostsLikeStone = player.getAttributeValue(ReverieAttributes.BORE_DEEPSLATE_SPECIALIZATION) > 0;
        digsByPlayer.put(player.getUUID(), new BoreDig(player, radius, budget,
                ServerConfigs.BORE_HARDEST_BLOCK.get(), deliversToInventory, deepslateCostsLikeStone));
    }

    @Override
    public void onEffectTick(ServerPlayer player, int level, int remainingTicks) {
        BoreDig dig = digsByPlayer.get(player.getUUID());
        if (dig == null) {
            return;
        }
        dig.tick();
        if (dig.isFinished()) {
            AbilityAPI.removeEffect(player, this);
        }
    }

    @Override
    public void onEffectEnd(ServerPlayer player, int level, boolean expired) {
        stopDiggingFor(player);
    }

    public void stopDiggingFor(ServerPlayer player) {
        BoreDig dig = digsByPlayer.remove(player.getUUID());
        if (dig != null) {
            dig.finish();
        }
    }

    private boolean isResumingAfterRelogOrRespawn(ServerPlayer player) {
        AbilityEffect effect = AbilityAPI.getActiveEffects(player).get(this);
        return effect != null && effect.getRemainingTicks() < effect.getTotalTicks();
    }

    public void refundCooldownOnStrike(GlintStrikeEvent strike) {
        double refundSeconds = strike.getPlayer().getAttributeValue(ReverieAttributes.BORE_STRIKE_REFUND_SECONDS);
        if (refundSeconds > 0) {
            AbilityAPI.reduceCooldown(strike.getPlayer(), this, (int) Math.round(refundSeconds * TICKS_PER_SECOND));
        }
    }
}
