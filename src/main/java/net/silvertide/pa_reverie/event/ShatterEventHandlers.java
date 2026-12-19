package net.silvertide.pa_reverie.event;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.ShatterAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.event.AbilityPerformedEvent;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class ShatterEventHandlers {

    private ShatterEventHandlers() {
    }

    @SubscribeEvent
    public static void refundPartOfTheCooldownOfAGlintShatter(AbilityPerformedEvent event) {
        ReverieAbilities.SHATTER.get().refundPartOfTheCooldownOfAGlintShatter(event);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void splinterDropsOfShatteredOre(BlockDropsEvent event) {
        ShatterAbility.splinterDropsOfShatteredOre(event);
    }
}
