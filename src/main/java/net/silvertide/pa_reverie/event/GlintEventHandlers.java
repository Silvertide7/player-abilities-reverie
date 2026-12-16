package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class GlintEventHandlers {

    private GlintEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rollForGlint(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ReverieAbilities.GLINT.get().rollForGlintIfOreMinedByHand(player, event.getPos(), event.getState());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void addStrikeDropsBeforeDelivery(BlockDropsEvent event) {
        ReverieAbilities.GLINT.get().strikeIfBreakerMinedTheirLitOre(event);
    }

    @SubscribeEvent
    public static void forgetGlintsOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.GLINT.get().forgetGlintsOfPlayerWhoLeftOrRespawned(player);
        }
    }

    @SubscribeEvent
    public static void forgetGlintsOnRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.GLINT.get().forgetGlintsOfPlayerWhoLeftOrRespawned(player);
        }
    }

    @SubscribeEvent
    public static void endStaleGlints(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.GLINT.get().endGlintsThatExpiredOrLostTheirOre(player);
        }
    }
}
