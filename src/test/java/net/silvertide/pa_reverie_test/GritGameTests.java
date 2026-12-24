package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.ExcavateJob;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.pa_reverie.support.PlayerSurveys;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GritGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos DIG_POS = new BlockPos(2, 1, 2);
    private static final BlockPos SURVEY_CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos OPPOSITE_SURVEY_CORNER = new BlockPos(4, 2, 4);
    private static final int TICKS_BETWEEN_SEPARATE_CLICKS = 10;
    private static final int TICKS_FOR_SAND_TO_LAND = 30;
    private static final int TICKS_A_FOSSIL_IS_SAFE = 20;

    private GritGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fourNaturalBlocksDugWithAShovelEarnOneGrit(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            dig(helper, player, DIG_POS, Blocks.DIRT);
            dig(helper, player, DIG_POS, Blocks.SAND);
            dig(helper, player, DIG_POS, Blocks.GRAVEL);
            helper.assertTrue(grit(player) == 0, "three blocks already earned a whole Grit");
            dig(helper, player, DIG_POS, Blocks.CLAY);
            helper.assertTrue(grit(player) == 1, "four blocks earned " + grit(player) + " Grit, not 1");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void creativeAndAbilityBreaksEarnNothing(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int dug = 0; dug < 4; dug++) {
                helper.setBlock(DIG_POS, Blocks.DIRT);
                PlayerBlockBreaker.destroyAsPlayer(player, helper.absolutePos(DIG_POS), false);
                helper.assertBlockNotPresent(Blocks.DIRT, DIG_POS);
            }
            player.setGameMode(GameType.CREATIVE);
            for (int dug = 0; dug < 4; dug++) {
                helper.setBlock(DIG_POS, Blocks.DIRT);
                player.gameMode.destroyBlock(helper.absolutePos(DIG_POS));
            }
            helper.assertTrue(grit(player) == 0, "an ability or creative break earned Grit");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void switchingGritOffStopsEarningAndKeepsTheBar(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 5);
            AbilityAPI.setPassiveEnabled(player, ReverieAbilities.GRIT.get(), false);
            for (int dug = 0; dug < 4; dug++) {
                dig(helper, player, DIG_POS, Blocks.DIRT);
            }
            helper.assertTrue(grit(player) == 5, "with Grit off, digging brought 5 Grit to " + grit(player));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyEndsOnceItsOwnerGoesTooFarFromItsNearestEdge(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        int mostBlocksAway = ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_AWAY.get();
        helper.startSequence().thenIdle(1).thenExecute(() -> tap(helper, player, SURVEY_CORNER))
                .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
                    tap(helper, player, OPPOSITE_SURVEY_CORNER);
                    BlockPos nearestEdge = helper.absolutePos(OPPOSITE_SURVEY_CORNER);
                    player.moveTo(nearestEdge.east(mostBlocksAway).getCenter());
                    checkSurveyTwice(player);
                    helper.assertTrue(survey(player) != null, "the survey ended within the distance limit");
                    player.moveTo(nearestEdge.east(mostBlocksAway + 1).getCenter());
                    checkSurveyTwice(player);
                    helper.assertTrue(survey(player) == null, "the survey outlasted its owner leaving");
                    logOut(helper, player);
                }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSmallSurveyFinishesWithoutABonusAndRevokingGritEndsASurvey(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos besideDigPos = DIG_POS.east();
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(DIG_POS, Blocks.DIRT);
            helper.setBlock(besideDigPos, Blocks.DIRT);
            tap(helper, player, DIG_POS);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, besideDigPos);
            player.gameMode.destroyBlock(helper.absolutePos(DIG_POS));
            player.gameMode.destroyBlock(helper.absolutePos(besideDigPos));
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "a cleared small survey stayed open");
            dig(helper, player, DIG_POS, Blocks.DIRT);
            helper.assertTrue(grit(player) == 0, "a two-block survey paid a bonus");
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> tap(helper, player, DIG_POS))
                .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
                    tap(helper, player, besideDigPos);
                    helper.assertTrue(survey(player) != null, "a survey with nothing to dig was refused");
                    AbilityAPI.revoke(player, TEST_GRANT_SOURCE, ReverieAbilities.GRIT.get());
                    checkSurveyTwice(player);
                    helper.assertTrue(survey(player) == null, "the survey outlived Grit");
                    logOut(helper, player);
                }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSecondSurveyCannotBeStakedUntilTheFirstIsCleared(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos outside = SURVEY_CORNER.above(2);
        BlockPos otherOutside = OPPOSITE_SURVEY_CORNER.above(2);
        BoundingBox[] firstSurvey = new BoundingBox[1];
        var sequence = helper.startSequence().thenIdle(1);
        for (BlockPos tapped : new BlockPos[]{SURVEY_CORNER, OPPOSITE_SURVEY_CORNER}) {
            sequence.thenExecute(() -> tap(helper, player, tapped))
                    .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS);
        }
        sequence.thenExecute(() -> firstSurvey[0] = survey(player));
        for (BlockPos tapped : new BlockPos[]{outside, otherOutside}) {
            sequence.thenExecute(() -> {
                tap(helper, player, tapped);
                helper.assertTrue(firstSurvey[0].equals(survey(player)), "tapping outside changed the survey");
            }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS);
        }
        sequence.thenExecute(() -> {
            tap(helper, player, otherOutside);
            helper.assertTrue(survey(player) == null, "tapping outside twice did not clear the survey");
        });
        for (BlockPos tapped : new BlockPos[]{outside, otherOutside}) {
            sequence.thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS)
                    .thenExecute(() -> tap(helper, player, tapped));
        }
        sequence.thenExecute(() -> {
            helper.assertTrue(survey(player) != null, "no new survey could be staked after clearing");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void placedBlocksAndOtherToolsEarnNothing(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        var sequence = helper.startSequence();
        for (int dug = 0; dug < 4; dug++) {
            sequence.thenIdle(1).thenExecute(() -> {
                helper.setBlock(DIG_POS, Blocks.DIRT);
                PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(DIG_POS));
                player.gameMode.destroyBlock(helper.absolutePos(DIG_POS));
            });
        }
        sequence.thenExecute(() ->
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE)));
        for (int dug = 0; dug < 4; dug++) {
            sequence.thenIdle(1).thenExecute(() -> dig(helper, player, DIG_POS, Blocks.DIRT));
        }
        sequence.thenExecute(() -> {
            helper.assertTrue(grit(player) == 0, "placed blocks or a pickaxe earned Grit");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void clearingASurveyByHandPaysABonusOnce(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        var sequence = helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)) {
                helper.setBlock(pos, Blocks.DIRT);
            }
            tap(helper, player, SURVEY_CORNER);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, OPPOSITE_SURVEY_CORNER);
            helper.assertTrue(survey(player) != null, "two corner taps staked no survey");
        });
        for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)) {
            BlockPos surveyedPos = pos.immutable();
            sequence.thenIdle(1).thenExecute(() -> {
                checkSurveyTwice(player);
                helper.assertTrue(survey(player) != null, "the survey finished before it was cleared");
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(surveyedPos)), "nothing was dug");
            });
        }
        sequence.thenExecute(() -> {
            helper.assertTrue(grit(player) == 4, "16 dug blocks earned " + grit(player) + " Grit, not 4");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "a cleared survey stayed open");
            helper.assertTrue(grit(player) == 8, "clearing the survey brought Grit to " + grit(player) + ", not 8");
            checkSurveyTwice(player);
            helper.assertTrue(grit(player) == 8, "the survey bonus was paid twice");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyWaitsForSandAboveItToFallInBeforeItFinishes(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos besideDigPos = DIG_POS.east();
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(DIG_POS.below(), Blocks.STONE);
            helper.setBlock(DIG_POS, Blocks.DIRT);
            helper.setBlock(DIG_POS.above(), Blocks.SAND);
            tap(helper, player, DIG_POS);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, besideDigPos);
            player.gameMode.destroyBlock(helper.absolutePos(DIG_POS));
            ReverieAbilities.GRIT.get().updateSurvey(player);
            helper.assertTrue(survey(player) != null, "the survey finished before the sand above it fell");
        }).thenIdle(TICKS_FOR_SAND_TO_LAND).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.SAND, DIG_POS);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) != null, "the survey finished with sand in it");
            player.gameMode.destroyBlock(helper.absolutePos(DIG_POS));
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey stayed open after the sand was dug");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void cornersAtDifferentHeightsSetTheDepthAndHoldingTheClickDoesNothingMore(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> tap(helper, player, SURVEY_CORNER))
                .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
                    for (int click = 0; click < 3; click++) {
                        tap(helper, player, OPPOSITE_SURVEY_CORNER.above(2));
                    }
                    helper.assertTrue(survey(player) != null, "holding the staking click cleared the survey");
                    helper.assertTrue(survey(player).getYSpan() == 3, "the corners' heights did not set the depth");
                    logOut(helper, player);
                }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void settingTheDepthExtendsTheSurveyDownAndResetsWithEachFirstCorner(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        var sequence = helper.startSequence().thenIdle(1).thenExecute(() -> {
            tap(helper, player, SURVEY_CORNER);
            setDepth(helper, player, Integer.MAX_VALUE);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, OPPOSITE_SURVEY_CORNER);
            helper.assertTrue(survey(player) == null, "depth got a survey past the size limit");
            setDepth(helper, player, 3);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, OPPOSITE_SURVEY_CORNER);
            helper.assertTrue(survey(player) != null, "no survey was staked with a depth set");
            helper.assertTrue(survey(player).getYSpan() == 4, "the survey is not 4 blocks deep");
            helper.assertTrue(survey(player).maxY() == helper.absolutePos(SURVEY_CORNER).getY(),
                    "the depth went up, not down");
            setDepth(helper, player, 1);
            helper.assertTrue(survey(player).getYSpan() == 4, "the depth of a staked survey changed");
        });
        int tapsToClearTheSurveyThenStakeAndClearACorner = 4;
        for (int tap = 0; tap < tapsToClearTheSurveyThenStakeAndClearACorner; tap++) {
            sequence.thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS)
                    .thenExecute(() -> tap(helper, player, SURVEY_CORNER));
        }
        sequence.thenExecute(() -> helper.assertTrue(survey(player) == null, "the old depth outlived its corner"));
        sequence.thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, SURVEY_CORNER);
            setDepth(helper, player, 2);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, SURVEY_CORNER);
            helper.assertTrue(survey(player) != null && survey(player).getYSpan() == 3,
                    "tapping one block with a depth set did not stake a shaft");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyReachingBelowTheWorldCanStillBeFinished(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos lowestPos = helper.absolutePos(DIG_POS).atY(helper.getLevel().getMinBuildHeight());
        var blockThatWasThere = helper.getLevel().getBlockState(lowestPos);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.getLevel().setBlockAndUpdate(lowestPos, Blocks.DIRT.defaultBlockState());
            ReverieAbilities.GRIT.get().surveys().tap(player, lowestPos);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            ReverieAbilities.GRIT.get().surveys().tap(player, lowestPos.below());
            helper.assertTrue(survey(player) != null, "no survey was staked");
            helper.getLevel().setBlockAndUpdate(lowestPos, blockThatWasThere.is(Blocks.DIRT)
                    ? Blocks.BEDROCK.defaultBlockState() : blockThatWasThere);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "a survey below the world could not be finished");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyLargerThanTheLevelAllowsIsRefused(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> tap(helper, player, SURVEY_CORNER))
                .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
                    tap(helper, player, SURVEY_CORNER.offset(GritAbility.mostBlocksInASurvey(1), 0, 0));
                    helper.assertTrue(survey(player) == null, "a survey over the size limit was staked");
                }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
                    tap(helper, player, OPPOSITE_SURVEY_CORNER);
                    helper.assertTrue(survey(player) != null, "the first corner was lost after a refused survey");
                    logOut(helper, player);
                }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void placedSandIsStillPlacedWhereItLandsAndNaturalSandIsNot(GameTestHelper helper) {
        BlockPos placedLanding = new BlockPos(1, 2, 1);
        BlockPos naturalLanding = new BlockPos(4, 2, 4);
        helper.startSequence().thenExecute(() -> {
            helper.setBlock(placedLanding.below(), Blocks.STONE);
            helper.setBlock(naturalLanding.below(), Blocks.STONE);
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placedLanding.above(2)));
            helper.setBlock(placedLanding.above(2), Blocks.SAND);
            helper.setBlock(naturalLanding.above(2), Blocks.SAND);
        }).thenIdle(TICKS_FOR_SAND_TO_LAND).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.SAND, placedLanding);
            helper.assertBlockPresent(Blocks.SAND, naturalLanding);
            helper.assertTrue(isPlaced(helper, placedLanding), "placed sand was forgotten when it fell");
            helper.assertFalse(isPlaced(helper, placedLanding.above(2)), "the spot it fell from is still recorded");
            helper.assertFalse(isPlaced(helper, naturalLanding), "natural sand became placed by falling");
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void findsAreHandedOverOnlyWhenTheSurveyIsFinished(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            digWithACertainFind(helper, player, SURVEY_CORNER);
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "a find was handed over early");
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)) {
                helper.setBlock(pos, Blocks.AIR);
            }
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) > 0, "the find was not handed over");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void clearingASurveyLosesItsFinds(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player)
                .thenExecute(() -> digWithACertainFind(helper, player, SURVEY_CORNER))
                .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> tap(helper, player, OPPOSITE_SURVEY_CORNER))
                .thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
                    tap(helper, player, OPPOSITE_SURVEY_CORNER);
                    helper.assertTrue(survey(player) == null, "the survey was not cleared");
                    helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "a cleared survey kept its find");
                    logOut(helper, player);
                }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void looseEarthCavesInOnlyWithinTheSurveyAndPaysNoGrit(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        BlockPos outside = SURVEY_CORNER.below();
        BlockPos placed = SURVEY_CORNER.east();
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            helper.setBlock(outside, Blocks.DIRT);
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placed));
            player.getAttribute(ReverieAttributes.GRIT_LOOSE_EARTH_CHANCE).setBaseValue(1.0);
            digByHand(helper, player, OPPOSITE_SURVEY_CORNER);
            BlockPos looseBlock = surveys.looseEarthOf(player).orElseThrow();
            player.getAttribute(ReverieAttributes.GRIT_LOOSE_EARTH_CHANCE).setBaseValue(0.0);
            player.gameMode.destroyBlock(looseBlock);
            while (surveys.crumbleNextBlock(player)) {
                helper.assertTrue(surveys.looseEarthOf(player).isEmpty(), "crumbling earth loosened more");
            }
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 16 - 2 - 12, "a cave-in left "
                    + dirtLeftInTheSurvey(helper) + " blocks");
            helper.assertBlockPresent(Blocks.DIRT, outside);
            helper.assertBlockPresent(Blocks.DIRT, placed);
            helper.assertTrue(grit(player) == 0, "a cave-in paid Grit");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void looseEarthSettlesIfItIsNotDugInTime(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.GRIT_LOOSE_EARTH_CHANCE).setBaseValue(1.0);
            digByHand(helper, player, SURVEY_CORNER);
            ReverieAbilities.GRIT.get().updateSurvey(player);
            helper.assertTrue(surveys.looseEarthOf(player).isPresent(), "loose earth settled at once");
        }).thenIdle(ServerConfigs.GRIT_LOOSE_EARTH_SECONDS.get() * 20).thenExecute(() -> {
            ReverieAbilities.GRIT.get().updateSurvey(player);
            helper.assertTrue(surveys.looseEarthOf(player).isEmpty(), "loose earth never settled");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theLastBlocksCrumbleOnlyWithTheNodeAndAfterRealDigging(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, topCorner)) {
                helper.setBlock(pos, Blocks.DIRT);
            }
            tap(helper, player, SURVEY_CORNER);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, topCorner);
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER.above())) {
                if (pos.getY() > SURVEY_CORNER.getY()) {
                    digByHand(helper, player, pos);
                }
            }
            ReverieAbilities.GRIT.get().updateSurvey(player);
            helper.assertFalse(surveys.crumbleNextBlock(player), "blocks crumbled without the node");
            player.getAttribute(ReverieAttributes.GRIT_CRUMBLING_FINISH).setBaseValue(32);
            List<BlockPos> bottomLayer = BlockPos.betweenClosedStream(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)
                    .map(BlockPos::immutable).toList();
            bottomLayer.subList(0, 9).forEach(pos -> digByHand(helper, player, pos));
            ReverieAbilities.GRIT.get().updateSurvey(player);
            helper.assertFalse(surveys.crumbleNextBlock(player), "7 blocks crumbled after only 25 were dug");
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(bottomLayer.get(9)));
            digByHand(helper, player, bottomLayer.get(9));
            ReverieAbilities.GRIT.get().updateSurvey(player);
            while (surveys.crumbleNextBlock(player)) {
                helper.assertTrue(survey(player) != null, "the survey ended while it crumbled");
            }
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "the last blocks did not crumble");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the crumbled survey did not finish");
            helper.assertTrue(grit(player) == 14, "25 dug and 6 crumbled blocks paid " + grit(player) + " Grit, not 14");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aCaveInLeavesBlocksThatHoldBackWater(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            helper.setBlock(SURVEY_CORNER.west(), Blocks.OAK_SLAB.defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, true));
            player.getAttribute(ReverieAttributes.GRIT_LOOSE_EARTH_CHANCE).setBaseValue(1.0);
            digByHand(helper, player, OPPOSITE_SURVEY_CORNER);
            player.gameMode.destroyBlock(surveys.looseEarthOf(player).orElseThrow());
            while (surveys.crumbleNextBlock(player)) {
                helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER);
            }
            helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER);
            helper.setBlock(SURVEY_CORNER.west(), Blocks.AIR);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dyingEndsAClearedSurveyWithoutPaying(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            digWithACertainFind(helper, player, SURVEY_CORNER);
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)) {
                helper.setBlock(pos, Blocks.AIR);
            }
            player.setHealth(0);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey outlived its owner");
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "a dead player was given a find");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void undermineBringsDownTheColumnAboveWithoutPayingForIt(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = SURVEY_CORNER.offset(1, 2, 3);
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            helper.setBlock(SURVEY_CORNER.above(3), Blocks.DIRT);
            player.getAttribute(ReverieAttributes.GRIT_UNDERMINE).setBaseValue(3);
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, topCorner.below(2))) {
                digByHandAndUndermine(helper, player, pos.immutable());
            }
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, topCorner)) {
                helper.assertBlockNotPresent(Blocks.DIRT, pos);
            }
            helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER.above(3));
            helper.assertTrue(grit(player) == 2, "8 dug blocks earned " + grit(player) + " Grit, not 2");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the undermined survey did not finish");
            helper.assertTrue(grit(player) == 4, "8 dug and 16 undermined blocks paid up to " + grit(player)
                    + " Grit, not 4");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void undermineStopsAtItsLimitAndAtPlacedBlocks(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = SURVEY_CORNER.offset(1, 2, 3);
        BlockPos underAPlacedBlock = SURVEY_CORNER.east();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(underAPlacedBlock.above()));
            player.getAttribute(ReverieAttributes.GRIT_UNDERMINE).setBaseValue(1);
            digByHandAndUndermine(helper, player, SURVEY_CORNER);
            helper.assertBlockNotPresent(Blocks.DIRT, SURVEY_CORNER.above());
            helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER.above(2));
            player.getAttribute(ReverieAttributes.GRIT_UNDERMINE).setBaseValue(3);
            digByHandAndUndermine(helper, player, underAPlacedBlock);
            helper.assertBlockPresent(Blocks.DIRT, underAPlacedBlock.above());
            helper.assertBlockPresent(Blocks.DIRT, underAPlacedBlock.above(2));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void diggingAroundAFossilFreesIt(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            List<BlockPos> fossil = digTheTopLayerUntilAFossilShows(helper, player);
            helper.assertTrue(fossil.size() == 4, "the fossil has " + fossil.size() + " blocks, not 4");
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)) {
                if (!fossil.contains(helper.absolutePos(pos))) {
                    digByHand(helper, player, pos);
                }
            }
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish around its fossil");
            helper.assertTrue(player.getInventory().countItem(Items.BONE_BLOCK) > 0, "the freed fossil paid nothing");
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "the freed fossil left blocks behind");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFossilSurvivesHastyAndAbilityBreaksButNotADeliberateOne(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos fragile = digTheTopLayerUntilAFossilShows(helper, player).getFirst();
            helper.assertFalse(player.gameMode.destroyBlock(fragile), "a hasty hit broke the fossil");
        }).thenIdle(TICKS_A_FOSSIL_IS_SAFE - 5).thenExecute(() ->
                helper.assertFalse(player.gameMode.destroyBlock(surveys.fragileBlocksOf(player).getFirst()),
                        "holding the button broke the fossil")
        ).thenIdle(TICKS_A_FOSSIL_IS_SAFE - 5).thenExecute(() ->
                helper.assertFalse(player.gameMode.destroyBlock(surveys.fragileBlocksOf(player).getFirst()),
                        "holding the button for longer broke the fossil")
        ).thenIdle(TICKS_A_FOSSIL_IS_SAFE).thenExecute(() -> {
            BlockPos fragile = surveys.fragileBlocksOf(player).getFirst();
            helper.assertFalse(PlayerBlockBreaker.destroyAsPlayer(player, fragile, false),
                    "an ability broke the fossil");
            helper.assertTrue(player.gameMode.destroyBlock(fragile), "the fossil could not be broken");
            helper.assertTrue(surveys.fragileBlocksOf(player).isEmpty(), "a broken fossil is still there");
            helper.assertTrue(survey(player) != null, "breaking the fossil ended the survey");
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)) {
                player.gameMode.destroyBlock(helper.absolutePos(pos));
            }
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish without its fossil");
            helper.assertTrue(player.getInventory().countItem(Items.BONE_BLOCK) == 0, "a broken fossil paid out");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static List<BlockPos> digTheTopLayerUntilAFossilShows(GameTestHelper helper, ServerPlayer player) {
        player.getAttribute(ReverieAttributes.GRIT_FOSSIL_CHANCE).setBaseValue(1.0);
        for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER.above(), OPPOSITE_SURVEY_CORNER.above())) {
            helper.assertTrue(ReverieAbilities.GRIT.get().surveys().fragileBlocksOf(player).isEmpty(),
                    "a fossil showed before 16 blocks were dug");
            digByHand(helper, player, pos);
        }
        return ReverieAbilities.GRIT.get().surveys().fragileBlocksOf(player);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateDigsTheSurveyForGritAndPaysNoBonus(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos outside = SURVEY_CORNER.above();
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            helper.setBlock(outside, Blocks.DIRT);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "Excavate left " + dirtLeftInTheSurvey(helper));
            helper.assertBlockPresent(Blocks.DIRT, outside);
            helper.assertTrue(grit(player) == 2, "16 blocks left " + grit(player) + " of 10 Grit, not 2");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the excavated survey did not finish");
            helper.assertTrue(grit(player) == 2, "excavated blocks paid a bonus");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateStopsWhenGritRunsOutAndNeverChargesForSparedBlocks(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            digTheTopLayerUntilAFossilShows(helper, player);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 3);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 10, "3 Grit left " + dirtLeftInTheSurvey(helper)
                    + " of 16 blocks, not 10");
            helper.assertTrue(grit(player) == 0, "Excavate stopped with Grit left");
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 4, "Excavate broke the fossil");
            helper.assertTrue(grit(player) == 7, "6 blocks left " + grit(player) + " of 10 Grit, not 7");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void freeingAFossilLeavesBlocksThatHoldBackWater(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            BlockPos fragile = digTheTopLayerUntilAFossilShows(helper, player).getFirst();
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 64);
            excavate(player);
            helper.getLevel().setBlockAndUpdate(fragile.above(), Blocks.OAK_SLAB.defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, true));
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            helper.assertTrue(helper.getLevel().getBlockState(fragile).is(Blocks.DIRT), "freeing the fossil let water in");
            helper.assertTrue(player.getInventory().countItem(Items.BONE_BLOCK) > 0, "the freed fossil paid nothing");
            helper.getLevel().setBlockAndUpdate(fragile.above(), Blocks.AIR.defaultBlockState());
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateStopsWhenItsSurveyIsCleared(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 64);
        ExcavateJob[] job = new ExcavateJob[1];
        stakeAFilledSurvey(helper, player).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            job[0] = ReverieAbilities.EXCAVATE.get().prepareJob(player, 1);
            helper.assertTrue(job[0].processWave(), "Excavate finished in one wave");
            tap(helper, player, SURVEY_CORNER);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> {
            tap(helper, player, SURVEY_CORNER);
            helper.assertTrue(survey(player) == null, "the survey was not cleared");
            long dirtLeft = dirtLeftInTheSurvey(helper);
            helper.assertFalse(job[0].processWave(), "Excavate kept going after its survey was cleared");
            helper.assertTrue(dirtLeftInTheSurvey(helper) == dirtLeft, "Excavate dug a cleared survey");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateNeedsAShovelToStartAndToKeepDigging(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 64);
            helper.assertTrue(ReverieAbilities.EXCAVATE.get().canUse(player, 1), "a shovel was not enough to excavate");
            ExcavateJob job = ReverieAbilities.EXCAVATE.get().prepareJob(player, 1);
            helper.assertTrue(job.processWave(), "Excavate finished in one wave");
            long dirtLeft = dirtLeftInTheSurvey(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertFalse(ReverieAbilities.EXCAVATE.get().canUse(player, 1), "Excavate started without a shovel");
            helper.assertFalse(job.processWave(), "Excavate kept going without a shovel");
            helper.assertTrue(dirtLeftInTheSurvey(helper) == dirtLeft, "Excavate dug without a shovel");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateNeverChargesForBlocksItMayNotBreak(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            player.setGameMode(GameType.ADVENTURE);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 16, "Excavate dug blocks it may not break");
            helper.assertTrue(grit(player) == 10, "refused blocks cost " + (10 - grit(player)) + " Grit");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void sandUnderSandThatTouchesWaterHoldsItBack(GameTestHelper helper) {
        BlockPos lowerSand = new BlockPos(2, 2, 2);
        BlockPos besideUpperSand = lowerSand.above().east();
        helper.setBlock(lowerSand.below(), Blocks.STONE);
        helper.setBlock(lowerSand, Blocks.SAND);
        helper.setBlock(lowerSand.above(), Blocks.SAND);
        helper.assertFalse(PlayerBlockBreaker.holdsBackFluid(helper.getLevel(), helper.absolutePos(lowerSand)),
                "dry sand counted as holding back water");
        helper.setBlock(besideUpperSand, Blocks.OAK_SLAB.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, true));
        helper.assertTrue(PlayerBlockBreaker.holdsBackFluid(helper.getLevel(), helper.absolutePos(lowerSand)),
                "digging the lower sand would let water in");
        helper.setBlock(besideUpperSand, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillFillsAFinishedSurveyAndCanBeTakenBack(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 64);
            excavate(player);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIRT, 20));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            helper.setBlock(SURVEY_CORNER, Blocks.WATER);
            lookFrom(helper, player, SURVEY_CORNER.offset(1, 1, 1), 0, 90);
            backfill(helper, player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 16, "Backfill placed " + dirtLeftInTheSurvey(helper));
            helper.assertTrue(isPlaced(helper, SURVEY_CORNER), "backfilled earth counts as natural");
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 4, "Backfill did not use 16 dirt");
            helper.assertTrue(grit(player) == 6, "16 blocks left " + grit(player) + " of 10 Grit, not 6");
            player.setShiftKeyDown(true);
            backfill(helper, player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "the fill was not taken back");
            helper.assertBlockPresent(Blocks.WATER, SURVEY_CORNER);
            helper.setBlock(SURVEY_CORNER, Blocks.AIR);
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 20, "the dirt was not given back");
            helper.assertTrue(grit(player) == 10, "taking it back left " + grit(player) + " Grit, not 10");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillRaisesAPillarUnderThePlayer(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(3);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        helper.setBlock(DIG_POS, Blocks.STONE);
        lookFrom(helper, player, DIG_POS.above(), 0, -90);
        backfill(helper, player);
        helper.assertBlockPresent(Blocks.DIRT, DIG_POS.above(3));
        helper.assertBlockPresent(Blocks.AIR, DIG_POS.above(4));
        helper.assertTrue(player.blockPosition().equals(helper.absolutePos(DIG_POS.above(4))),
                "the player was not lifted onto the pillar");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillBridgesAheadWithEarthThatDoesNotFall(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(5);
        player.getInventory().add(new ItemStack(Items.SAND, 64));
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        helper.setBlock(DIG_POS, Blocks.STONE);
        for (BlockPos pos : List.of(DIG_POS.north(), DIG_POS.south(), DIG_POS.east(), DIG_POS.east().north(),
                DIG_POS.east().south())) {
            helper.setBlock(pos, Blocks.AIR);
        }
        lookFrom(helper, player, DIG_POS.above(), -90, 0);
        backfill(helper, player);
        helper.assertBlockPresent(Blocks.STONE, DIG_POS);
        helper.assertBlockPresent(Blocks.DIRT, DIG_POS.east());
        helper.assertBlockPresent(Blocks.DIRT, DIG_POS.east().south());
        helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 0, "Backfill did not use all the dirt");
        helper.assertTrue(player.getInventory().countItem(Items.SAND) == 64, "Backfill bridged with sand");
        logOut(helper, player);
        helper.succeed();
    }

    private static void backfill(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(ReverieAbilities.BACKFILL.get().canUse(player, 1), "Backfill could not be used");
        ReverieAbilities.BACKFILL.get().onUse(player, 1);
    }

    private static void lookFrom(GameTestHelper helper, ServerPlayer player, BlockPos feet, float yaw, float pitch) {
        Vec3 position = helper.absoluteVec(feet.getBottomCenter());
        player.moveTo(position.x, position.y, position.z, yaw, pitch);
        player.setOnGround(true);
    }

    private static void excavate(ServerPlayer player) {
        ExcavateJob job = ReverieAbilities.EXCAVATE.get().prepareJob(player, 1);
        boolean blocksRemain = true;
        while (blocksRemain) {
            blocksRemain = job.processWave();
        }
    }

    private static void digByHandAndUndermine(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        digByHand(helper, player, pos);
        ReverieAbilities.GRIT.get().surveys().undermine(player, helper.absolutePos(pos));
    }

    private static GameTestSequence stakeAFilledSurvey(GameTestHelper helper, ServerPlayer player) {
        return stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER);
    }

    private static GameTestSequence stakeASurveyFilledWithDirt(GameTestHelper helper, ServerPlayer player,
                                                               BlockPos oppositeCorner) {
        return helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, oppositeCorner)) {
                helper.setBlock(pos, Blocks.DIRT);
            }
            tap(helper, player, SURVEY_CORNER);
        }).thenIdle(TICKS_BETWEEN_SEPARATE_CLICKS).thenExecute(() -> tap(helper, player, oppositeCorner));
    }

    private static void digByHand(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), "block was not dug");
    }

    private static void digWithACertainFind(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.getAttribute(ReverieAttributes.GRIT_FIND_CHANCE).setBaseValue(1.0);
        digByHand(helper, player, pos);
        player.getAttribute(ReverieAttributes.GRIT_FIND_CHANCE).setBaseValue(0.0);
    }

    private static int itemsCarriedBesidesTheShovel(ServerPlayer player) {
        return player.getInventory().countItem(Items.IRON_SHOVEL) == 1
                ? player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() - 1 : -1;
    }

    private static long dirtLeftInTheSurvey(GameTestHelper helper) {
        return BlockPos.betweenClosedStream(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)
                .filter(pos -> helper.getBlockState(pos).is(Blocks.DIRT)).count();
    }

    private static ServerPlayer digger(GameTestHelper helper, int level, Item tool) {
        ServerPlayer player = connectedPlayer(helper, "grit-digger");
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(DIG_POS.getCenter()));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GRIT.get(), level);
        return player;
    }

    private static void dig(GameTestHelper helper, ServerPlayer player, BlockPos pos, Block block) {
        helper.setBlock(pos, block);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), "block was not dug");
    }

    private static void tap(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        ReverieAbilities.GRIT.get().surveys().tap(player, helper.absolutePos(pos));
    }

    private static void setDepth(GameTestHelper helper, ServerPlayer player, int blocksBelowTheCorners) {
        ReverieAbilities.GRIT.get().surveys().setDepth(player, helper.absolutePos(SURVEY_CORNER), blocksBelowTheCorners);
    }

    private static void checkSurveyTwice(ServerPlayer player) {
        ReverieAbilities.GRIT.get().updateSurvey(player);
        ReverieAbilities.GRIT.get().updateSurvey(player);
    }

    private static BoundingBox survey(ServerPlayer player) {
        return ReverieAbilities.GRIT.get().surveys().surveyOf(player).orElse(null);
    }

    private static int grit(ServerPlayer player) {
        return AbilityAPI.getResourceValue(player, ReverieAbilities.GRIT.get());
    }

    private static boolean isPlaced(GameTestHelper helper, BlockPos pos) {
        return PlacedBlocks.isPlaced(helper.getLevel(), helper.absolutePos(pos));
    }
}
