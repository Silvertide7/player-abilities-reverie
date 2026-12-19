package net.silvertide.pa_reverie.client;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.client.AbilityClientAPI;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class GlintRightClickHandler {
    private static final int TICKS_HELD_THAT_MAKE_IT_A_HOLD = 5;

    private static boolean pressStartedOnGlint;
    private static int ticksHeld;
    private static boolean shatterStarted;

    private GlintRightClickHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void takeOverRightClickOnYourGlint(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND
                || !player.getMainHandItem().is(ItemTags.PICKAXES) || !GlintRenderer.isLitGlint(event.getPos())
                || !hasSoundingOrShatter(player)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (!pressStartedOnGlint) {
            pressStartedOnGlint = true;
            ticksHeld = 0;
            shatterStarted = false;
        }
    }

    @SubscribeEvent
    public static void soundOnTapShatterOnHold(ClientTickEvent.Post event) {
        if (!pressStartedOnGlint) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {
            pressStartedOnGlint = false;
            return;
        }
        if (minecraft.screen != null) {
            pressStartedOnGlint = false;
            if (shatterStarted) {
                AbilityClientAPI.releaseUse();
            }
            return;
        }
        if (minecraft.options.keyUse.isDown()) {
            ticksHeld++;
            if (ticksHeld == TICKS_HELD_THAT_MAKE_IT_A_HOLD && has(player, ReverieAbilities.SHATTER.get())) {
                AbilityClientAPI.use(ReverieAbilities.SHATTER.get());
                shatterStarted = true;
            }
            return;
        }
        pressStartedOnGlint = false;
        if (shatterStarted) {
            AbilityClientAPI.releaseUse();
        } else if (has(player, ReverieAbilities.SOUNDING.get())
                && (ticksHeld < TICKS_HELD_THAT_MAKE_IT_A_HOLD || !has(player, ReverieAbilities.SHATTER.get()))) {
            AbilityClientAPI.use(ReverieAbilities.SOUNDING.get());
        }
    }

    private static boolean hasSoundingOrShatter(Player player) {
        return has(player, ReverieAbilities.SOUNDING.get()) || has(player, ReverieAbilities.SHATTER.get());
    }

    private static boolean has(Player player, Ability ability) {
        return AbilityAPI.getLevel(player, ability) > 0;
    }
}
