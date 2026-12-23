package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class SurveyCrumbling {
    private static final int TICKS_PER_SECOND = 20;
    private static final int MOST_BLOCKS_BETWEEN_A_DIG_AND_LOOSE_EARTH = 3;
    private static final int BLOCKS_DUG_FOR_EACH_LAST_BLOCK_THAT_CRUMBLES = 4;
    private static final int CRUMBS_PER_TRICKLE = 12;
    private static final int SPARKLES_PER_TRICKLE = 4;
    private static final double TRICKLE_SPREAD = 0.35;
    private static final float LOOSE_EARTH_VOLUME = 1.0f;
    private static final float LOOSE_EARTH_PITCH = 0.8f;

    private static boolean isBlockCrumbling;

    private SurveyCrumbling() {
    }

    public static boolean isBlockCrumbling() {
        return isBlockCrumbling;
    }

    static void bringDownTheColumnAbove(ServerPlayer player, StakedSurvey survey, BlockPos dugPos) {
        ServerLevel level = player.serverLevel();
        if (level.getBlockState(dugPos).is(GritAbility.GRIT_BLOCKS)) {
            return;
        }
        List<BlockPos> column = new ArrayList<>();
        int mostBlocks = (int) player.getAttributeValue(ReverieAttributes.GRIT_UNDERMINE);
        for (BlockPos pos = dugPos.above(); column.size() < mostBlocks && canBeUndermined(level, survey, pos);
                pos = pos.above()) {
            column.add(pos);
        }
        for (BlockPos pos : column.reversed()) {
            if (isHoldingAShovelWithWearLeft(player) && crumble(player, pos)) {
                survey.countUnderminedBlock();
            }
        }
    }

    private static boolean canBeUndermined(ServerLevel level, StakedSurvey survey, BlockPos pos) {
        return survey.box.isInside(pos) && !pos.equals(survey.looseBlock) && isNaturalEarth(level, pos)
                && !PlayerBlockBreaker.holdsBackFluid(level, pos);
    }

    static void caveInOrLoosenEarthNearby(ServerPlayer player, StakedSurvey survey, BlockPos dugPos) {
        if (dugPos.equals(survey.looseBlock)) {
            survey.looseBlock = null;
            crumbleFromTheTop(survey, connectedEarth(player.serverLevel(), survey, dugPos));
        } else if (survey.looseBlock == null
                && player.getRandom().nextFloat() < player.getAttributeValue(ReverieAttributes.GRIT_LOOSE_EARTH_CHANCE)) {
            loosenEarthNear(player, survey, dugPos);
        }
    }

    static void trickleOrSettleLooseEarth(ServerPlayer player, StakedSurvey survey) {
        if (survey.looseBlock == null) {
            return;
        }
        if (player.server.getTickCount() >= survey.serverTickLooseBlockSettles
                || !isNaturalEarth(player.serverLevel(), survey.looseBlock)) {
            survey.looseBlock = null;
        } else {
            trickle(player, survey.looseBlock);
        }
    }

    static void crumbleTheLastBlocks(ServerPlayer player, StakedSurvey survey) {
        int mostLastBlocks = Math.min((int) player.getAttributeValue(ReverieAttributes.GRIT_CRUMBLING_FINISH),
                survey.blocksDug / BLOCKS_DUG_FOR_EACH_LAST_BLOCK_THAT_CRUMBLES);
        if (mostLastBlocks <= 0 || survey.lastBlocksWereTried || !survey.crumblingBlocks.isEmpty()
                || survey.blocksDug < ServerConfigs.GRIT_SURVEY_FEWEST_BLOCKS_FOR_BONUS.get()) {
            return;
        }
        List<BlockPos> lastBlocks = survey.blocksLeft(player.serverLevel()).limit(mostLastBlocks + 1L).toList();
        if (!lastBlocks.isEmpty() && lastBlocks.size() <= mostLastBlocks) {
            survey.lastBlocksWereTried = true;
            crumbleFromTheTop(survey, lastBlocks);
        }
    }

    private static void crumbleFromTheTop(StakedSurvey survey, List<BlockPos> blocks) {
        blocks.stream().sorted(Comparator.comparingInt(pos -> -pos.getY())).forEach(survey.crumblingBlocks::add);
    }

    static void crumbleNextBlock(ServerPlayer player, StakedSurvey survey) {
        if (!isHoldingAShovelWithWearLeft(player)) {
            survey.crumblingBlocks.clear();
            return;
        }
        BlockPos pos = survey.crumblingBlocks.remove();
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || PlayerBlockBreaker.holdsBackFluid(level, pos)) {
            return;
        }
        boolean isNatural = isNaturalEarth(level, pos);
        if (level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS)
                && crumble(player, pos) && isNatural) {
            survey.countDugBlock();
        }
    }

    private static boolean crumble(ServerPlayer player, BlockPos pos) {
        isBlockCrumbling = true;
        try {
            return PlayerBlockBreaker.destroyAsPlayer(player, pos, false);
        } finally {
            isBlockCrumbling = false;
        }
    }

    private static boolean isHoldingAShovelWithWearLeft(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        return held.is(ItemTags.SHOVELS)
                && (!held.isDamageableItem() || held.getMaxDamage() - held.getDamageValue() > 1);
    }

    private static List<BlockPos> connectedEarth(ServerLevel level, StakedSurvey survey, BlockPos dugPos) {
        List<BlockPos> connected = new ArrayList<>();
        int mostBlocks = ServerConfigs.GRIT_CAVE_IN_MOST_BLOCKS.get();
        BlockPos.breadthFirstTraversal(dugPos, mostBlocks, mostBlocks + 1,
                (pos, visit) -> {
                    for (Direction direction : Direction.values()) {
                        visit.accept(pos.relative(direction));
                    }
                },
                pos -> survey.box.isInside(pos) && isNaturalEarth(level, pos) && connected.add(pos));
        connected.remove(dugPos);
        return connected;
    }

    private static void loosenEarthNear(ServerPlayer player, StakedSurvey survey, BlockPos dugPos) {
        ServerLevel level = player.serverLevel();
        int reach = MOST_BLOCKS_BETWEEN_A_DIG_AND_LOOSE_EARTH;
        List<BlockPos> candidates = BlockPos.betweenClosedStream(
                        dugPos.offset(-reach, -reach, -reach), dugPos.offset(reach, reach, reach))
                .filter(pos -> !pos.equals(dugPos) && survey.box.isInside(pos)
                        && isNaturalEarth(level, pos) && isExposedOnceDug(level, pos, dugPos)
                        && !PlayerBlockBreaker.holdsBackFluid(level, pos))
                .map(BlockPos::immutable)
                .toList();
        if (candidates.isEmpty()) {
            return;
        }
        survey.looseBlock = candidates.get(player.getRandom().nextInt(candidates.size()));
        survey.serverTickLooseBlockSettles = player.server.getTickCount()
                + ServerConfigs.GRIT_LOOSE_EARTH_SECONDS.get() * TICKS_PER_SECOND;
        level.playSound(null, survey.looseBlock, SoundEvents.BRUSH_GRAVEL, SoundSource.BLOCKS,
                LOOSE_EARTH_VOLUME, LOOSE_EARTH_PITCH);
        trickle(player, survey.looseBlock);
    }

    private static void trickle(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(player, new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), false,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                CRUMBS_PER_TRICKLE, TRICKLE_SPREAD, TRICKLE_SPREAD, TRICKLE_SPREAD, 0.0);
        level.sendParticles(player, ParticleTypes.WAX_ON, false,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                SPARKLES_PER_TRICKLE, TRICKLE_SPREAD, TRICKLE_SPREAD, TRICKLE_SPREAD, 0.0);
    }

    private static boolean isNaturalEarth(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(GritAbility.GRIT_BLOCKS) && !PlacedBlocks.isPlaced(level, pos);
    }

    private static boolean isExposedOnceDug(ServerLevel level, BlockPos pos, BlockPos dugPos) {
        return Direction.stream().map(pos::relative)
                .anyMatch(side -> side.equals(dugPos) || !level.getBlockState(side).canOcclude());
    }
}
