package net.silvertide.pa_reverie.client;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.effect.DeepSightEffect;
import net.silvertide.pa_reverie.effect.FathomsEyeEffect;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieEffects;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class VisionEffectClientCache {

    private static final float[] SHADOW_SIGHT_FOG_FAR_BY_LIGHT = { 12, 12, 12, 18, 18, 18, 24, 24, 24 };
    private static final int SHADOW_SIGHT_MAX_LIGHT = SHADOW_SIGHT_FOG_FAR_BY_LIGHT.length - 1;
    private static final float[] SHADOW_SIGHT_FOG_FAR_MULTIPLIER_BY_AMPLIFIER = { 1.0f, 2.0f };
    private static final float SHADOW_SIGHT_FOG_FAR_MULTIPLIER_AT_FULL_CONCEALMENT = 2.0f;
    private static final float SHADOW_SIGHT_EASE_FRACTION_PER_TICK = 0.25f;
    private static final float SHADOW_SIGHT_STRENGTH_CUTOFF = 0.01f;

    private static boolean deepSightGateOpen = false;
    private static float deepSightTickEndIntensity = 0.0f;
    private static boolean fathomsEyeGateOpen = false;
    private static float fathomsEyeTickEndIntensity = 0.0f;
    private static float shadowSightStrength = 0.0f;
    private static float shadowSightFogFar = 0.0f;

    private VisionEffectClientCache() {}

    public static boolean isDeepSightGateOpen() {
        return deepSightGateOpen;
    }

    public static float getDeepSightTickEndIntensity() {
        return deepSightTickEndIntensity;
    }

    public static boolean isFathomsEyeGateOpen() {
        return fathomsEyeGateOpen;
    }

    public static float getFathomsEyeTickEndIntensity() {
        return fathomsEyeTickEndIntensity;
    }

    public static boolean isShadowSightGateOpen() {
        return shadowSightStrength > 0.0f;
    }

    public static float getShadowSightStrength() {
        return shadowSightStrength;
    }

    public static float getShadowSightFogFar() {
        return shadowSightFogFar;
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            clearAll();
            return;
        }
        recomputeDeepSightGate(player);
        recomputeFathomsEyeGate(player);
        recomputeShadowSightGate(player);
    }

    private static void recomputeDeepSightGate(Player player) {
        MobEffectInstance effect = player.getEffect(ReverieEffects.DEEP_SIGHT);
        if (effect == null || !DeepSightEffect.isSufficientlyUnderground(player.level(), player)) {
            deepSightGateOpen = false;
            deepSightTickEndIntensity = 0.0f;
            return;
        }
        deepSightGateOpen = true;
        deepSightTickEndIntensity = DeepSightEffect.getIntensity(player, 1.0f);
    }

    private static void recomputeFathomsEyeGate(Player player) {
        MobEffectInstance effect = player.getEffect(ReverieEffects.FATHOMS_EYE);
        if (effect == null || !player.isEyeInFluid(FluidTags.WATER)) {
            fathomsEyeGateOpen = false;
            fathomsEyeTickEndIntensity = 0.0f;
            return;
        }
        fathomsEyeGateOpen = true;
        fathomsEyeTickEndIntensity = FathomsEyeEffect.getIntensity(player, 1.0f);
    }

    private static void recomputeShadowSightGate(Player player) {
        float targetFogFar = darkEnoughShadowSightFogFar(player);
        boolean darkEnough = targetFogFar > 0.0f;
        if (darkEnough) {
            shadowSightFogFar = shadowSightStrength == 0.0f
                    ? targetFogFar
                    : Mth.lerp(SHADOW_SIGHT_EASE_FRACTION_PER_TICK, shadowSightFogFar, targetFogFar);
        }
        shadowSightStrength = Mth.lerp(SHADOW_SIGHT_EASE_FRACTION_PER_TICK, shadowSightStrength, darkEnough ? 1.0f : 0.0f);
        if (!darkEnough && shadowSightStrength < SHADOW_SIGHT_STRENGTH_CUTOFF) {
            shadowSightStrength = 0.0f;
        }
    }

    private static float darkEnoughShadowSightFogFar(Player player) {
        MobEffectInstance effect = player.getEffect(ReverieEffects.SHADOW_SIGHT);
        if (effect == null) {
            return 0.0f;
        }
        player.level().updateSkyBrightness();
        int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
        if (light > SHADOW_SIGHT_MAX_LIGHT) {
            return 0.0f;
        }
        int amplifier = Mth.clamp(effect.getAmplifier(), 0, SHADOW_SIGHT_FOG_FAR_MULTIPLIER_BY_AMPLIFIER.length - 1);
        float concealmentMultiplier = Mth.lerp(ReverieAbilities.STEALTH.get().concealmentFractionAboveThreshold(player),
                1.0f, SHADOW_SIGHT_FOG_FAR_MULTIPLIER_AT_FULL_CONCEALMENT);
        return SHADOW_SIGHT_FOG_FAR_BY_LIGHT[light] * SHADOW_SIGHT_FOG_FAR_MULTIPLIER_BY_AMPLIFIER[amplifier]
                * concealmentMultiplier;
    }

    private static void clearAll() {
        deepSightGateOpen = false;
        deepSightTickEndIntensity = 0.0f;
        fathomsEyeGateOpen = false;
        fathomsEyeTickEndIntensity = 0.0f;
        shadowSightStrength = 0.0f;
        shadowSightFogFar = 0.0f;
    }
}
