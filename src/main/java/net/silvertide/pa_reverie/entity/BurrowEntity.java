package net.silvertide.pa_reverie.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieEntities;
import net.silvertide.pa_reverie.support.BurrowGround;
import net.silvertide.pa_reverie.support.BurrowMomentum;
import net.silvertide.pa_reverie.support.BurrowPath;
import net.silvertide.pa_reverie.support.BurrowPocket;
import net.silvertide.pa_reverie.support.BurrowScent;
import net.silvertide.pa_reverie.support.EarthBurst;
import net.silvertide.pa_reverie.support.GritPayment;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class BurrowEntity extends RiderControlEntity {
    private static final String ENTRANCE_KEY = "pa_reverie:burrow_entrance";
    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_BETWEEN_DIGGING_SOUNDS = 5;
    private static final int SECONDS_LEFT_WHEN_WARNED = 4;
    private static final int DEEPEST_VISIBLE_MOUND = 4;
    private static final int CRUMBS_PER_MOUND = 8;
    private static final double TUNNEL_ROOM_AROUND_BODY = 1.0;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final double TURN_RADIUS_BLOCKS = 2.0;
    private static final int MOST_TICKS_TO_GO_UNDER = 15;
    private static final double SMALLEST_RISE = 0.001;
    private static final int TICKS_WITHOUT_RISING_BEFORE_RETURNING = 20;
    private static final double WEAKEST_LEAP = 0.5;
    private static final double STRONGEST_LEAP = 1.0;
    private static final double TICKS_UNTIL_STRONGEST_LEAP = 40.0;
    private static final BlockState LIT_TUNNEL = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 10);

    private final Set<BlockPos> blocksHiddenFromRider = new HashSet<>();
    private ServerPlayer rider;
    private Vec3 entrance;
    private double blocksPerTick;
    private double blocksPerTickUntilUnder;
    private BurrowMomentum momentum;
    private final BurrowScent scent = new BurrowScent();
    private final GritPayment payment = new GritPayment();
    private boolean hasWarnedOfLowGrit;
    private int ticksUnderground;
    private BlockState earthLastPassed = Blocks.DIRT.defaultBlockState();
    private Vec3 positionLastTick;
    private Vec3 positionTheRiderMayStillSee;
    private Vec3 heading;
    private boolean hasGoneUnder;
    private boolean isStopping;
    private BlockPos lastRefusedPocket;
    private double highestRise = Double.NEGATIVE_INFINITY;
    private int ticksWithoutRising;
    private boolean hasLeaptOut;

    public BurrowEntity(EntityType<? extends BurrowEntity> type, Level level) {
        super(type, level);
    }

    public static BurrowEntity start(ServerPlayer player, Vec3 diveDirection, double blocksPerSecond,
            BurrowMomentum momentum, double blocksFallenPerTick) {
        BurrowEntity burrow = new BurrowEntity(ReverieEntities.BURROW.get(), player.level());
        burrow.rider = player;
        burrow.entrance = player.position();
        burrow.blocksPerTick = blocksPerSecond / TICKS_PER_SECOND;
        burrow.blocksPerTickUntilUnder = Math.max(burrow.blocksPerTick, blocksFallenPerTick);
        burrow.heading = diveDirection;
        burrow.momentum = momentum;
        burrow.setPos(player.position());
        burrow.positionLastTick = player.position();
        burrow.positionTheRiderMayStillSee = player.position();
        burrow.rememberEntranceInCaseOfACrash();
        burrow.openTunnelAroundRider();
        player.level().addFreshEntity(burrow);
        player.startRiding(burrow, true);
        return burrow;
    }

    @Override
    protected void controlRiderTick() {
        if (!rider.isAlive() || rider.level() != level()) {
            finishAndDiscard();
            return;
        }
        if (!BurrowPath.canFitAt(rider, position())) {
            returnToEntrance();
            return;
        }
        if (rider.isShiftKeyDown()) {
            stop();
        }
        ticksUnderground++;
        earthLastPassed = BurrowPath.earthAround(rider, position()).orElse(earthLastPassed);
        payForThisTick();
        double speed = (hasGoneUnder ? blocksPerTick : blocksPerTickUntilUnder) * momentum.speedMultiplier(rider);
        Vec3 positionBefore = position();
        Vec3 headingBefore = heading;
        setPos(BurrowPath.slideThroughEarth(rider, positionBefore, heading.scale(speed)));
        if (hasGoneUnder && isStopping && stopInADryPocket()) {
            return;
        }
        if (hasGoneUnder) {
            heading = BurrowPath.turnTowards(heading, isStopping ? UP : rider.getLookAngle(),
                    speed / TURN_RADIUS_BLOCKS);
            momentum.update(headingBefore, heading, position().distanceTo(positionBefore) / speed);
            Optional<Vec3> wayOut = BurrowPath.findWayOut(rider, position(), heading);
            if (wayOut.isPresent()) {
                leapOut(wayOut.get());
                return;
            }
        } else if (BurrowPath.isUndergroundAt(rider, position())) {
            hasGoneUnder = true;
            EarthBurst.kickUpEarth((ServerLevel) level(), entrance, level().getBlockState(blockPosition()));
        } else if (ticksUnderground >= MOST_TICKS_TO_GO_UNDER) {
            returnToEntrance();
            return;
        }
        if (isStopping && hasStoppedRising()) {
            BurrowPocket.digPocketThatMayFlood(rider, position()).ifPresentOrElse(this::comeOutAt, this::returnToEntrance);
            return;
        }
        openTunnelAroundRider();
        positionTheRiderMayStillSee = positionLastTick;
        positionLastTick = position();
        scent.sniff(rider);
        ReverieAbilities.GRIT.get().surveys().loosenColumnFromBelow(rider, blockPosition());
        if (ticksUnderground % TICKS_BETWEEN_DIGGING_SOUNDS == 0) {
            stirTheEarth();
        }
    }

    private boolean stopInADryPocket() {
        if (blockPosition().equals(lastRefusedPocket)) {
            return false;
        }
        Optional<Vec3> pocket = BurrowPocket.digDryPocket(rider, position());
        pocket.ifPresentOrElse(this::comeOutAt, () -> {
            lastRefusedPocket = blockPosition();
            BurrowPocket.blocksOfPocketAt(position()).forEach(this::hideAgain);
        });
        return pocket.isPresent();
    }

    public void stop() {
        isStopping = true;
    }

    public boolean hasLeaptOut() {
        return hasLeaptOut;
    }

    private boolean hasStoppedRising() {
        if (!hasGoneUnder || heading.y <= 0) {
            highestRise = getY();
            return false;
        }
        ticksWithoutRising = getY() > highestRise + SMALLEST_RISE ? 0 : ticksWithoutRising + 1;
        highestRise = Math.max(highestRise, getY());
        return ticksWithoutRising >= TICKS_WITHOUT_RISING_BEFORE_RETURNING;
    }

    public int gritSpent() {
        return payment.gritSpent();
    }

    private void payForThisTick() {
        double gritPerSecond = BurrowGround.of(earthLastPassed).orElse(BurrowGround.EARTH).gritPerSecond(rider);
        if (payment.canPay(rider, gritPerSecond / TICKS_PER_SECOND)) {
            payment.pay(rider, gritPerSecond / TICKS_PER_SECOND);
            warnWhenGritRunsLow(gritPerSecond);
        } else if (!isStopping) {
            rider.displayClientMessage(Component.translatable("message.pa_reverie.burrow_out_of_grit"), true);
            stop();
        }
    }

    private void warnWhenGritRunsLow(double gritPerSecond) {
        if (!hasWarnedOfLowGrit && !isStopping
                && GritPayment.mostPaymentsAffordable(rider, gritPerSecond) <= SECONDS_LEFT_WHEN_WARNED) {
            hasWarnedOfLowGrit = true;
            rider.displayClientMessage(Component.translatable("message.pa_reverie.burrow_low_grit"), true);
        }
    }

    private void leapOut(Vec3 surface) {
        comeOutAt(surface);
        ReverieAbilities.GROUNDSENSE.get().echoIfPlayerArrivedInARoom(rider);
        if (isStopping) {
            EarthBurst.kickUpEarth(rider.serverLevel(), surface, earthLastPassed);
            return;
        }
        hasLeaptOut = true;
        double buildUp = Math.min(1.0, ticksUnderground / TICKS_UNTIL_STRONGEST_LEAP);
        rider.setDeltaMovement(heading.scale(Mth.lerp(buildUp, WEAKEST_LEAP, STRONGEST_LEAP)));
        rider.currentImpulseImpactPos = surface;
        rider.setIgnoreFallDamageFromCurrentImpulse(true);
        EarthBurst.eruptAt(rider.serverLevel(), surface, earthLastPassed);
        rider.hurtMarked = true;
        rider.setOnGround(false);
    }

    private void returnToEntrance() {
        rider.displayClientMessage(Component.translatable(hasGoneUnder
                ? "message.pa_reverie.burrow_returned" : "message.pa_reverie.burrow_no_way_in"), true);
        comeOutAt(BurrowPath.clearSpotAtOrAbove(rider, entrance));
    }

    private void comeOutAt(Vec3 feet) {
        finishAndDiscard();
        rider.teleportTo(feet.x, feet.y, feet.z);
        rider.resetFallDistance();
    }

    private void openTunnelAroundRider() {
        Set<BlockPos> blocksToHide = BurrowPath
                .blocksTouching(BurrowPath.bodyAt(rider, position())
                        .minmax(BurrowPath.bodyAt(rider, positionTheRiderMayStillSee)).inflate(TUNNEL_ROOM_AROUND_BODY))
                .filter(pos -> BurrowPath.canBurrowThrough(rider, pos))
                .map(BlockPos::immutable)
                .collect(Collectors.toSet());
        blocksToHide.stream().filter(pos -> !blocksHiddenFromRider.contains(pos))
                .forEach(pos -> rider.connection.send(new ClientboundBlockUpdatePacket(pos, LIT_TUNNEL)));
        blocksHiddenFromRider.stream().filter(pos -> !blocksToHide.contains(pos)).forEach(this::showRealBlock);
        blocksHiddenFromRider.clear();
        blocksHiddenFromRider.addAll(blocksToHide);
    }

    public void hideAgain(BlockPos pos) {
        blocksHiddenFromRider.remove(pos);
    }

    private void showRealBlock(BlockPos pos) {
        if (rider.level() == level() && level().isLoaded(pos)) {
            rider.connection.send(new ClientboundBlockUpdatePacket(level(), pos));
        }
    }

    private void stirTheEarth() {
        BlockPos pos = blockPosition();
        BlockState earth = level().getBlockState(pos);
        if (earth.isAir()) {
            return;
        }
        level().playSound(null, pos, earth.getSoundType(level(), pos, rider).getBreakSound(),
                SoundSource.PLAYERS, 0.6f, (float) (0.7 * momentum.speedMultiplier(rider)));
        for (int height = 1; height <= DEEPEST_VISIBLE_MOUND; height++) {
            if (level().getBlockState(pos.above(height)).isAir()) {
                ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, earth),
                        getX(), pos.getY() + height + 0.1, getZ(), CRUMBS_PER_MOUND, 0.3, 0.0, 0.3, 0.05);
                return;
            }
        }
    }

    @Override
    protected void onControlEnded(ServerLevel level) {
        blocksHiddenFromRider.forEach(this::showRealBlock);
        blocksHiddenFromRider.clear();
        rider.getPersistentData().remove(ENTRANCE_KEY);
        ReverieAbilities.GRIT.get().surveys().startLooseTimeEarnedFromBelow(rider);
        if (isRiderStrandedInEarth()) {
            returnTo(rider, entrance);
        }
    }

    private boolean isRiderStrandedInEarth() {
        return rider.isAlive() && !rider.isSpectator() && rider.level() == level() && !rider.isPassenger()
                && BurrowPath.isInEarthAt(rider, rider.position());
    }

    @Override
    public void handleRiderDisconnect(ServerPlayer disconnectingRider) {
        super.handleRiderDisconnect(disconnectingRider);
        disconnectingRider.setPos(BurrowPath.clearSpotAtOrAbove(disconnectingRider, entrance));
        disconnectingRider.getPersistentData().remove(ENTRANCE_KEY);
    }

    private void rememberEntranceInCaseOfACrash() {
        rider.getPersistentData().put(ENTRANCE_KEY,
                Vec3.CODEC.encodeStart(NbtOps.INSTANCE, entrance).getOrThrow());
    }

    public static void returnToEntranceAfterACrash(ServerPlayer player) {
        Tag savedEntrance = player.getPersistentData().get(ENTRANCE_KEY);
        if (savedEntrance != null) {
            player.getPersistentData().remove(ENTRANCE_KEY);
            Vec3.CODEC.parse(NbtOps.INSTANCE, savedEntrance).ifSuccess(entrance -> returnTo(player, entrance));
        }
    }

    private static void returnTo(ServerPlayer player, Vec3 entrance) {
        Vec3 spot = BurrowPath.clearSpotAtOrAbove(player, entrance);
        player.teleportTo(spot.x, spot.y, spot.z);
    }

    @Override
    public boolean mayRiderLeave() {
        return finished || !rider.isShiftKeyDown();
    }

    @Override
    protected @NotNull Vec3 getPassengerAttachmentPoint(@NotNull Entity passenger,
            @NotNull EntityDimensions dimensions, float scale) {
        return passenger.getVehicleAttachmentPoint(this);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }
}
