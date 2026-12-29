package net.silvertide.pa_reverie.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.entity.BurrowEntity;
import net.silvertide.pa_reverie.entity.RiderControlEntity;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class RiderControlEvents {

    private RiderControlEvents() {}

    @SubscribeEvent
    public static void preventDismountWhileControlled(EntityMountEvent event) {
        if (!event.isDismounting()) {
            return;
        }
        if (event.getEntity().level().isClientSide) {
            return;
        }
        if (event.getEntityBeingMounted() instanceof RiderControlEntity controlEntity && !controlEntity.mayRiderLeave()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void preventSuffocationWhileBurrowing(EntityInvulnerabilityCheckEvent event) {
        if (event.getSource().is(DamageTypes.IN_WALL) && event.getEntity().getVehicle() instanceof BurrowEntity) {
            event.setInvulnerable(true);
        }
    }

    @SubscribeEvent
    public static void keepTunnelOpenBesideAClickedBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && event.getFace() != null
                && event.getEntity().getVehicle() instanceof BurrowEntity burrow) {
            burrow.hideAgain(event.getPos().relative(event.getFace()));
        }
    }

    @SubscribeEvent
    public static void returnToEntranceIfBurrowingWasCutShort(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BurrowEntity.returnToEntranceAfterACrash(player);
        }
    }

    @SubscribeEvent
    public static void releaseRiderOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.getVehicle() instanceof RiderControlEntity controlEntity && !controlEntity.isFinished()) {
            controlEntity.handleRiderDisconnect(player);
        }
    }
}
