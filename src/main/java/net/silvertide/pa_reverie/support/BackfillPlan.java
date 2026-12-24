package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record BackfillPlan(List<BlockPos> blocks, Optional<BoundingBox> surveyToFill) {
    public static final double AIM_REACH_BLOCKS = 16;

    private static final int[] PATH_LENGTH_BY_LEVEL = {6, 9, 12};
    private static final int[] PILLAR_HEIGHT_BY_LEVEL = {4, 6, 8};
    private static final int BLOCKS_EITHER_SIDE_OF_A_PATH = 1;
    private static final float STEEPEST_PITCH_FOR_A_BRIDGE = 30;
    private static final float STEEPEST_PITCH_FOR_STAIRS = 65;

    public static BackfillPlan aimedBy(Player player, int abilityLevel, Optional<BoundingBox> survey) {
        List<BlockPos> blocksInSurvey = survey.filter(box -> isAimingIntoFromOutside(player, box))
                .map(box -> emptySpaceFromTheBottom(player, box))
                .orElse(List.of());
        if (!blocksInSurvey.isEmpty()) {
            return new BackfillPlan(blocksInSurvey, survey);
        }
        int levelIndex = Math.clamp(abilityLevel, 1, PATH_LENGTH_BY_LEVEL.length) - 1;
        float pitch = Math.abs(player.getXRot());
        List<BlockPos> blocks = pitch > STEEPEST_PITCH_FOR_STAIRS
                ? pillarUnder(player, PILLAR_HEIGHT_BY_LEVEL[levelIndex])
                : pathAheadOf(player, PATH_LENGTH_BY_LEVEL[levelIndex], risePerStep(player));
        return new BackfillPlan(blocks, Optional.empty());
    }

    public boolean mayUseFallingEarth() {
        return surveyToFill.isPresent();
    }

    static boolean canBeFilled(Level level, BlockPos pos) {
        return level.isLoaded(pos) && !level.isOutsideBuildHeight(pos) && level.getBlockState(pos).canBeReplaced();
    }

    private static boolean isAimingIntoFromOutside(Player player, BoundingBox box) {
        AABB survey = AABB.of(box);
        Vec3 eyes = player.getEyePosition();
        Vec3 reachEnd = eyes.add(player.getLookAngle().scale(AIM_REACH_BLOCKS));
        return !survey.contains(player.position()) && survey.clip(eyes, reachEnd).isPresent();
    }

    private static List<BlockPos> emptySpaceFromTheBottom(Player player, BoundingBox box) {
        return BlockPos.betweenClosedStream(box)
                .filter(pos -> canBeFilled(player.level(), pos))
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
            for (int across = -BLOCKS_EITHER_SIDE_OF_A_PATH; across <= BLOCKS_EITHER_SIDE_OF_A_PATH; across++) {
                BlockPos pos = ground.relative(forward, step).relative(right, across).above(step * risePerStep);
                if (canBeFilled(player.level(), pos)) {
                    blocks.add(pos);
                }
            }
        }
        return blocks;
    }

    private static List<BlockPos> pillarUnder(Player player, int height) {
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos next = groundUnder(player).above();
        while (player.onGround() && blocks.size() < height && canBeFilled(player.level(), next)
                && player.level().noCollision(player, player.getBoundingBox().move(0, blocks.size() + 1, 0))) {
            blocks.add(next);
            next = next.above();
        }
        return blocks;
    }

    private static BlockPos groundUnder(Player player) {
        BlockPos feet = player.blockPosition();
        return player.onGround() ? feet.atY(player.getOnPos().getY()) : feet.below();
    }
}
