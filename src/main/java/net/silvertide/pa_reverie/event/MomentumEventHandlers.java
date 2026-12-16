package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class MomentumEventHandlers {

    private MomentumEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ReverieAbilities.FELLERS_MOMENTUM.get().gainStackIfPlayerBrokeBlockWithTool(
                    player, event.getPos(), event.getState());
            ReverieAbilities.SPLIT_THE_GRAIN.get().echoIfMeterFull(player, event.getPos(), event.getState());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void addBountifulCutDropsBeforeDelivery(BlockDropsEvent event) {
        ReverieAbilities.BOUNTIFUL_CUT.get().addExtraDropsIfRolled(event);
    }

    @SubscribeEvent
    public static void gatherWoodpileDrops(BlockDropsEvent event) {
        ReverieAbilities.WOODPILE.get().gatherDropsIfChoppedByHandAtThreshold(event);
    }

    @SubscribeEvent
    public static void pullWoodpileItems(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.WOODPILE.get().pullNearbyItemsIfDue(player);
        }
    }
}
