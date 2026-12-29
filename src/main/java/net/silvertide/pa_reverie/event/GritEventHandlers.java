package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.network.LastBackfillPacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class GritEventHandlers {
    private static final int TICKS_BETWEEN_SURVEY_UPDATES = 10;

    private GritEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void earnGritFromDigging(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ReverieAbilities.GRIT.get().surveys().onAnyBlockBroken(player, event.getPos());
            ReverieAbilities.GRIT.get().earnGritIfDugByHand(player, event.getPos(), event.getState());
            if (!PlayerBlockBreaker.isAbilityBreakInProgress()) {
                ReverieAbilities.GROUNDSENSE.get().echoIfDiggingOpensARoom(player, event.getPos());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void stakeSurveyInsteadOfUsingTheShovel(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND
                || !player.isSecondaryUseActive()
                || !player.getMainHandItem().is(ItemTags.SHOVELS)
                || player instanceof FakePlayer
                || AbilityAPI.getPassiveLevel(player, ReverieAbilities.GRIT.get()) <= 0) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player instanceof ServerPlayer serverPlayer) {
            ReverieAbilities.GRIT.get().surveys().tap(serverPlayer, event.getPos());
        }
    }

    @SubscribeEvent
    public static void landSoftlyOnBackfilledEarth(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && ReverieAbilities.BACKFILL.get().isLandingSoftlyOnLastBuild(player)) {
            event.setDamageMultiplier(0);
        }
    }

    @SubscribeEvent
    public static void updateSurvey(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.tickCount % TICKS_BETWEEN_SURVEY_UPDATES == 0) {
            ReverieAbilities.GRIT.get().updateSurvey(player);
        }
    }

    @SubscribeEvent
    public static void endSurveyOnRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReverieAbilities.GRIT.get().surveys().end(player);
            PacketDistributor.sendToPlayer(player, new LastBackfillPacket(List.of(), false));
            forgetAbilitiesInProgress(player);
        }
    }

    @SubscribeEvent
    public static void forgetAbilitiesInProgressOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            forgetAbilitiesInProgress(player);
        }
    }

    private static void forgetAbilitiesInProgress(ServerPlayer player) {
        ReverieAbilities.BACKFILL.get().forgetLastBuild(player);
        ReverieAbilities.BURROW.get().forgetDive(player);
        ReverieAbilities.GROUNDSENSE.get().forgetEcho(player);
    }
}
