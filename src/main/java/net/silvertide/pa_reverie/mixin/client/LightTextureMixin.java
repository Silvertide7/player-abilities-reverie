package net.silvertide.pa_reverie.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.LightTexture;
import net.silvertide.pa_reverie.client.VisionEffectClientCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public class LightTextureMixin {

    @Unique
    private static final float DEEP_SIGHT_DARK_FLOOR_BRIGHTNESS = 0.9f;
    @Unique
    private static final float FATHOMS_EYE_DARK_FLOOR_BRIGHTNESS = 0.7f;

    @ModifyReturnValue(method = "getBrightness", at = @At("RETURN"))
    private static float ror$raiseBrightnessToVisionEffectFloors(float brightness) {
        float boosted = brightness;

        if (VisionEffectClientCache.isDeepSightGateOpen()) {
            boosted = Math.max(boosted, DEEP_SIGHT_DARK_FLOOR_BRIGHTNESS
                    * VisionEffectClientCache.getDeepSightTickEndIntensity());
        }

        if (VisionEffectClientCache.isFathomsEyeGateOpen()) {
            boosted = Math.max(boosted, FATHOMS_EYE_DARK_FLOOR_BRIGHTNESS
                    * VisionEffectClientCache.getFathomsEyeTickEndIntensity());
        }

        return boosted;
    }
}
