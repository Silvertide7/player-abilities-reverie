package net.silvertide.pa_reverie.event;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class BoreEventHandlers {

    private BoreEventHandlers() {
    }

    @SubscribeEvent
    public static void refundBoreCooldownOnStrike(GlintStrikeEvent event) {
        ReverieAbilities.BORE.get().refundCooldownOnStrike(event);
    }
}
