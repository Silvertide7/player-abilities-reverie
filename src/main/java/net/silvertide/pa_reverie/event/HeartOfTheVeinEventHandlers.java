package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class HeartOfTheVeinEventHandlers {

    private HeartOfTheVeinEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rememberGlintsLitBeforeAHandBreak(BlockEvent.BreakEvent event) {
        ReverieAbilities.HEART_OF_THE_VEIN.get().rememberGlintsLitBeforeAHandBreak(event);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void feedLitGlintsWithOreMinedNearby(BlockDropsEvent event) {
        ReverieAbilities.HEART_OF_THE_VEIN.get().feedTheNearestLitGlintOfTheSameKind(event);
    }

    @SubscribeEvent
    public static void forgetFedOresOfStruckGlint(GlintStrikeEvent event) {
        ReverieAbilities.HEART_OF_THE_VEIN.get().forgetFedOresOf(event.getPlayer(), event.getPos());
    }

    @SubscribeEvent
    public static void forgetFedOresOfEndedGlint(GlintEndedEvent event) {
        ReverieAbilities.HEART_OF_THE_VEIN.get().forgetFedOresOf(event.getPlayer(), event.getPos());
    }

    @SubscribeEvent
    public static void forgetPlayerOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.HEART_OF_THE_VEIN.get().forgetPlayer(player);
        }
    }
}
