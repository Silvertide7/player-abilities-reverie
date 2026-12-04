package net.silvertide.pa_reverie.effect;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pa_reverie.registry.ReverieEffects;

public class ShadowSightEffect extends VisionEffect {

    public ShadowSightEffect(MobEffectCategory category, int displayColor) {
        super(category, displayColor);
    }

    @Override
    protected Holder<MobEffect> getEffectHolder() {
        return ReverieEffects.SHADOW_SIGHT;
    }

    public static float getIntensity(Player player, float partialTicks) {
        return VisionEffect.getIntensity(player, ReverieEffects.SHADOW_SIGHT, partialTicks);
    }
}
