package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.network.SurveyPacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityTickJobs;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class PlayerSurveys {
    private static final int MOST_TICKS_BETWEEN_CLICKS_OF_A_HELD_BUTTON = 6;
    private static final int TICKS_PER_SECOND = 20;
    private static final int MOST_TICKS_A_SURVEY_STAYS_LOOSE = 30 * TICKS_PER_SECOND;
    private static final int EXTRA_BLOCKS_UNDERMINED_WHILE_LOOSE = 1;
    private static final int TICKS_BETWEEN_CRUMBLING_BLOCKS = 1;
    private static final double SHARE_OF_THE_DISTANCE_LIMIT_THAT_WARNS = 0.75;
    private static final float STAKE_VOLUME = 0.7f;
    private static final float FIRST_CORNER_PITCH = 0.9f;
    private static final float STAKED_PITCH = 1.2f;

    private static final class Plan {
        private final ResourceKey<Level> dimension;
        private BlockPos firstCorner;
        private int blocksBelowTheCorners;
        private StakedSurvey survey;
        private BoundingBox finishedSurvey;
        private boolean isWarnedOfDistance;
        private int serverTickOfLastClick = -MOST_TICKS_BETWEEN_CLICKS_OF_A_HELD_BUTTON - 1;

        private Plan(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }

        private boolean isWaitingToBeFinished() {
            return survey != null || firstCorner != null;
        }

        private BoundingBox ground() {
            if (survey != null) {
                return survey.box;
            }
            return firstCorner != null ? new BoundingBox(firstCorner) : finishedSurvey;
        }
    }

    private final Map<ServerPlayer, Plan> planByPlayer = new WeakHashMap<>();

    public Optional<BoundingBox> surveyOf(ServerPlayer player) {
        return stakedSurveyOf(player).map(survey -> survey.box);
    }

    public Optional<BoundingBox> surveyToBackfill(ServerPlayer player) {
        return surveyOf(player).or(() -> Optional.ofNullable(planByPlayer.get(player))
                .filter(plan -> plan.dimension == player.level().dimension())
                .map(plan -> plan.finishedSurvey));
    }

    public List<BlockPos> blocksLeftFromTheTop(ServerPlayer player, Predicate<BlockPos> isWantedAfterThose) {
        Comparator<BlockPos> fromTheTopThenNearest = Comparator.<BlockPos>comparingInt(pos -> -pos.getY())
                .thenComparingDouble(pos -> pos.distToCenterSqr(player.position()));
        return stakedSurveyOf(player)
                .map(survey -> Stream.concat(survey.blocksLeft(player.serverLevel()).sorted(fromTheTopThenNearest),
                                BlockPos.betweenClosedStream(survey.box).filter(isWantedAfterThose)
                                        .map(BlockPos::immutable).sorted(fromTheTopThenNearest))
                        .toList())
                .orElse(List.of());
    }

    public void holdOpenWhileExcavating(ServerPlayer player, boolean isBeingExcavated) {
        stakedSurveyOf(player).ifPresent(survey -> survey.isBeingExcavated = isBeingExcavated);
    }

    public void rememberItWasExcavated(ServerPlayer player) {
        stakedSurveyOf(player).ifPresent(StakedSurvey::rememberItWasExcavated);
    }

    public boolean hasNothingLeftToDig(ServerPlayer player) {
        return stakedSurveyOf(player)
                .filter(survey -> survey.blocksLeft(player.serverLevel()).findAny().isEmpty()).isPresent();
    }

    public double findChance(ServerPlayer player, BlockPos naturalEarth) {
        return stakedSurveyOf(player).filter(survey -> survey.box.isInside(naturalEarth))
                .map(survey -> SurveyFinds.chancePerBlock(player) + SurveySoil.EXTRA_FIND_CHANCE_IN_GRAVEL
                        * survey.strengthOfSoil(SurveySoil.GRAVEL, player, naturalEarth))
                .orElse(0.0);
    }

    public void maybeUnearthSomething(ServerPlayer player, BlockPos dugPos, double findChance) {
        stakedSurveyOf(player)
                .ifPresent(survey -> SurveyFinds.maybeUnearthSomething(player, survey, dugPos, findChance));
    }

    public void countBlockThatPaysNoBonus(ServerPlayer player, BlockPos pos) {
        stakedSurveyOf(player).filter(survey -> survey.box.isInside(pos))
                .ifPresent(StakedSurvey::countBlockThatPaysNoBonus);
    }

    public void loosenColumnFromBelow(ServerPlayer player, BlockPos burrowPos) {
        double secondsPerColumn = player.getAttributeValue(ReverieAttributes.BURROW_MOLE_RUN);
        if (secondsPerColumn <= 0) {
            return;
        }
        stakedSurveyOf(player).filter(survey -> burrowPos.getY() <= survey.box.maxY()
                && survey.box.isInside(burrowPos.atY(survey.box.minY()))).ifPresent(survey -> {
            if (survey.columnsLoosened.add(burrowPos.atY(survey.box.minY()))) {
                survey.looseSecondsEarned += secondsPerColumn;
            }
        });
    }

    public void startLooseTimeEarnedFromBelow(ServerPlayer player) {
        stakedSurveyOf(player).filter(survey -> survey.looseSecondsEarned >= 1).ifPresent(survey -> {
            long now = player.level().getGameTime();
            long ticksLoose = Math.min(MOST_TICKS_A_SURVEY_STAYS_LOOSE, Math.max(0, survey.gameTimeItSettles - now)
                    + (long) (survey.looseSecondsEarned * TICKS_PER_SECOND));
            survey.looseSecondsEarned = 0;
            survey.gameTimeItSettles = now + ticksLoose;
            sync(player);
            tell(player, "burrow_loosened_survey", ticksLoose / TICKS_PER_SECOND);
        });
    }

    public long gameTimeSurveySettles(ServerPlayer player) {
        return stakedSurveyOf(player).map(survey -> survey.gameTimeItSettles).orElse(0L);
    }

    public Optional<BlockPos> looseEarthOf(ServerPlayer player) {
        return stakedSurveyOf(player).map(survey -> survey.looseBlock);
    }

    private Optional<StakedSurvey> stakedSurveyOf(ServerPlayer player) {
        return Optional.ofNullable(planByPlayer.get(player))
                .filter(plan -> plan.dimension == player.level().dimension())
                .map(plan -> plan.survey);
    }

    public void tap(ServerPlayer player, BlockPos tappedPos) {
        int serverTick = player.server.getTickCount();
        Plan plan = planByPlayer.get(player);
        if (plan == null || plan.dimension != player.level().dimension()) {
            plan = new Plan(player.level().dimension());
            planByPlayer.put(player, plan);
        }
        boolean held = serverTick - plan.serverTickOfLastClick <= MOST_TICKS_BETWEEN_CLICKS_OF_A_HELD_BUTTON;
        plan.serverTickOfLastClick = serverTick;
        if (held) {
            return;
        }
        if (plan.survey != null) {
            if (tappedPos.equals(plan.survey.posThatClearsItIfTappedAgain)) {
                clear(player, plan);
            } else {
                plan.survey.posThatClearsItIfTappedAgain = tappedPos.immutable();
                tell(player, plan.survey.hasFinds() ? "survey_already_staked_with_finds" : "survey_already_staked",
                        plan.survey.blocksLeft(player.serverLevel()).count());
            }
        } else if (plan.firstCorner == null) {
            plan.firstCorner = tappedPos.immutable();
            plan.finishedSurvey = null;
            plan.blocksBelowTheCorners = 0;
            tell(player, "survey_first_corner");
            playStakeSound(player, FIRST_CORNER_PITCH);
            sync(player);
        } else if (plan.firstCorner.equals(tappedPos) && plan.blocksBelowTheCorners == 0) {
            clear(player, plan);
        } else {
            stakeIfAllowed(player, plan, SurveyBox.between(plan.firstCorner, tappedPos, plan.blocksBelowTheCorners));
        }
    }

    public void setDepth(ServerPlayer player, BlockPos firstCorner, int blocksBelowTheCorners) {
        Plan plan = planByPlayer.get(player);
        if (plan != null && firstCorner.equals(plan.firstCorner)) {
            plan.blocksBelowTheCorners = SurveyBox.clampDepth(blocksBelowTheCorners, mostBlocksInASurvey(player));
        }
    }

    private void clear(ServerPlayer player, Plan plan) {
        tellIfFindsAreLost(player, plan);
        plan.firstCorner = null;
        plan.survey = null;
        sync(player);
        tell(player, "survey_cleared");
    }

    public void onAnyBlockBroken(ServerPlayer player, BlockPos brokenPos) {
        stakedSurveyOf(player).filter(survey -> survey.box.isInside(brokenPos))
                .ifPresent(survey -> survey.lastBlocksWereTried = false);
    }

    public Optional<BoundingBox> surveyStoodOnBy(ServerPlayer player) {
        return surveyOf(player).filter(box -> box.inflatedBy(1).isInside(player.blockPosition()));
    }

    public double extraShareOfGritFrom(ServerPlayer player, BlockPos dugPos) {
        return stakedSurveyOf(player).filter(survey -> survey.box.isInside(dugPos))
                .map(survey -> SurveySoil.EXTRA_SHARE_OF_GRIT_IN_CLAY
                        * survey.strengthOfSoil(SurveySoil.CLAY, player, dugPos))
                .orElse(0.0);
    }

    public void onBlockDugByHand(ServerPlayer player, BlockPos dugPos) {
        stakedSurveyOf(player).filter(survey -> survey.box.isInside(dugPos)).ifPresent(survey -> {
            survey.countDugBlock();
            survey.posThatClearsItIfTappedAgain = null;
            SurveyFinds.maybeUnearthSomething(player, survey, dugPos, findChance(player, dugPos));
            SurveyCrumbling.caveInOrLoosenEarthNearby(player, survey, dugPos);
            startCrumblingIfAnythingShould(player, survey);
            int blocksToUndermine = blocksUnderminedByDigging(player, dugPos);
            if (blocksToUndermine > 0) {
                undermineAtTheEndOfThisTick(player, dugPos, blocksToUndermine);
            }
        });
    }

    public int blocksUnderminedByDigging(ServerPlayer player, BlockPos dugPos) {
        double soilStrength = stakedSurveyOf(player)
                .map(survey -> survey.strengthOfSoil(SurveySoil.SAND, player, dugPos)).orElse(0.0);
        boolean isLoose = player.level().getGameTime() < gameTimeSurveySettles(player);
        double averageBlocks = player.getAttributeValue(ReverieAttributes.GRIT_UNDERMINE)
                + SurveySoil.CHANCE_TO_UNDERMINE_IN_SAND * soilStrength;
        return (int) (averageBlocks + player.getRandom().nextDouble())
                + (isLoose ? EXTRA_BLOCKS_UNDERMINED_WHILE_LOOSE : 0);
    }

    private void undermineAtTheEndOfThisTick(ServerPlayer player, BlockPos dugPos, int mostBlocks) {
        AbilityTickJobs.schedule(player, 1, serverPlayer -> {
            undermine(serverPlayer, dugPos, mostBlocks);
            return false;
        });
    }

    public void undermine(ServerPlayer player, BlockPos dugPos, int mostBlocks) {
        stakedSurveyOf(player).ifPresent(survey ->
                SurveyCrumbling.bringDownTheColumnAbove(player, survey, dugPos, mostBlocks));
    }

    private void startCrumblingIfAnythingShould(ServerPlayer player, StakedSurvey survey) {
        if (!survey.crumblingBlocks.isEmpty() && !survey.isCrumbling) {
            survey.isCrumbling = true;
            AbilityTickJobs.schedule(player, TICKS_BETWEEN_CRUMBLING_BLOCKS, this::crumbleNextBlock);
        }
    }

    public boolean crumbleNextBlock(ServerPlayer player) {
        StakedSurvey survey = stakedSurveyOf(player).orElse(null);
        if (survey == null || survey.crumblingBlocks.isEmpty()) {
            return false;
        }
        survey.isCrumbling = false;
        SurveyCrumbling.crumbleNextBlock(player, survey);
        survey.isCrumbling = !survey.crumblingBlocks.isEmpty();
        return survey.isCrumbling;
    }

    public void endIfLeftBehindOrGritIsLost(ServerPlayer player) {
        Plan plan = planByPlayer.get(player);
        if (plan == null) {
            return;
        }
        boolean hasGrit = gritLevel(player) > 0;
        double blocksAway = blocksAwayFrom(plan, player);
        int mostBlocksAway = ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_AWAY.get();
        if (hasGrit && blocksAway <= mostBlocksAway) {
            warnOnceWhenFarAway(player, plan, blocksAway > mostBlocksAway * SHARE_OF_THE_DISTANCE_LIMIT_THAT_WARNS);
            return;
        }
        end(player);
        if (plan.isWaitingToBeFinished()) {
            tell(player, hasGrit ? "survey_left_behind" : "survey_ended");
        }
    }

    public Optional<FinishedSurvey> updateAndFinishIfCleared(ServerPlayer player) {
        StakedSurvey survey = stakedSurveyOf(player).orElse(null);
        if (survey == null) {
            return Optional.empty();
        }
        SurveyCrumbling.trickleOrSettleLooseEarth(player, survey);
        if (survey.isBeingExcavated) {
            return Optional.empty();
        }
        SurveyCrumbling.crumbleTheLastBlocks(player, survey);
        startCrumblingIfAnythingShould(player, survey);
        if (!survey.hasStayedClearSinceLastCheck(player.serverLevel())) {
            return Optional.empty();
        }
        Plan plan = planByPlayer.get(player);
        plan.survey = null;
        plan.finishedSurvey = survey.box;
        sync(player);
        SurveyFinds.giveAll(player, survey);
        return Optional.of(survey.finished());
    }

    private static void warnOnceWhenFarAway(ServerPlayer player, Plan plan, boolean isFarAway) {
        if (isFarAway && !plan.isWarnedOfDistance && plan.isWaitingToBeFinished()) {
            tell(player, "survey_far_away");
        }
        plan.isWarnedOfDistance = isFarAway;
    }

    private static double blocksAwayFrom(Plan plan, ServerPlayer player) {
        if (plan.dimension != player.level().dimension()) {
            return Double.POSITIVE_INFINITY;
        }
        BoundingBox ground = plan.ground();
        return ground == null ? 0 : Math.sqrt(AABB.of(ground).distanceToSqr(player.position()));
    }

    public void end(ServerPlayer player) {
        Plan plan = planByPlayer.remove(player);
        sync(player);
        if (plan != null) {
            tellIfFindsAreLost(player, plan);
        }
    }

    private static void tellIfFindsAreLost(ServerPlayer player, Plan plan) {
        if (plan.survey != null) {
            SurveyFinds.tellIfLost(player, plan.survey);
        }
    }

    public void syncIfStaked(ServerPlayer player) {
        if (planByPlayer.containsKey(player)) {
            sync(player);
        }
    }

    private void sync(ServerPlayer player) {
        Plan plan = planByPlayer.get(player);
        PacketDistributor.sendToPlayer(player, plan == null ? SurveyPacket.NOTHING_STAKED : new SurveyPacket(
                Optional.ofNullable(plan.firstCorner),
                Optional.ofNullable(plan.survey).map(survey -> survey.box),
                Optional.ofNullable(plan.finishedSurvey),
                mostBlocksInASurvey(player), gameTimeSurveySettles(player)));
    }

    private void stakeIfAllowed(ServerPlayer player, Plan plan, BoundingBox box) {
        int mostBlocks = mostBlocksInASurvey(player);
        if (SurveyBox.blocksIn(box) > mostBlocks) {
            tell(player, "survey_too_large", SurveyBox.blocksIn(box), mostBlocks);
            return;
        }
        plan.survey = new StakedSurvey(player.serverLevel(), box);
        plan.firstCorner = null;
        tell(player, plan.survey.hasEnoughEarthForFinds ? "survey_staked" : "survey_staked_without_finds",
                box.getXSpan(), box.getYSpan(), box.getZSpan());
        if (player.getAttributeValue(ReverieAttributes.GRIT_READ_THE_SOIL) > 0) {
            plan.survey.soil.ifPresent(soil -> AbilityAPI.showMessage(player,
                    Component.translatable("message.pa_reverie.survey_soil_" + soil.id())));
        }
        playStakeSound(player, STAKED_PITCH);
        sync(player);
    }

    private static int gritLevel(ServerPlayer player) {
        return AbilityAPI.getPassiveLevel(player, ReverieAbilities.GRIT.get());
    }

    private static int mostBlocksInASurvey(ServerPlayer player) {
        return GritAbility.mostBlocksInASurvey(gritLevel(player));
    }

    private static void tell(ServerPlayer player, String messageKey, Object... details) {
        player.displayClientMessage(Component.translatable("message.pa_reverie." + messageKey, details), true);
    }

    private static void playStakeSound(ServerPlayer player, float pitch) {
        player.playNotifySound(SoundEvents.SHOVEL_FLATTEN, SoundSource.PLAYERS, STAKE_VOLUME, pitch);
    }
}
