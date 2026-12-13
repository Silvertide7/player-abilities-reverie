package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlacedOres;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class GlintEventHandlers {

    private GlintEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rollForGlintThenForgetPlacedOre(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ReverieAbilities.GLINT.get().rollForGlintIfOreMinedByHand(player, event.getPos(), event.getState());
        }
        if (event.getLevel() instanceof ServerLevel level && event.getState().is(GlintAbility.GLINT_ORES)) {
            PlacedOres.forget(level, event.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rememberPlacedOre(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getPlacedBlock().is(GlintAbility.GLINT_ORES)) {
            PlacedOres.remember(level, event.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void addStrikeDropsBeforeDelivery(BlockDropsEvent event) {
        ReverieAbilities.GLINT.get().strikeIfBreakerMinedTheirLitOre(event);
    }

    @SubscribeEvent
    public static void forgetGlintsOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.GLINT.get().forgetGlintsOfPlayerWhoLoggedOut(player);
        }
    }

    @SubscribeEvent
    public static void endStaleGlints(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.GLINT.get().endGlintsThatExpiredOrLostTheirOre(player);
        }
    }
}
