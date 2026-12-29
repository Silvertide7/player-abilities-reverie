package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.registry.ReverieAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record BackfillPlan(List<BlockPos> blocks, Optional<BoundingBox> surveyToFill, Shape shape) {
    public enum Shape { FILL, BRIDGE, STAIRS, PILLAR, LANDING }

    public static final BackfillPlan NOTHING = new BackfillPlan(List.of(), Optional.empty(), Shape.FILL);
    public static final double AIM_REACH_BLOCKS = 16;

    private static final int[] PATH_LENGTH_BY_LEVEL = {6, 9, 12};
    private static final int[] PILLAR_HEIGHT_BY_LEVEL = {4, 6, 8};
    private static final int BLOCKS_EITHER_SIDE_OF_A_PATH = 1;
    private static final float STEEPEST_PITCH_FOR_A_BRIDGE = 30;
    private static final float STEEPEST_PITCH_FOR_STAIRS = 65;
    private static final int STEPS_A_CAUSEWAY_KEEPS_AHEAD = 3;
    private static final double TALLEST_BLOCK_TO_STEP_OVER = 0.6;
    private static final float SHORTEST_FALL_TO_CATCH = 3;
    private static final int TICKS_OF_FALLING_BEFORE_THE_LANDING = 4;

    public static BackfillPlan aimedBy(Player player, int abilityLevel, Optional<BoundingBox> survey) {
        if (isFallingWithSoftLanding(player)) {
            return new BackfillPlan(landingBelow(player), Optional.empty(), Shape.LANDING);
        }
        List<BlockPos> blocksInSurvey = survey.filter(box -> isAimingIntoFromOutside(player, box))
                .map(box -> emptySpaceFromTheBottom(player, box))
                .orElse(List.of());
        if (!blocksInSurvey.isEmpty()) {
            return new BackfillPlan(blocksInSurvey, survey, Shape.FILL);
        }
        if (player.isPassenger()) {
            return NOTHING;
        }
        int levelIndex = Math.clamp(abilityLevel, 1, PATH_LENGTH_BY_LEVEL.length) - 1;
        if (Math.abs(player.getXRot()) > STEEPEST_PITCH_FOR_STAIRS) {
            return new BackfillPlan(pillarUnder(player, PILLAR_HEIGHT_BY_LEVEL[levelIndex]), Optional.empty(),
                    Shape.PILLAR);
        }
        int risePerStep = risePerStep(player);
        return new BackfillPlan(pathAheadOf(player, PATH_LENGTH_BY_LEVEL[levelIndex], risePerStep), Optional.empty(),
                risePerStep == 0 ? Shape.BRIDGE : Shape.STAIRS);
    }

    static List<BlockPos> nextStepsOfACauseway(Player player) {
        return pathAheadOf(player, STEPS_A_CAUSEWAY_KEEPS_AHEAD, 0);
    }

    private static boolean isFallingWithSoftLanding(Player player) {
        return player.getAttributeValue(ReverieAttributes.BACKFILL_SOFT_LANDING) >= 1
                && player.fallDistance > SHORTEST_FALL_TO_CATCH
                && !player.onGround() && !player.isPassenger() && !player.isFallFlying()
                && !player.getAbilities().flying && !player.isInWater();
    }

    private static List<BlockPos> landingBelow(Player player) {
        int mostBlocksBelow = 1 + Mth.ceil(-player.getKnownMovement().y * TICKS_OF_FALLING_BEFORE_THE_LANDING);
        BlockPos middle = player.blockPosition().below();
        for (int below = 1; below < mostBlocksBelow && canBeFilled(player, middle.below())
                && player.level().getFluidState(middle.below()).isEmpty(); below++) {
            middle = middle.below();
        }
        return BlockPos.betweenClosedStream(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))
                .filter(pos -> canBeFilled(player, pos)).map(BlockPos::immutable).toList();
    }

    public boolean mayUseFallingEarth() {
        return surveyToFill.isPresent();
    }

    static boolean canBeFilled(Player player, BlockPos pos) {
        Level level = player.level();
        return level.isLoaded(pos) && !level.isOutsideBuildHeight(pos)
                && level.getBlockState(pos).canBeReplaced()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && player.mayBuild() && level.mayInteract(player, pos);
    }

    private static boolean isAimingIntoFromOutside(Player player, BoundingBox box) {
        AABB survey = AABB.of(box);
        Vec3 eyes = player.getEyePosition();
        Vec3 reachEnd = eyes.add(player.getLookAngle().scale(AIM_REACH_BLOCKS));
        return !survey.contains(player.position())
                && survey.clip(eyes, reachEnd).filter(entry -> hasClearLineOfSight(player, eyes, entry)).isPresent();
    }

    private static boolean hasClearLineOfSight(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                player)).getType() == HitResult.Type.MISS;
    }

    private static List<BlockPos> emptySpaceFromTheBottom(Player player, BoundingBox box) {
        return BlockPos.betweenClosedStream(box)
                .filter(pos -> canBeFilled(player, pos))
                .map(BlockPos::immutable)
                .sorted(Comparator.comparingInt(BlockPos::getY))
                .toList();
    }

    private static int risePerStep(Player player) {
        if (Math.abs(player.getXRot()) <= STEEPEST_PITCH_FOR_A_BRIDGE) {
            return 0;
        }
        return player.getXRot() < 0 ? 1 : -1;
    }

    private static List<BlockPos> pathAheadOf(Player player, int length, int risePerStep) {
        BlockPos ground = groundUnder(player);
        Direction forward = player.getDirection();
        Direction right = forward.getClockWise();
        List<BlockPos> blocks = new ArrayList<>();
        int firstStep = risePerStep == 0 ? 0 : 1;
        for (int step = firstStep; step <= length; step++) {
            BlockPos middleOfStep = ground.relative(forward, step).above(step * risePerStep);
            if (step > 0 && hasBlockTooTallToStepOver(player, middleOfStep)) {
                break;
            }
            for (int across = -BLOCKS_EITHER_SIDE_OF_A_PATH; across <= BLOCKS_EITHER_SIDE_OF_A_PATH; across++) {
                BlockPos pos = middleOfStep.relative(right, across);
                if (canBeFilled(player, pos) && !hasBlockTooTallToStepOver(player, pos)) {
                    blocks.add(pos);
                }
            }
        }
        return blocks;
    }

    private static boolean hasBlockTooTallToStepOver(Player player, BlockPos step) {
        BlockPos onTop = step.above();
        return player.level().getBlockState(onTop).getCollisionShape(player.level(), onTop).max(Direction.Axis.Y)
                > TALLEST_BLOCK_TO_STEP_OVER;
    }

    private static List<BlockPos> pillarUnder(Player player, int height) {
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos next = groundUnder(player).above();
        while (player.onGround() && blocks.size() < height && canBeFilled(player, next)
                && hasRoomToStandOn(player, next)) {
            blocks.add(next);
            next = next.above();
        }
        return blocks;
    }

    private static boolean hasRoomToStandOn(Player player, BlockPos pos) {
        double rise = pos.getY() + 1 - player.getY();
        return player.level().noCollision(player, player.getBoundingBox().move(0, rise, 0));
    }

    private static BlockPos groundUnder(Player player) {
        BlockPos feet = player.blockPosition();
        return player.onGround() ? feet.atY(player.getOnPos().getY()) : feet.below();
    }
}
