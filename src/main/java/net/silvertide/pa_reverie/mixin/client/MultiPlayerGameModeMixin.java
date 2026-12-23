package net.silvertide.pa_reverie.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.silvertide.pa_reverie.client.SurveyDiggingPace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {

    @Shadow
    private int destroyDelay;

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"))
    private void pa_reverie$shortenPauseBetweenBlocksInASurvey(BlockPos nextPos, Direction face,
                                                               CallbackInfoReturnable<Boolean> cir) {
        if (destroyDelay > 0) {
            destroyDelay = SurveyDiggingPace.shortenPauseInSurvey(destroyDelay, nextPos);
        }
    }
}
