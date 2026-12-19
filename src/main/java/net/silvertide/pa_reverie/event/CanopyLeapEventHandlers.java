package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class CanopyLeapEventHandlers {

    private CanopyLeapEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player
                && !(player instanceof FakePlayer)
                && !PlayerBlockBreaker.isAbilityBreakInProgress()
                && player.getMainHandItem().is(ItemTags.AXES)
                && !PlacedBlocks.isPlaced(player.serverLevel(), event.getPos())) {
            ReverieAbilities.CANOPY_LEAP.get().shortenCooldownIfLogBroken(player, event.getState());
        }
    }
}
