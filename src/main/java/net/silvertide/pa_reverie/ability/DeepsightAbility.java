package net.silvertide.pa_reverie.ability;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.silvertide.pa_reverie.effect.DeepSightEffect;
import net.silvertide.pa_reverie.registry.ReverieEffects;
import net.silvertide.player_abilities.api.AbilityUseType;

public final class DeepsightAbility extends HarvestAbility {
    private static final int COOLDOWN_SECONDS = 300;
    private static final int LEVEL_1_DURATION_SECONDS = COOLDOWN_SECONDS - 60;
    private static final int LEVEL_2_DURATION_SECONDS = 480;
    private static final int LEVEL_3_DURATION_SECONDS = 900;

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
        return DeepSightEffect.isSufficientlyUnderground(player.level(), player);
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return Component.translatable("message.pa_reverie.deepsight_too_shallow");
    }

    @Override
    public void onUseReleased(ServerPlayer player, int level) {
        if (DeepSightEffect.isSufficientlyUnderground(player.level(), player)) {
            player.addEffect(new MobEffectInstance(ReverieEffects.DEEP_SIGHT,
                    byLevel(level, LEVEL_1_DURATION_SECONDS, LEVEL_2_DURATION_SECONDS, LEVEL_3_DURATION_SECONDS)
                            * TICKS_PER_SECOND,
                    level - 1, false, false, true));
        }
    }
}
