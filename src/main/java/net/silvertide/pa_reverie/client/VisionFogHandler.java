package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.effect.DeepSightEffect;
import net.silvertide.pa_reverie.registry.ReverieEffects;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class VisionFogHandler {

    private record FogTint(float red, float green, float blue) {}

    private static final int NOT_ACTIVE = -1;
    private static final float[] DEEP_SIGHT_FOG_FAR_BY_AMPLIFIER = { 24.0f, 36.0f };
    private static final float[] FATHOMS_EYE_FOG_FAR_BY_AMPLIFIER = { 75.0f, 140.0f, 200.0f };
    private static final float FOG_NEAR_FRACTION_OF_FAR = 0.5f;

    private static final FogTint DEEP_SIGHT_TINT = new FogTint(0.04f, 0.18f, 0.10f);
    private static final FogTint SHADOW_SIGHT_TINT = new FogTint(0.03f, 0.06f, 0.20f);

    private VisionFogHandler() {}

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Player localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            return;
        }
        if (tryApplyFathomsEyeFog(event, localPlayer)) {
            return;
        }
        int deepSightAmplifier = activeDeepSightAmplifier(localPlayer);
        if (deepSightAmplifier != NOT_ACTIVE) {
            if (deepSightAmplifier < DEEP_SIGHT_FOG_FAR_BY_AMPLIFIER.length) {
                applyFogOverride(event, DEEP_SIGHT_FOG_FAR_BY_AMPLIFIER[deepSightAmplifier]);
            }
            return;
        }
        if (VisionEffectClientCache.isShadowSightGateOpen()) {
            float strength = VisionEffectClientCache.getShadowSightStrength();
            float fogFar = VisionEffectClientCache.getShadowSightFogFar();
            float vanillaNear = event.getNearPlaneDistance();
            float vanillaFar = event.getFarPlaneDistance();
            event.setNearPlaneDistance(Math.min(vanillaNear, Mth.lerp(strength, vanillaNear, fogFar * FOG_NEAR_FRACTION_OF_FAR)));
            event.setFarPlaneDistance(Math.min(vanillaFar, Mth.lerp(strength, vanillaFar, fogFar)));
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        Player localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            return;
        }
        FogType fluidInCamera = event.getCamera().getFluidInCamera();
        if (fluidInCamera == FogType.WATER && localPlayer.hasEffect(ReverieEffects.FATHOMS_EYE)) {
            return;
        }
        int deepSightAmplifier = activeDeepSightAmplifier(localPlayer);
        if (deepSightAmplifier != NOT_ACTIVE) {
            if (deepSightAmplifier < DEEP_SIGHT_FOG_FAR_BY_AMPLIFIER.length) {
                applyTint(event, DEEP_SIGHT_TINT);
            }
            return;
        }
        if (fluidInCamera == FogType.NONE && VisionEffectClientCache.isShadowSightGateOpen()) {
            float strength = VisionEffectClientCache.getShadowSightStrength();
            event.setRed(Mth.lerp(strength, event.getRed(), SHADOW_SIGHT_TINT.red()));
            event.setGreen(Mth.lerp(strength, event.getGreen(), SHADOW_SIGHT_TINT.green()));
            event.setBlue(Mth.lerp(strength, event.getBlue(), SHADOW_SIGHT_TINT.blue()));
        }
    }

    private static boolean tryApplyFathomsEyeFog(ViewportEvent.RenderFog event, Player localPlayer) {
        if (event.getCamera().getFluidInCamera() != FogType.WATER) {
            return false;
        }
        int amplifier = activeAmplifier(localPlayer, ReverieEffects.FATHOMS_EYE, FATHOMS_EYE_FOG_FAR_BY_AMPLIFIER.length);
        if (amplifier == NOT_ACTIVE) {
            return false;
        }
        applyFogOverride(event, FATHOMS_EYE_FOG_FAR_BY_AMPLIFIER[amplifier]);
        return true;
    }

    private static int activeDeepSightAmplifier(Player localPlayer) {
        MobEffectInstance effect = localPlayer.getEffect(ReverieEffects.DEEP_SIGHT);
        if (effect == null || !DeepSightEffect.isSufficientlyUnderground(localPlayer.level(), localPlayer)) {
            return NOT_ACTIVE;
        }
        return Math.max(0, effect.getAmplifier());
    }

    private static int activeAmplifier(Player localPlayer, Holder<MobEffect> effectHolder, int amplifierCount) {
        MobEffectInstance effect = localPlayer.getEffect(effectHolder);
        return effect == null ? NOT_ACTIVE : Mth.clamp(effect.getAmplifier(), 0, amplifierCount - 1);
    }

    private static void applyFogOverride(ViewportEvent.RenderFog event, float targetFar) {
        event.setNearPlaneDistance(targetFar * FOG_NEAR_FRACTION_OF_FAR);
        event.setFarPlaneDistance(targetFar);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    private static void applyTint(ViewportEvent.ComputeFogColor event, FogTint tint) {
        event.setRed(tint.red());
        event.setGreen(tint.green());
        event.setBlue(tint.blue());
    }
}
