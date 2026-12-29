package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.Optional;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class BurrowPath {
    public static final double DIVE_REACH_BLOCKS = 1.5;
    private static final Vec3 STRAIGHT_DOWN = new Vec3(0, -1, 0);
    private static final double FARTHEST_TO_BREAK_THE_SURFACE = 1.0;
    private static final int HIGHEST_STEP_ABOVE_A_BLOCKED_ENTRANCE = 3;
    private static final double LONGEST_STEP = 0.1;
    private static final double TOUCHING_TOLERANCE = 1.0E-6;

    private BurrowPath() {
    }

    public static Optional<Vec3> findDiveDirection(ServerPlayer player, double reachBlocks) {
        return Stream.of(player.getLookAngle(), STRAIGHT_DOWN)
                .filter(direction -> leadsUnderground(player, direction, reachBlocks)).findFirst();
    }

    private static boolean leadsUnderground(ServerPlayer player, Vec3 direction, double reachBlocks) {
        Vec3 feet = player.position();
        for (double reached = 0; reached < reachBlocks; reached += LONGEST_STEP) {
            feet = slideOneStep(player, feet, direction.scale(LONGEST_STEP));
            if (isUndergroundAt(player, feet)) {
                return true;
            }
        }
        return false;
    }

    public static double angleBetween(Vec3 heading, Vec3 otherHeading) {
        return Math.acos(Math.clamp(heading.normalize().dot(otherHeading.normalize()), -1.0, 1.0));
    }

    public static Vec3 turnTowards(Vec3 heading, Vec3 wanted, double mostRadians) {
        if (angleBetween(heading, wanted) <= mostRadians) {
            return wanted.normalize();
        }
        Vec3 sideways = wanted.subtract(heading.scale(heading.dot(wanted)));
        if (sideways.lengthSqr() < TOUCHING_TOLERANCE) {
            sideways = heading.cross(Math.abs(heading.y) > 0.9 ? new Vec3(1, 0, 0) : STRAIGHT_DOWN);
        }
        return heading.scale(Math.cos(mostRadians)).add(sideways.normalize().scale(Math.sin(mostRadians))).normalize();
    }

    public static Vec3 slideThroughEarth(ServerPlayer player, Vec3 feet, Vec3 movement) {
        int steps = (int) Math.ceil(movement.length() / LONGEST_STEP);
        Vec3 step = movement.scale(1.0 / steps);
        for (int i = 0; i < steps; i++) {
            feet = slideOneStep(player, feet, step);
        }
        return feet;
    }

    public static Optional<Vec3> findWayOut(ServerPlayer player, Vec3 feet, Vec3 look) {
        if (isUndergroundAt(player, feet)) {
            return Optional.empty();
        }
        return firstClearSpot(player, feet, look).or(() -> firstClearSpot(player, feet, new Vec3(0, 1, 0)));
    }

    private static Optional<Vec3> firstClearSpot(ServerPlayer player, Vec3 feet, Vec3 direction) {
        return DoubleStream.iterate(0, distance -> distance <= FARTHEST_TO_BREAK_THE_SURFACE,
                        distance -> distance + LONGEST_STEP)
                .mapToObj(distance -> feet.add(direction.scale(distance)))
                .takeWhile(spot -> canFitAt(player, spot))
                .filter(spot -> !isInEarthAt(player, spot))
                .findFirst();
    }

    public static Vec3 clearSpotAtOrAbove(ServerPlayer player, Vec3 entrance) {
        return IntStream.rangeClosed(0, HIGHEST_STEP_ABOVE_A_BLOCKED_ENTRANCE)
                .mapToObj(height -> entrance.add(0, height, 0))
                .filter(spot -> player.level().noCollision(player, bodyAt(player, spot)))
                .findFirst().orElse(entrance);
    }

    private static Vec3 slideOneStep(ServerPlayer player, Vec3 feet, Vec3 step) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            Vec3 next = feet.with(axis, feet.get(axis) + step.get(axis));
            if (canFitAt(player, next)) {
                feet = next;
            }
        }
        return feet;
    }

    public static boolean canFitAt(ServerPlayer player, Vec3 feet) {
        AABB body = bodyAt(player, feet);
        return blocksTouching(body).allMatch(pos -> canPassThrough(player, pos, body));
    }

    public static boolean isInEarthAt(ServerPlayer player, Vec3 feet) {
        AABB body = bodyAt(player, feet);
        return blocksTouching(body).anyMatch(pos -> isEarth(player.serverLevel(), pos)
                && collidesWith(player.serverLevel(), pos, body));
    }

    public static boolean isUndergroundAt(ServerPlayer player, Vec3 feet) {
        return earthAround(player, feet).isPresent();
    }

    public static Optional<BlockState> earthAround(ServerPlayer player, Vec3 feet) {
        BlockPos waist = BlockPos.containing(bodyAt(player, feet).getCenter());
        return isEarth(player.serverLevel(), waist)
                ? Optional.of(player.serverLevel().getBlockState(waist)) : Optional.empty();
    }

    private static boolean collidesWith(ServerLevel level, BlockPos pos, AABB body) {
        return level.getBlockState(pos).getCollisionShape(level, pos).toAabbs().stream()
                .anyMatch(box -> box.move(pos).intersects(body.deflate(TOUCHING_TOLERANCE)));
    }

    public static AABB bodyAt(ServerPlayer player, Vec3 feet) {
        return player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
    }

    public static Stream<BlockPos> blocksTouching(AABB box) {
        return BlockPos.betweenClosedStream(box.deflate(TOUCHING_TOLERANCE));
    }

    public static boolean canBurrowThrough(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        return level.isLoaded(pos)
                && BurrowGround.of(level.getBlockState(pos)).filter(ground -> ground.isOpenTo(player)).isPresent()
                && !PlacedBlocks.isPlacedBySomeoneElse(player, pos) && level.mayInteract(player, pos)
                && !isKeptOutByAStructure(player, pos);
    }

    private static boolean isKeptOutByAStructure(ServerPlayer player, BlockPos pos) {
        return AbilityAPI.isKeptOutByAStructureAt(player, ReverieAbilities.BURROW.get(), pos);
    }

    private static boolean canPassThrough(ServerPlayer player, BlockPos pos, AABB body) {
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || isKeptOutByAStructure(player, pos)) {
            return false;
        }
        return level.getFluidState(pos).isEmpty() && !collidesWith(level, pos, body)
                || canBurrowThrough(player, pos);
    }

    private static boolean isEarth(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && BurrowGround.of(level.getBlockState(pos)).isPresent();
    }
}
