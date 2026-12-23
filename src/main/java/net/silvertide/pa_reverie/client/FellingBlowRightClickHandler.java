package net.silvertide.pa_reverie.client;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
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
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.client.AbilityClientAPI;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class FellingBlowRightClickHandler {
    private static final int TICKS_HELD_TO_FELL = 10;

    private static boolean holdingOnALog;
    private static int ticksHeld;

    private FellingBlowRightClickHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void takeOverCrouchedRightClickOnALog(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND
                || !player.isCrouching()
                || !player.getMainHandItem().is(ItemTags.AXES)
                || !event.getLevel().getBlockState(event.getPos()).is(BlockTags.LOGS)
                || AbilityAPI.getLevel(player, ReverieAbilities.TIMBER.get()) <= 0) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (!holdingOnALog) {
            holdingOnALog = true;
            ticksHeld = 0;
        }
    }

    @SubscribeEvent
    public static void fellAfterAHold(ClientTickEvent.Post event) {
        if (!holdingOnALog) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.screen != null || !minecraft.options.keyUse.isDown() || !player.isCrouching()) {
            holdingOnALog = false;
            return;
        }
        ticksHeld++;
        if (ticksHeld == TICKS_HELD_TO_FELL) {
            AbilityClientAPI.use(ReverieAbilities.TIMBER.get());
        }
    }
}
