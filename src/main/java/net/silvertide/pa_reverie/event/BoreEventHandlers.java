package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class BoreEventHandlers {

    private BoreEventHandlers() {
    }

    @SubscribeEvent
    public static void stopDiggingOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.BORE.get().stopDiggingFor(player);
        }
    }

    @SubscribeEvent
    public static void refundBoreCooldownOnStrike(GlintStrikeEvent event) {
        ReverieAbilities.BORE.get().refundCooldownOnStrike(event);
    }
}
