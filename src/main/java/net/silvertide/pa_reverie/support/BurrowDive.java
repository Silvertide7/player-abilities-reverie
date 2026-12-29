package net.silvertide.pa_reverie.support;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.entity.BurrowEntity;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.Optional;

public final class BurrowDive {
    private static final float SHALLOWEST_CLEAN_ENTRY_DEGREES = 50.0f;
    private static final double HOP_SPEED = 0.8;
    private static final int FEWEST_TICKS_IN_AIR = 4;
    private static final int MOST_TICKS_TO_WAIT_FOR_THE_CLIENT = 20;
    private static final double TICKS_OF_FALLING_TO_LOOK_AHEAD = 2.0;
    private static final ResourceLocation DIVE_GRAVITY_ID = PAReverie.id("burrow_dive");
    private static final AttributeModifier DIVE_GRAVITY = new AttributeModifier(DIVE_GRAVITY_ID, 0.875,
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

    private final ServerPlayer player;
    private final double blocksPerSecond;
    private BurrowEntity burrow;
    private BurrowMomentum momentum;
    private int ticksInAir;
    private double heightLastTick;
    private Vec3 fellFrom;
    private boolean isCalledOff;

    public BurrowDive(ServerPlayer player, double blocksPerSecond) {
        this.player = player;
        this.blocksPerSecond = blocksPerSecond;
        if (player.onGround()) {
            Vec3 movement = player.getKnownMovement();
            player.setDeltaMovement(movement.x, HOP_SPEED, movement.z);
            player.hurtMarked = true;
        }
        startFalling();
    }

    public static boolean cannotFall(ServerPlayer player) {
        return player.isInLiquid() || player.isFallFlying() || player.getAbilities().flying;
    }

    public static Component needsGritMessage(ServerPlayer player) {
        return Component.translatable("message.pa_reverie.burrow_needs_grit",
                Mth.ceil(BurrowGround.EARTH.gritPerSecond(player)));
    }

    public static boolean canPayForASecond(ServerPlayer player) {
        return GritPayment.mostPaymentsAffordable(player, BurrowGround.EARTH.gritPerSecond(player)) > 0;
    }

    public boolean tickAndReportStillDiving() {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (AbilityAPI.isSwitchedOff(player, ReverieAbilities.BURROW.get())) {
            stop();
        }
        if (isUnderground()) {
            return true;
        }
        if (isCalledOff || cannotFall(player) || player.isPassenger() || player.isShiftKeyDown()) {
            return false;
        }
        if (hasBeenUnderground() && ticksInAir == 0) {
            if (!burrow.hasLeaptOut() || player.getAttributeValue(ReverieAttributes.BURROW_PORPOISE) < 1) {
                return false;
            }
            if (!canPayForASecond(player)) {
                player.displayClientMessage(needsGritMessage(player), true);
                return false;
            }
            startFalling();
        }
        return fallTowardsEarth();
    }

    public void stop() {
        if (isUnderground()) {
            burrow.stop();
        } else {
            isCalledOff = true;
        }
    }

    public boolean hasBeenUnderground() {
        return burrow != null;
    }

    public void stopFalling() {
        player.getAttribute(Attributes.GRAVITY).removeModifier(DIVE_GRAVITY_ID);
    }

    private boolean isUnderground() {
        return hasBeenUnderground() && !burrow.isFinished();
    }

    private void startFalling() {
        fellFrom = player.position();
        heightLastTick = player.getY();
        player.getAttribute(Attributes.GRAVITY).addOrUpdateTransientModifier(DIVE_GRAVITY);
    }

    private boolean isCleanEntry() {
        return hasBeenUnderground() && player.getXRot() >= SHALLOWEST_CLEAN_ENTRY_DEGREES
                && player.getAttributeValue(ReverieAttributes.BURROW_CLEAN_ENTRY) > 0;
    }

    private void rewardCleanEntry() {
        int gritRefunded = (int) Math.min(player.getAttributeValue(ReverieAttributes.BURROW_CLEAN_ENTRY),
                burrow.gritSpent() / 2);
        if (!player.isCreative()) {
            AbilityAPI.addResourceValue(player, ReverieAbilities.GRIT.get(), gritRefunded);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1.value(),
                SoundSource.PLAYERS, 0.5f, 1.2f);
    }

    private void tellIfTheGroundKeptThemOut() {
        if (player.onGround() && !hasBeenUnderground()) {
            player.displayClientMessage(Component.translatable("message.pa_reverie.burrow_no_way_in"), true);
        }
    }

    private boolean isWaitingForTheClientToMove() {
        return player.position().equals(fellFrom) && ticksInAir < MOST_TICKS_TO_WAIT_FOR_THE_CLIENT;
    }

    private boolean fallTowardsEarth() {
        ticksInAir++;
        double blocksFallenThisTick = Math.max(0, heightLastTick - player.getY());
        boolean isComingDown = player.onGround() || blocksFallenThisTick > 0;
        heightLastTick = player.getY();
        if (ticksInAir < FEWEST_TICKS_IN_AIR || !isComingDown || isWaitingForTheClientToMove()) {
            return true;
        }
        Optional<Vec3> diveDirection = BurrowPath.findDiveDirection(player,
                BurrowPath.DIVE_REACH_BLOCKS + blocksFallenThisTick * TICKS_OF_FALLING_TO_LOOK_AHEAD);
        if (diveDirection.isEmpty()) {
            tellIfTheGroundKeptThemOut();
            return !player.onGround();
        }
        stopFalling();
        ticksInAir = 0;
        if (isCleanEntry()) {
            rewardCleanEntry();
        } else {
            momentum = new BurrowMomentum();
        }
        burrow = BurrowEntity.start(player, diveDirection.get(), blocksPerSecond, momentum,
                blocksFallenThisTick);
        return true;
    }
}
