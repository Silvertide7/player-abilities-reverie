package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.BackfillAbility;
import net.silvertide.pa_reverie.ability.BurrowAbility;
import net.silvertide.pa_reverie.ability.ExcavateAbility;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.entity.BurrowEntity;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.BackfillJob;
import net.silvertide.pa_reverie.support.BackfillPlan;
import net.silvertide.pa_reverie.support.ProtectedStructures;
import net.silvertide.pa_reverie.support.BurrowMomentum;
import net.silvertide.pa_reverie.support.BurrowPath;
import net.silvertide.pa_reverie.support.BurrowPocket;
import net.silvertide.pa_reverie.support.BurrowScent;
import net.silvertide.pa_reverie.support.ExcavateJob;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.pa_reverie.support.GroundScan;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.pa_reverie.support.PlayerSurveys;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.structure_shield.api.IStructure;
import net.silvertide.structure_shield.util.ProtectedStructureIndex;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GritGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos DIG_POS = new BlockPos(2, 1, 2);
    private static final BlockPos BURROW_START = new BlockPos(0, 2, 2);
    private static final BlockPos ROOM_CENTER = new BlockPos(4, 2, 4);
    private static final int RANGE_AROUND_THE_ROOM = 3;
    private static final int TICKS_FOR_SKY_LIGHT_TO_LEAVE = 20;
    private static final BlockPos SURVEY_CORNER = new BlockPos(1, 2, 1);
    private static final BlockPos OPPOSITE_SURVEY_CORNER = new BlockPos(4, 2, 4);
    private static final int TICKS_BETWEEN_SEPARATE_CLICKS = 10;
    private static final int TICKS_FOR_SAND_TO_LAND = 30;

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
    public static void theEarnBonusAddsToGritFromDigging(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            assertAHundredBlocksEarn(helper, player, 25);
            player.getAttribute(ReverieAttributes.GRIT_EARN_BONUS).setBaseValue(0.2);
            assertAHundredBlocksEarn(helper, player, 30);
            logOut(helper, player);
        }).thenSucceed();
    }

    private static void assertAHundredBlocksEarn(GameTestHelper helper, ServerPlayer player, int gritExpected) {
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 0);
        for (int dug = 0; dug < 100; dug++) {
            dig(helper, player, DIG_POS, Blocks.DIRT);
        }
        helper.assertTrue(grit(player) == gritExpected, "100 blocks earned " + grit(player) + " Grit, not " + gritExpected);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void gritCapacityMakesTheBarHoldMore(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 3, Items.IRON_SHOVEL);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 1000);
            helper.assertTrue(grit(player) == 192, "the bar held " + grit(player) + " Grit, not 192");
            player.getAttribute(ReverieAttributes.GRIT_CAPACITY).setBaseValue(80);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 1000);
            helper.assertTrue(grit(player) == 272, "the bigger bar held " + grit(player) + " Grit, not 272");
            helper.assertTrue(AbilityAPI.getResourceMaxValue(player, ReverieAbilities.GRIT.get()) == 272,
                    "the bar's size did not include the extra capacity");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFullBarShrinksWhenGritCapacityIsRemoved(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 3, Items.IRON_SHOVEL);
        AttributeModifier capacityNodes = new AttributeModifier(PAReverie.id("test_capacity_nodes"), 80,
                AttributeModifier.Operation.ADD_VALUE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.GRIT_CAPACITY).addTransientModifier(capacityNodes);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 272);
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Pre(player));
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
            helper.assertTrue(grit(player) == 272, "a tick shrank the bigger bar to " + grit(player));
            player.getAttribute(ReverieAttributes.GRIT_CAPACITY).removeModifier(capacityNodes);
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Pre(player));
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
            helper.assertTrue(grit(player) == 192, "the bar kept " + grit(player) + " Grit, not 192");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theEarnBonusAddsToTheSurveyBonus(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.GRIT_EARN_BONUS).setBaseValue(0.2);
        BlockPos oppositeCorner = SURVEY_CORNER.offset(4, 3, 4);
        stakeASurveyFilledWithDirt(helper, player, oppositeCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, oppositeCorner).forEach(pos -> digByHand(helper, player, pos));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 0);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            helper.assertTrue(grit(player) == 30, "a 100-block survey paid " + grit(player) + " Grit, not 30");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theEarnBonusMultipliesWithReadTheSoil(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.GRIT_READ_THE_SOIL).setBaseValue(1);
        player.getAttribute(ReverieAttributes.GRIT_EARN_BONUS).setBaseValue(0.25);
        stakeASurveyFilledWith(helper, player, Blocks.CLAY, OPPOSITE_SURVEY_CORNER).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, SURVEY_CORNER.offset(3, 0, 1))
                    .forEach(pos -> digByHand(helper, player, pos));
            helper.assertTrue(grit(player) == 5, "eight clay blocks earned " + grit(player) + " Grit, not 5");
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
                PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(DIG_POS), null);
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
        ServerPlayer placer = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos placedLanding = new BlockPos(1, 2, 1);
        BlockPos naturalLanding = new BlockPos(4, 2, 4);
        helper.startSequence().thenExecute(() -> {
            helper.setBlock(placedLanding.below(), Blocks.STONE);
            helper.setBlock(naturalLanding.below(), Blocks.STONE);
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placedLanding.above(2)), placer.getUUID());
            helper.setBlock(placedLanding.above(2), Blocks.SAND);
            helper.setBlock(naturalLanding.above(2), Blocks.SAND);
        }).thenIdle(TICKS_FOR_SAND_TO_LAND).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.SAND, placedLanding);
            helper.assertBlockPresent(Blocks.SAND, naturalLanding);
            helper.assertTrue(isPlaced(helper, placedLanding), "placed sand was forgotten when it fell");
            helper.assertFalse(isPlaced(helper, placedLanding.above(2)), "the spot it fell from is still recorded");
            helper.assertFalse(isPlaced(helper, naturalLanding), "natural sand became placed by falling");
            helper.assertFalse(PlacedBlocks.isPlacedBySomeoneElse(placer, helper.absolutePos(placedLanding)),
                    "fallen sand lost its placer");
            logOut(helper, placer);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void findsAreHandedOverOnlyWhenTheSurveyIsFinished(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            digWithACertainFind(helper, player, SURVEY_CORNER);
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "a find was handed over early");
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER.above())) {
                helper.setBlock(pos, Blocks.AIR);
            }
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) > 0, "the find was not handed over");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theFirstFindNeverHitsAJackpot(GameTestHelper helper) {
        finishASurveyWithCertainJackpots(helper, 1, items ->
                helper.assertTrue(items > 0 && items <= 5, "one find gave " + items + " items"));
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aLaterFindCanHitAJackpotPaidOnFinishing(GameTestHelper helper) {
        finishASurveyWithCertainJackpots(helper, 2, items ->
                helper.assertTrue(items > 10, "two finds and a jackpot gave only " + items + " items"));
    }

    private static void finishASurveyWithCertainJackpots(GameTestHelper helper, int finds, IntConsumer checkItems) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            digCertainFindsWithCertainJackpots(helper, player, finds);
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "a jackpot was handed over early");
            BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER.above())
                    .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            checkItems.accept(itemsCarriedBesidesTheShovel(player));
            logOut(helper, player);
        }).thenSucceed();
    }

    private static void digCertainFindsWithCertainJackpots(GameTestHelper helper, ServerPlayer player, int finds) {
        withJackpotChance(1, () -> {
            for (int find = 0; find < finds; find++) {
                digWithACertainFind(helper, player, SURVEY_CORNER.above(1 - find));
            }
        });
    }

    private static void withJackpotChance(double jackpotChance, Runnable action) {
        double usualJackpotChance = ServerConfigs.GRIT_SURVEY_JACKPOT_CHANCE.get();
        ServerConfigs.GRIT_SURVEY_JACKPOT_CHANCE.set(jackpotChance);
        try {
            action.run();
        } finally {
            ServerConfigs.GRIT_SURVEY_JACKPOT_CHANCE.set(usualJackpotChance);
        }
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyUnderTwentyFourBlocksHoldsNoFinds(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            digWithACertainFind(helper, player, SURVEY_CORNER);
            BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)
                    .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "a 16-block survey held a find");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void clearingASurveyLosesItsFindsAndJackpots(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above())
                .thenExecute(() -> digCertainFindsWithCertainJackpots(helper, player, 2))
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
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placed), null);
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
            player.getAttribute(ReverieAttributes.GRIT_CRUMBLING_FINISH).setBaseValue(0.2);
            List<BlockPos> bottomLayer = BlockPos.betweenClosedStream(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)
                    .map(BlockPos::immutable).toList();
            bottomLayer.subList(0, 9).forEach(pos -> digByHand(helper, player, pos));
            ReverieAbilities.GRIT.get().updateSurvey(player);
            helper.assertFalse(surveys.crumbleNextBlock(player), "7 blocks crumbled after only 25 were dug");
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(bottomLayer.get(9)), null);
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
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            digWithACertainFind(helper, player, SURVEY_CORNER);
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER.above())) {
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
    public static void diggingBringsDownTheBlockAboveOnItsOwn(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        Map<UUID, ServerPlayer> playersWhoseJobsRun = ObfuscationReflectionHelper.getPrivateValue(
                PlayerList.class, helper.getLevel().getServer().getPlayerList(), "playersByUUID");
        playersWhoseJobsRun.put(player.getUUID(), player);
        player.getAttribute(ReverieAttributes.GRIT_UNDERMINE).setBaseValue(1);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above(2)).thenExecute(() -> {
            digByHand(helper, player, SURVEY_CORNER);
            helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER.above());
        }).thenIdle(3).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.AIR, SURVEY_CORNER.above());
            helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER.above(2));
            playersWhoseJobsRun.remove(player.getUUID());
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFractionOfUndermineIsAChance(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.GRIT_UNDERMINE).setBaseValue(1.35);
        int digs = 2000;
        int blocks = 0;
        for (int dig = 0; dig < digs; dig++) {
            int undermined = ReverieAbilities.GRIT.get().surveys()
                    .blocksUnderminedByDigging(player, helper.absolutePos(SURVEY_CORNER));
            helper.assertTrue(undermined == 1 || undermined == 2, "a dig undermined " + undermined + " blocks");
            blocks += undermined;
        }
        double average = (double) blocks / digs;
        helper.assertTrue(average > 1.25 && average < 1.45, "digs undermined " + average + " blocks on average");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void undermineStopsAtItsLimitAndAtPlacedBlocks(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = SURVEY_CORNER.offset(1, 2, 3);
        BlockPos underAPlacedBlock = SURVEY_CORNER.east();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(underAPlacedBlock.above()), null);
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
    public static void threeGritPlacesTwentyBlocksAtTheHighestBackfillLevel(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.BACKFILL.get(), 3);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 3);
        double gritPerBlock = BackfillAbility.gritPerBlock(player);
        helper.assertTrue(GritPayment.mostPaymentsAffordable(player, gritPerBlock) == 20, "the preview is wrong");
        GritPayment payment = new GritPayment();
        int blocksPaidFor = 0;
        while (payment.canPay(player, gritPerBlock)) {
            payment.pay(player, gritPerBlock);
            blocksPaidFor++;
        }
        helper.assertTrue(blocksPaidFor == 20, "3 Grit paid for " + blocksPaidFor + " blocks, not 20");
        logOut(helper, player);
        helper.succeed();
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
    public static void excavateStopsWhenGritRunsOut(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 3);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 10, "3 Grit left " + dirtLeftInTheSurvey(helper)
                    + " of 16 blocks, not 10");
            helper.assertTrue(grit(player) == 0, "Excavate stopped with Grit left");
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
            helper.setBlock(OPPOSITE_SURVEY_CORNER, Blocks.GRASS_BLOCK);
            player.setShiftKeyDown(true);
            backfill(helper, player);
            helper.assertBlockPresent(Blocks.AIR, OPPOSITE_SURVEY_CORNER);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "the fill was not taken back");
            helper.assertBlockPresent(Blocks.WATER, SURVEY_CORNER);
            helper.setBlock(SURVEY_CORNER, Blocks.AIR);
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 20, "the dirt was not given back");
            helper.assertTrue(grit(player) == 10, "taking it back left " + grit(player) + " Grit, not 10");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fillingWithGravelNeitherBuriesAMobNorPoursIntoAHole(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above(2);
        BlockPos mobPos = SURVEY_CORNER.offset(1, 0, 1);
        BlockPos hole = OPPOSITE_SURVEY_CORNER.below();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, topCorner).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            BlockPos.betweenClosed(SURVEY_CORNER.below(), hole).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            helper.setBlock(hole, Blocks.AIR);
            helper.spawnWithNoFreeWill(EntityType.VILLAGER, mobPos);
            player.getInventory().add(new ItemStack(Items.GRAVEL, 64));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 64);
            lookFrom(helper, player, topCorner.offset(-1, 1, -1), 0, 90);
            BackfillJob job = new BackfillJob(player, BackfillPlan.aimedBy(player, 1,
                    ReverieAbilities.GRIT.get().surveys().surveyToBackfill(player)));
            boolean blocksRemain = true;
            while (blocksRemain) {
                blocksRemain = job.placeNextBlocks(player);
            }
        }).thenIdle(20).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.GRAVEL, topCorner.offset(-3, 0, -3));
            for (int height = 0; height < 3; height++) {
                helper.assertBlockPresent(Blocks.AIR, mobPos.above(height));
                helper.assertBlockPresent(Blocks.AIR, OPPOSITE_SURVEY_CORNER.above(height));
            }
            helper.assertBlockPresent(Blocks.AIR, hole);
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
    public static void aPillarStopsWhenThePlayerStepsOffIt(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(64);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        helper.setBlock(DIG_POS, Blocks.STONE);
        lookFrom(helper, player, DIG_POS.above(), 0, -90);
        BackfillJob job = new BackfillJob(player, BackfillPlan.aimedBy(player, 1, Optional.empty()));
        helper.assertTrue(job.placeNextBlocks(player), "the whole pillar was placed at once");
        lookFrom(helper, player, DIG_POS.east().above(), 0, -90);
        helper.assertFalse(job.placeNextBlocks(player), "the pillar grew without the player on it");
        helper.assertBlockPresent(Blocks.DIRT, DIG_POS.above());
        helper.assertBlockPresent(Blocks.AIR, DIG_POS.above(2));
        helper.assertTrue(player.blockPosition().equals(helper.absolutePos(DIG_POS.east().above())),
                "the player was moved after stepping off");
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

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillLiftsAPlayerOffAPartialBlockAndStopsAtAMob(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(64);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        helper.setBlock(DIG_POS, Blocks.DIRT_PATH);
        Mob mob = helper.spawnWithNoFreeWill(EntityType.CHICKEN, DIG_POS.above(4));
        mob.setNoGravity(true);
        lookFrom(helper, player, DIG_POS, 0, 90);
        player.setPos(player.getX(), player.getY() + 15 / 16.0, player.getZ());
        backfill(helper, player);
        helper.assertBlockPresent(Blocks.DIRT, DIG_POS.above(3));
        helper.assertBlockPresent(Blocks.AIR, DIG_POS.above(4));
        helper.assertTrue(player.blockPosition().equals(helper.absolutePos(DIG_POS.above(4))),
                "the player was left inside the pillar");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillNeverBuildsStairsInsideThePlayer(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(2);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        helper.setBlock(DIG_POS, Blocks.STONE);
        lookFrom(helper, player, DIG_POS.above(), -90, -45);
        player.setPos(player.getX() + 0.4, player.getY(), player.getZ());
        helper.getLevel().addNewPlayer(player);
        Vec3 stoodAt = player.position();
        backfill(helper, player);
        helper.assertBlockPresent(Blocks.AIR, DIG_POS.above().east());
        helper.assertBlockPresent(Blocks.DIRT, DIG_POS.above().east().north());
        helper.assertTrue(player.position().equals(stoodAt), "building stairs moved the player");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillFinishesOrIsTakenBackBeforeItBuildsAgain(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, topCorner).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            BlockPos deepSnow = OPPOSITE_SURVEY_CORNER;
            helper.setBlock(deepSnow.below(), Blocks.STONE);
            helper.setBlock(deepSnow, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 8));
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIRT, 64));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            lookFrom(helper, player, SURVEY_CORNER.above(2), 0, 90);
            startToBackfill(helper, player);
            helper.assertBlockPresent(Blocks.SNOW, deepSnow);
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 63, "the first block was not placed alone");
            ReverieAbilities.BACKFILL.get().placeNextBlocks(player);
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 61, "two ticks did not place 3 blocks");
            helper.assertFalse(ReverieAbilities.BACKFILL.get().canUse(player, 1), "a second build started mid-build");
            player.setShiftKeyDown(true);
            startToBackfill(helper, player);
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 64, "the dirt was not given back");
            helper.assertTrue(grit(player) == 10, "taking it back left " + grit(player) + " Grit, not 10");
            player.setShiftKeyDown(false);
            player.setGameMode(GameType.ADVENTURE);
            helper.assertFalse(ReverieAbilities.BACKFILL.get().canUse(player, 1), "Backfill ignored adventure mode");
            helper.setBlock(deepSnow, Blocks.AIR);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowingLeavesTheGroundWholeAndSurfacesOnTheFarSide(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 20);
        List<BlockPos> earth = fillWithDirt(helper, 1, 3);
        BurrowEntity burrow = burrow(player);
        helper.assertTrue(player.getVehicle() == burrow, "the player did not start burrowing");
        burrow.tick();
        burrow.positionRider(player);
        helper.assertTrue(player.position().distanceTo(burrow.position()) < 1.0E-6,
                "the player's body is not where the burrow checks for room");
        for (int tick = 0; tick < 40 && !burrow.isRemoved(); tick++) {
            burrow.tick();
        }
        helper.assertTrue(burrow.isRemoved() && !player.isPassenger(), "the player never surfaced");
        helper.assertTrue((int) helper.relativeVec(player.position()).x == BURROW_START.getX() + 4,
                "the player surfaced in the wrong place");
        helper.assertTrue(player.getDeltaMovement().x > 0, "the player did not leap out");
        helper.assertTrue(grit(player) == 15, "crossing three blocks should cost 5 Grit, " + grit(player) + " left");
        earth.forEach(pos -> helper.assertBlockPresent(Blocks.DIRT, pos));
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void stoppingUndergroundLeavesThePlayerThereInAPocket(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 6);
        fillWithDirt(helper, 1, 3);
        BlockPos.betweenClosed(BURROW_START.offset(0, -1, -1), BURROW_START.offset(3, -1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
        BlockPos.betweenClosed(BURROW_START.offset(3, 0, -1), BURROW_START.offset(3, 1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
        BurrowEntity outOfGrit = burrow(player);
        tick(outOfGrit, 20);
        helper.assertTrue(!outOfGrit.isRemoved(), "burrowing ended before the paid second was over");
        assertStoppedInAPocket(helper, player, outOfGrit, "running out of Grit");

        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        fillWithDirt(helper, 1, 3);
        lookFrom(helper, player, BURROW_START, -90, 0);
        BurrowEntity sneaked = burrow(player);
        tick(sneaked, 8);
        player.setShiftKeyDown(true);
        assertStoppedInAPocket(helper, player, sneaked, "sneaking");
        player.setShiftKeyDown(false);

        fillWithDirt(helper, 1, 3);
        lookFrom(helper, player, BURROW_START, -90, 0);
        Vec3 entrance = player.position();
        BurrowEntity dismounted = burrow(player);
        tick(dismounted, 8);
        player.stopRiding();
        dismounted.tick();
        helper.assertTrue(dismounted.isRemoved() && player.position().equals(entrance),
                "leaving the burrow stranded the player in the earth");
        logOut(helper, player);
        helper.succeed();
    }

    private static void assertStoppedInAPocket(GameTestHelper helper, ServerPlayer player, BurrowEntity burrow,
            String cause) {
        BlockPos stoppedIn = burrow.blockPosition();
        assertStoppedSafely(helper, player, burrow, cause);
        helper.assertTrue(player.position().distanceTo(stoppedIn.getBottomCenter()) < 1.5,
                cause + " moved the player away from where they stopped");
        helper.assertTrue(helper.getLevel().getBlockState(player.blockPosition()).isAir()
                        && helper.getLevel().getBlockState(player.blockPosition().above()).isAir(),
                cause + " did not dig a pocket");
        long blocksDug = BlockPos.betweenClosedStream(BURROW_START.offset(1, 0, -1), BURROW_START.offset(2, 1, 1))
                .filter(pos -> helper.getBlockState(pos).isAir()).count();
        helper.assertTrue(blocksDug == 2, cause + " dug " + blocksDug + " blocks");
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void stoppingUnderLooseSandRisesUntilAPocketHolds(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BlockPos top = BURROW_START.above(6);
        List<BlockPos> sand = BlockPos.betweenClosedStream(BURROW_START.offset(0, -1, -2), top.offset(4, -1, 2))
                .map(BlockPos::immutable).toList();
        for (Block roof : List.of(Blocks.AIR, Blocks.STONE_BRICKS)) {
            BlockPos.betweenClosed(BURROW_START.offset(0, -2, -2), BURROW_START.offset(4, -2, 2))
                    .forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
            sand.forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
            BlockPos.betweenClosed(BURROW_START.offset(1, -1, -1), top.offset(3, -1, 1))
                    .forEach(pos -> helper.setBlock(pos, Blocks.SAND));
            lookFrom(helper, player, top.offset(2, 0, 0), -90, 90);
            BurrowEntity burrow = burrow(player);
            tick(burrow, 14);
            BlockPos.betweenClosed(top.offset(0, 0, -2), top.offset(4, 0, 2))
                    .forEach(pos -> helper.setBlock(pos, roof));
            burrow.stop();
            assertStoppedSafely(helper, player, burrow, "stopping in sand under " + roof);
            double height = helper.relativeVec(player.position()).y;
            helper.assertTrue(height == top.getY() - 2,
                    "stopping in sand under " + roof + " left the player at height " + height);
        }
        BlockPos.betweenClosed(BURROW_START.offset(0, -2, -2), top.offset(4, 0, 2))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void stoppingNeverOpensAPocketBesideLava(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        fillWithDirt(helper, 1, 3);
        BlockPos.betweenClosed(BURROW_START.offset(3, 0, -1), BURROW_START.offset(3, 1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
        BurrowEntity burrow = burrow(player);
        tick(burrow, 8);
        Vec3 entrance = helper.absoluteVec(BURROW_START.getBottomCenter());
        BlockPos.betweenClosed(BURROW_START.offset(1, 2, -1), BURROW_START.offset(3, 2, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.LAVA));
        burrow.stop();
        assertStoppedSafely(helper, player, burrow, "stopping under lava");
        helper.assertTrue(player.position().equals(entrance), "stopping under lava did not return the player");
        BlockPos.betweenClosed(BURROW_START.offset(1, 2, -1), BURROW_START.offset(3, 2, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aPocketNeverReplacesPlacedBlocksOrContainers(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BlockPos head = BURROW_START.above();
        helper.setBlock(BURROW_START.below(), Blocks.STONE_BRICKS);
        for (Block block : List.of(Blocks.DIRT, Blocks.CHEST, Blocks.SUSPICIOUS_SAND, Blocks.DIAMOND_ORE, Blocks.FARMLAND,
                Blocks.RAW_IRON_BLOCK, Blocks.INFESTED_STONE)) {
            helper.setBlock(BURROW_START, Blocks.DIRT);
            helper.setBlock(head, block);
            if (block == Blocks.DIRT) {
                PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(head), null);
            }
            helper.assertTrue(BurrowPocket.digDryPocket(player, helper.absoluteVec(BURROW_START.getBottomCenter())).isEmpty(),
                    "a pocket was dug through " + block);
            helper.assertBlockPresent(block, head);
            helper.assertBlockPresent(Blocks.DIRT, BURROW_START);
            PlacedBlocks.forget(helper.getLevel(), helper.absolutePos(head));
        }
        Vec3 feet = helper.absoluteVec(BURROW_START.getBottomCenter());
        helper.setBlock(head, Blocks.DIRT);
        helper.setBlock(head.above(), Blocks.TORCH);
        helper.assertTrue(BurrowPocket.digDryPocket(player, feet).isEmpty(), "a pocket was dug from under a torch");
        helper.assertBlockPresent(Blocks.TORCH, head.above());
        helper.setBlock(head.above(), Blocks.WATER);
        helper.assertTrue(BurrowPocket.digDryPocket(player, feet).isEmpty(), "a dry pocket was dug under water");
        helper.setBlock(head.above(), Blocks.AIR);
        helper.setBlock(BURROW_START.below(), Blocks.AIR);
        helper.assertTrue(BurrowPocket.digDryPocket(player, feet).isEmpty(), "a pocket was dug without a floor");
        helper.setBlock(BURROW_START.below(), Blocks.STONE_BRICKS);
        helper.assertTrue(BurrowPocket.digDryPocket(player, feet).isPresent(), "no pocket was dug in plain dirt");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowTurnsGraduallyTowardsTheLook(GameTestHelper helper) {
        Vec3 heading = new Vec3(0, -1, 0);
        for (Vec3 wanted : List.of(new Vec3(1, 0, 0), new Vec3(0, 1, 0))) {
            double angleBefore = Math.acos(heading.dot(wanted));
            Vec3 turned = BurrowPath.turnTowards(heading, wanted, 0.15);
            helper.assertTrue(Math.abs(turned.length() - 1) < 1.0E-6, "turning changed the speed");
            helper.assertTrue(Math.abs(angleBefore - Math.acos(turned.dot(wanted)) - 0.15) < 1.0E-3,
                    "one turn was not the size of the turn limit");
            for (int turn = 0; turn < 21; turn++) {
                turned = BurrowPath.turnTowards(turned, wanted, 0.15);
            }
            helper.assertTrue(turned.distanceTo(wanted) < 1.0E-6, "the heading never reached the look");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void oneUseDivesASecondStopsAndPorpoiseDivesAgain(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ability, 1);
        layFlatGround(helper, Blocks.DIRT);
        helper.assertTrue(AbilityAPI.use(player, ability), "Burrow did not start");
        helper.assertTrue(player.getDeltaMovement().y > 0.5, "the player did not hop");
        AbilityAPI.setCooldown(player, ability, 0);
        BurrowEntity first = diveUnderground(helper, player);
        tick(first, 8);
        helper.assertTrue(AbilityAPI.use(player, ability), "a second press was refused");
        assertStoppedSafely(helper, player, first, "a second press");
        layFlatGround(helper, Blocks.DIRT);
        helper.assertTrue(!ability.tickDive(player, 1) && !ability.isDiving(player), "Burrow kept going after a stop");
        helper.assertTrue(AbilityAPI.getCooldown(player, ability).isPresent(), "stopping did not start the cooldown");
        helper.assertTrue(player.getAttribute(Attributes.GRAVITY).getModifiers().isEmpty(), "the heavy fall stayed");

        player.getAttribute(ReverieAttributes.BURROW_PORPOISE).setBaseValue(1);
        AbilityAPI.setCooldown(player, ability, 0);
        lookFrom(helper, player, BURROW_START, -90, 0);
        helper.assertTrue(AbilityAPI.use(player, ability), "Burrow did not start again");
        for (int dive = 0; dive < 4; dive++) {
            BurrowEntity burrow = diveUnderground(helper, player);
            player.setXRot(-90);
            tick(burrow, 60);
            helper.assertTrue(burrow.hasLeaptOut(), "looking up did not burst out");
            lookFrom(helper, player, BURROW_START, -90, 0);
        }
        ability.tickDive(player, 1);
        helper.assertTrue(ability.isDiving(player), "Porpoise did not last");
        ability.onUse(player, 1);
        helper.assertTrue(!ability.tickDive(player, 1), "a press in the air did not stop Porpoise");

        AbilityAPI.setCooldown(player, ability, 0);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 60);
        lookFrom(helper, player, BURROW_START, -90, 0);
        helper.assertTrue(AbilityAPI.use(player, ability), "Burrow did not start a third time");
        BurrowEntity last = diveUnderground(helper, player);
        player.setXRot(-90);
        tick(last, 60);
        helper.assertTrue(last.hasLeaptOut(), "the last dive did not burst out");
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 5);
        helper.assertTrue(!ability.tickDive(player, 1), "Porpoise went on without the Grit for a second underground");
        helper.assertTrue(player.getAttribute(Attributes.GRAVITY).getModifiers().isEmpty(), "the heavy fall stayed");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void stoppingASteepDiveLeavesThePlayerUnderground(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BlockPos top = BURROW_START.above(8);
        List<BlockPos> deepEarth = BlockPos.betweenClosedStream(BURROW_START.offset(0, -2, -2), top.offset(4, -1, 2))
                .map(BlockPos::immutable).toList();
        for (int ticksBeforeStopping : new int[] {1, 20}) {
            deepEarth.forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
            lookFrom(helper, player, top.offset(2, 0, 0), -90, 90);
            BurrowEntity burrow = burrow(player);
            tick(burrow, ticksBeforeStopping);
            burrow.stop();
            assertStoppedSafely(helper, player, burrow, "stopping a steep dive");
            helper.assertTrue(helper.relativeVec(player.position()).y < top.getY(),
                    "stopping after " + ticksBeforeStopping + " ticks of diving sent the player back");
        }
        deepEarth.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFastFallDivesBeforeItHitsTheGround(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        layFlatGround(helper, Blocks.DIRT);
        lookFrom(helper, player, BURROW_START.above(6), -90, 0);
        player.setOnGround(false);
        ability.onUse(player, 1);
        for (double blocksAboveGround : new double[] {4.8, 3.6, 2.4, 1.2}) {
            player.setPos(helper.absoluteVec(BURROW_START.getBottomCenter()).add(0, blocksAboveGround, 0));
            ability.tickDive(player, 1);
        }
        helper.assertTrue(player.getVehicle() instanceof BurrowEntity, "a fast fall would hit the ground before diving");
        ability.forgetDive(player);
        player.stopRiding();

        layFlatGround(helper, Blocks.DIRT);
        lookFrom(helper, player, BURROW_START.above(3), -90, 90);
        BurrowEntity burrow = BurrowEntity.start(player, new Vec3(0, -1, 0), 5.0, new BurrowMomentum(), 2.5);
        tick(burrow, 4);
        helper.assertTrue(!burrow.isRemoved() && helper.relativeVec(burrow.position()).y < BURROW_START.getY(),
                "a fast fall never got underground");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void callingOffAHopCostsAShortCooldownAndFlyersCannotDive(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ability, 1);
        layFlatGround(helper, Blocks.DIRT);
        ability.onUse(player, 1);
        ability.onUse(player, 1);
        helper.assertTrue(!ability.tickDive(player, 1), "a second press did not call off the hop");
        helper.assertTrue(AbilityAPI.getCooldown(player, ability).isPresent(), "hopping without diving was free");
        player.getAbilities().flying = true;
        player.setOnGround(false);
        helper.assertTrue(!ability.canUse(player, 1), "Burrow started while flying");
        player.getAbilities().flying = false;
        ability.onUse(player, 1);
        player.getAbilities().flying = true;
        helper.assertTrue(!ability.tickDive(player, 1) && !ability.isDiving(player), "a dive stayed ready while flying");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void momentumBuildsOnAStraightLineAndIsLostByTurningOrHittingAWall(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowMomentum momentum = new BurrowMomentum();
        Vec3 east = new Vec3(1, 0, 0);
        for (int tick = 0; tick < 60; tick++) {
            momentum.update(east, east, 1);
        }
        helper.assertTrue(momentum.speedMultiplier(player) == 1, "speed grew without the node");
        player.getAttribute(ReverieAttributes.BURROW_MOMENTUM).setBaseValue(0.5);
        helper.assertTrue(Math.abs(momentum.speedMultiplier(player) - 1.5) < 1.0E-6, "a straight line did not build");
        player.setYRot(37);
        player.setXRot(20);
        Vec3 look = player.getLookAngle();
        BurrowMomentum alongALook = new BurrowMomentum();
        for (int tick = 0; tick < 60; tick++) {
            alongALook.update(look, BurrowPath.turnTowards(look, look, 0.15), 1);
        }
        helper.assertTrue(Math.abs(alongALook.speedMultiplier(player) - 1.5) < 1.0E-6,
                "a straight line along a real look built only " + alongALook.speedMultiplier(player));
        momentum.update(east, new Vec3(0, 0, 1), 1);
        double afterATurn = momentum.speedMultiplier(player);
        helper.assertTrue(afterATurn > 1.2 && afterATurn < 1.3, "a right-angle turn left " + afterATurn);
        momentum.update(east, east, 0.1);
        helper.assertTrue(momentum.speedMultiplier(player) == 1, "hitting a wall kept momentum");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void onlyASteepReentryIsCleanAndItNeverPaysMoreThanItCosts(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        layFlatGround(helper, Blocks.DIRT);
        player.getAttribute(ReverieAttributes.BURROW_PORPOISE).setBaseValue(1);
        ability.onUse(player, 1);
        int[] gritSpentByDive = new int[5];
        float[] pitchByDive = {80, 80, 10, 10, 80};
        double[] refundByDive = {1, 1, 1, 0, 64};
        for (int dive = 0; dive < gritSpentByDive.length; dive++) {
            player.getAttribute(ReverieAttributes.BURROW_CLEAN_ENTRY).setBaseValue(refundByDive[dive]);
            int gritBefore = grit(player);
            lookFrom(helper, player, BURROW_START, -90, pitchByDive[dive]);
            BurrowEntity burrow = diveUnderground(helper, player);
            player.setXRot(-90);
            tick(burrow, 60);
            gritSpentByDive[dive] = gritBefore - grit(player);
        }
        boolean steepIsRefunded = gritSpentByDive[1] == gritSpentByDive[0] - 1;
        boolean shallowIsNot = gritSpentByDive[2] == gritSpentByDive[3];
        boolean refundIsAtMostHalfTheLastDive = gritSpentByDive[4] == gritSpentByDive[0] - gritSpentByDive[3] / 2;
        helper.assertTrue(steepIsRefunded && shallowIsNot && refundIsAtMostHalfTheLastDive,
                "Grit spent by each dive: " + Arrays.toString(gritSpentByDive));
        ability.forgetDive(player);
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theNoseFindsTheNearestSuspiciousBlockInRange(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BlockPos near = BURROW_START.offset(3, 0, 0);
        helper.setBlock(near, Blocks.SUSPICIOUS_SAND);
        helper.setBlock(BURROW_START.offset(4, 0, 2), Blocks.SUSPICIOUS_GRAVEL);
        helper.assertTrue(BurrowScent.findNearest(player, 4).equals(Optional.of(helper.absolutePos(near))),
                "the nearest find was not picked");
        helper.assertTrue(BurrowScent.findNearest(player, 2).isEmpty(), "a find out of range was smelled");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowingUnderASurveyLoosensItOncePerColumn(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        layFlatGround(helper, Blocks.DIRT);
        BlockPos corner = BURROW_START.offset(1, -1, -1);
        BlockPos otherCorner = BURROW_START.offset(3, -1, 1);
        tap(helper, player, corner);
        helper.runAfterDelay(8, () -> {
            tap(helper, player, otherCorner);
            helper.assertTrue(surveys.surveyOf(player).isPresent(), "the survey was not staked");
            BlockPos under = helper.absolutePos(corner.below());
            surveys.loosenColumnFromBelow(player, under);
            surveys.startLooseTimeEarnedFromBelow(player);
            helper.assertTrue(surveys.gameTimeSurveySettles(player) == 0, "the survey loosened without the node");

            player.getAttribute(ReverieAttributes.BURROW_MOLE_RUN).setBaseValue(2);
            for (BlockPos pos : List.of(under, under, under.south(), under.offset(-5, 0, 0), under.above(9))) {
                surveys.loosenColumnFromBelow(player, pos);
            }
            surveys.startLooseTimeEarnedFromBelow(player);
            long ticksLoose = surveys.gameTimeSurveySettles(player) - helper.getLevel().getGameTime();
            helper.assertTrue(ticksLoose == 80, "two columns at 2 seconds each gave " + ticksLoose + " ticks");
            helper.assertTrue(surveys.blocksUnderminedByDigging(player, helper.absolutePos(corner)) == 1,
                    "a loose survey does not bring down the block above");
            player.getAttribute(ReverieAttributes.GRIT_UNDERMINE).setBaseValue(1);
            helper.assertTrue(surveys.blocksUnderminedByDigging(player, helper.absolutePos(corner)) == 2,
                    "a loose survey does not add to Undermine");
            logOut(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void enteringAdventureModeEndsADiveSafely(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ability, 1);
        layFlatGround(helper, Blocks.DIRT);
        ability.onUse(player, 1);
        BurrowEntity burrow = diveUnderground(helper, player);
        tick(burrow, 8);
        player.setGameMode(GameType.ADVENTURE);
        AbilityAPI.serverTick(player);
        helper.assertTrue(ability.tickDive(player, 1) && !burrow.isRemoved(), "the dive was cut off underground");
        assertStoppedSafely(helper, player, burrow, "entering adventure mode");
        helper.assertTrue(!AbilityAPI.use(player, ability), "Burrow could be started in adventure mode");
        logOut(helper, player);
        helper.succeed();
    }

    private static BurrowEntity diveUnderground(GameTestHelper helper, ServerPlayer player) {
        ReverieAbilities.BURROW.get().tickDive(player, 1);
        player.setPos(player.position().add(0, 0.1, 0));
        for (int tick = 0; tick < 10 && !player.isPassenger(); tick++) {
            ReverieAbilities.BURROW.get().tickDive(player, 1);
        }
        helper.assertTrue(player.getVehicle() instanceof BurrowEntity, "the player never went underground");
        return (BurrowEntity) player.getVehicle();
    }

    private static void layFlatGround(GameTestHelper helper, Block ground) {
        BlockPos.betweenClosed(BURROW_START.offset(0, -2, -2), BURROW_START.offset(4, -1, 2))
                .forEach(pos -> helper.setBlock(pos, ground));
    }

    private static void tick(BurrowEntity burrow, int ticks) {
        for (int tick = 0; tick < ticks && !burrow.isRemoved(); tick++) {
            burrow.tick();
            if (burrow.getFirstPassenger() instanceof ServerPlayer rider) {
                rider.rideTick();
            }
        }
    }

    private static void assertStoppedSafely(GameTestHelper helper, ServerPlayer player, BurrowEntity burrow, String cause) {
        tick(burrow, 60);
        helper.assertTrue(burrow.isRemoved() && !player.isPassenger(), cause + " did not end the burrow");
        helper.assertTrue(helper.getLevel().noCollision(player), cause + " left the player inside a block");
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowRefusesPlacedEarthStoneAndOpenAir(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 10);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        helper.assertTrue(!ability.canUse(player, 1), "Burrow started in open air");
        List<BlockPos> earth = fillWithDirt(helper, 1, 1);
        helper.assertTrue(ability.canUse(player, 1), "Burrow refused natural earth");
        lookFrom(helper, player, BURROW_START, -90, 10);
        helper.assertTrue(ability.canUse(player, 1), "Burrow refused earth ahead when looking slightly down");
        lookFrom(helper, player, BURROW_START, -90, 0);
        PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(BURROW_START.east()), null);
        helper.assertTrue(!ability.canUse(player, 1), "Burrow went through placed earth");
        earth.forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
        helper.assertTrue(!ability.canUse(player, 1), "Burrow went through a built wall");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowGoesThroughEarthThePlayerPlacedButNeverDigsItOut(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 10);
        BlockPos earth = BURROW_START.east();
        fillWithDirt(helper, 1, 3);
        for (BlockPos pos : BlockPos.betweenClosed(earth.north(), earth.east(2).south().above())) {
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(pos), player.getUUID());
        }
        helper.assertTrue(ReverieAbilities.BURROW.get().canUse(player, 1), "Burrow refused earth its user placed");
        helper.assertTrue(BurrowPocket.digPocketThatMayFlood(player, helper.absoluteVec(earth.getBottomCenter())).isEmpty(),
                "a pocket was dug out of placed earth");
        helper.assertBlockPresent(Blocks.DIRT, earth);
        PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(earth), UUID.randomUUID());
        helper.assertTrue(!ReverieAbilities.BURROW.get().canUse(player, 1), "Burrow went through someone else's earth");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowTreatsAProtectedStructureAsSolid(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 10);
        fillWithDirt(helper, 1, 1);
        BlockPos earth = helper.absolutePos(BURROW_START.east());
        LevelChunk chunk = protectOneBlock(helper, earth);
        helper.assertFalse(BurrowPath.canBurrowThrough(player, earth), "Burrow entered a protected structure");
        helper.assertTrue(BurrowPath.canBurrowThrough(player, earth.above()), "Burrow was stopped outside the structure");
        helper.setBlock(BURROW_START.east(), Blocks.CAVE_AIR);
        helper.assertFalse(BurrowPath.canFitAt(player, earth.getBottomCenter()), "Burrow entered through open air");
        helper.setBlock(BURROW_START.east(), Blocks.DIRT);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(BurrowPath.canBurrowThrough(player, earth), "a creative player was kept out");
        endProtection(chunk);
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowOpensStoneThenDeepslateByLevelUnlessPlaced(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        List<BlockPos> ground = fillWithDirt(helper, 1, 1);
        for (int level = 1; level <= 3; level++) {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ability, level);
            ground.forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            helper.assertTrue(ability.canUse(player, level) == level >= 2, "wrong answer for stone at level " + level);
            ground.forEach(pos -> helper.setBlock(pos, Blocks.DEEPSLATE_IRON_ORE));
            helper.assertTrue(ability.canUse(player, level) == level >= 3,
                    "wrong answer for deepslate at level " + level);
        }
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ability, 2);
        player.getAttribute(ReverieAttributes.BURROW_DEEPSLATE).setBaseValue(1);
        helper.assertTrue(ability.canUse(player, 2), "the deepslate node did not open deepslate");
        PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(BURROW_START.east()), null);
        helper.assertTrue(!ability.canUse(player, 2), "Burrow went through a placed block");
        PlacedBlocks.forget(helper.getLevel(), helper.absolutePos(BURROW_START.east()));
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowCostsMoreInHardGroundAndLessWithLevelsAndNodes(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        BurrowAbility ability = ReverieAbilities.BURROW.get();
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ability, 3);
        int inEarth = gritSpentDivingForThirtyTicks(helper, player, Blocks.DIRT);
        int inStone = gritSpentDivingForThirtyTicks(helper, player, Blocks.STONE);
        player.getAttribute(ReverieAttributes.BURROW_STONE_EFFICIENCY).setBaseValue(0.5);
        int inStoneWithTheNode = gritSpentDivingForThirtyTicks(helper, player, Blocks.STONE);
        int inEarthWithTheNode = gritSpentDivingForThirtyTicks(helper, player, Blocks.DIRT);
        helper.assertTrue(inEarth == 7 && inStone == 10 && inStoneWithTheNode == 6 && inEarthWithTheNode == 7,
                "Grit spent in earth " + inEarth + ", stone " + inStone + ", stone with the node " + inStoneWithTheNode
                        + ", earth with the stone node " + inEarthWithTheNode);
        logOut(helper, player);
        helper.succeed();
    }

    private static int gritSpentDivingForThirtyTicks(GameTestHelper helper, ServerPlayer player, Block ground) {
        BlockPos top = BURROW_START.above(8);
        List<BlockPos> deepGround = BlockPos.betweenClosedStream(BURROW_START.offset(0, -2, -2), top.offset(4, -1, 2))
                .map(BlockPos::immutable).toList();
        deepGround.forEach(pos -> helper.setBlock(pos, ground));
        lookFrom(helper, player, top.offset(2, 0, 0), -90, 90);
        int gritBefore = grit(player);
        BurrowEntity burrow = burrow(player);
        tick(burrow, 30);
        helper.assertTrue(!burrow.isRemoved(), "the burrow through " + ground + " ended early");
        int gritSpent = gritBefore - grit(player);
        burrow.stop();
        assertStoppedSafely(helper, player, burrow, "stopping in " + ground);
        deepGround.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        return gritSpent;
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowGoesFullyUnderInsteadOfGlidingAlongTheSurface(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        for (Block ground : List.of(Blocks.GRASS_BLOCK, Blocks.MUD, Blocks.SOUL_SAND)) {
            layFlatGround(helper, ground);
            lookFrom(helper, player, BURROW_START, -90, 2);
            BurrowEntity burrow = burrow(player);
            tick(burrow, 9);
            helper.assertTrue(!burrow.isRemoved() && helper.relativeVec(burrow.position()).y < BURROW_START.getY() - 1.5,
                    "Burrow stayed near the surface of " + ground);
            burrow.stop();
            assertStoppedSafely(helper, player, burrow, "stopping in " + ground);
        }
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void burrowReturnsBesideABlockedEntranceAndAfterACrash(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 10);
        fillWithDirt(helper, 1, 3);
        BurrowEntity burrow = burrow(player);
        burrow.tick();
        tick(burrow, 8);
        helper.setBlock(BURROW_START, Blocks.STONE_BRICKS);
        helper.getLevel().setBlockAndUpdate(burrow.blockPosition(), Blocks.STONE_BRICKS.defaultBlockState());
        burrow.tick();
        helper.assertTrue(burrow.isRemoved() && helper.getLevel().noCollision(player),
                "the player was returned into a solid block");

        fillWithDirt(helper, 1, 3);
        helper.setBlock(BURROW_START, Blocks.AIR);
        lookFrom(helper, player, BURROW_START, -90, 0);
        Vec3 entrance = player.position();
        burrow(player).tick();
        BurrowEntity.returnToEntranceAfterACrash(player);
        helper.assertTrue(player.position().distanceTo(entrance) < 1.0E-6, "a crash left the player underground");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void teleportingOutOfABurrowOntoSoftGroundIsNotUndone(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 10);
        fillWithDirt(helper, 1, 3);
        BurrowEntity burrow = burrow(player);
        burrow.tick();
        BlockPos mud = BURROW_START.south(2);
        helper.setBlock(mud, Blocks.MUD);
        Vec3 onTheMud = helper.absoluteVec(mud.getBottomCenter().add(0, 0.875, 0));
        player.stopRiding();
        player.teleportTo(onTheMud.x, onTheMud.y, onTheMud.z);
        burrow.tick();
        helper.assertTrue(burrow.isRemoved() && player.position().equals(onTheMud), "the teleport was undone");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aLongerBurrowLeapsHarderAndItsBurstLeavesNothingBehind(GameTestHelper helper) {
        ServerPlayer player = burrower(helper, 60);
        List<BlockPos> earth = fillWithDirt(helper, 1, 2);
        double shortLeap = leapSpeedAfterWaiting(helper, player, 0);
        double longLeap = leapSpeedAfterWaiting(helper, player, 60);
        helper.assertTrue(longLeap > shortLeap + 0.1 && longLeap <= 1.0 + 1.0E-6,
                "leaps of " + shortLeap + " and " + longLeap + " after a short and a long burrow");
        helper.assertTrue(player.isIgnoringFallDamageFromCurrentImpulse(), "the leap can hurt the player");
        List<FallingBlockEntity> clods = helper.getLevel().getEntitiesOfClass(FallingBlockEntity.class,
                player.getBoundingBox().inflate(8));
        helper.assertTrue(clods.size() == 12, clods.size() + " clods were thrown by two leaps");
        logOut(helper, player);
        helper.succeedWhen(() -> {
            helper.assertTrue(clods.stream().allMatch(FallingBlockEntity::isRemoved), "clods are still flying");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    AABB.ofSize(helper.absoluteVec(BURROW_START.getCenter()), 24, 24, 24)).isEmpty(),
                    "a clod dropped an item");
            BlockPos.betweenClosedStream(BURROW_START.offset(0, 0, -2), BURROW_START.offset(4, 3, 2))
                    .filter(pos -> !earth.contains(pos))
                    .forEach(pos -> helper.assertBlockNotPresent(Blocks.DIRT, pos));
        });
    }

    private static double leapSpeedAfterWaiting(GameTestHelper helper, ServerPlayer player, int ticksHeldByStone) {
        BlockPos.betweenClosed(BURROW_START.offset(3, 0, -1), BURROW_START.offset(3, 1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
        lookFrom(helper, player, BURROW_START, -90, 0);
        BurrowEntity burrow = burrow(player);
        for (int tick = 0; tick < ticksHeldByStone; tick++) {
            burrow.tick();
        }
        BlockPos.betweenClosed(BURROW_START.offset(3, 0, -1), BURROW_START.offset(3, 1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        for (int tick = 0; tick < 40 && !burrow.isRemoved(); tick++) {
            burrow.tick();
        }
        helper.assertTrue(burrow.isRemoved(), "the player never surfaced");
        return player.getDeltaMovement().length();
    }

    private static ServerPlayer burrower(GameTestHelper helper, int grit) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), grit);
        helper.setBlock(BURROW_START.below(), Blocks.STONE_BRICKS);
        lookFrom(helper, player, BURROW_START, -90, 0);
        return player;
    }

    private static List<BlockPos> fillWithDirt(GameTestHelper helper, int nearest, int farthest) {
        List<BlockPos> earth = BlockPos.betweenClosedStream(BURROW_START.east(nearest).north(),
                BURROW_START.east(farthest).south().above()).map(BlockPos::immutable).toList();
        earth.forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
        return earth;
    }

    private static BurrowEntity burrow(ServerPlayer player) {
        return BurrowEntity.start(player, BurrowPath.findDiveDirection(player, BurrowPath.DIVE_REACH_BLOCKS).orElseThrow(), 5.0, new BurrowMomentum(), 0);
    }

    private static void backfill(GameTestHelper helper, ServerPlayer player) {
        startToBackfill(helper, player);
        finishBackfilling(player);
    }

    private static void finishBackfilling(ServerPlayer player) {
        boolean blocksRemain = true;
        while (blocksRemain) {
            blocksRemain = ReverieAbilities.BACKFILL.get().placeNextBlocks(player);
        }
    }

    private static void startToBackfill(GameTestHelper helper, ServerPlayer player) {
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
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        int blocksToUndermine = surveys.blocksUnderminedByDigging(player, helper.absolutePos(pos));
        digByHand(helper, player, pos);
        surveys.undermine(player, helper.absolutePos(pos), blocksToUndermine);
    }

    private static GameTestSequence stakeAFilledSurvey(GameTestHelper helper, ServerPlayer player) {
        return stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER);
    }

    private static GameTestSequence stakeASurveyFilledWithDirt(GameTestHelper helper, ServerPlayer player,
                                                               BlockPos oppositeCorner) {
        return stakeASurveyFilledWith(helper, player, Blocks.DIRT, oppositeCorner);
    }

    private static GameTestSequence stakeASurveyFilledWith(GameTestHelper helper, ServerPlayer player, Block earth,
                                                           BlockPos oppositeCorner) {
        return helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (BlockPos pos : BlockPos.betweenClosed(SURVEY_CORNER, oppositeCorner)) {
                helper.setBlock(pos, earth);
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

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseOutlinesARoomWithOneLinePerEdge(GameTestHelper helper) {
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            List<GroundScan.Edge> edges = scanTheRoom(helper).edges();
            helper.assertTrue(edges.size() == 12 && edges.stream().allMatch(edge -> edge.length() == 3),
                    "a 3x3x3 room was outlined as " + edges);
            BlockPos lowestCorner = helper.absolutePos(ROOM_CENTER).offset(-1, -1, -1);
            helper.assertTrue(edges.stream().anyMatch(edge -> edge.axis() == Direction.Axis.Y && edge.start().equals(lowestCorner)),
                    "the edge at the lowest corner is missing from " + edges);

            helper.setBlock(ROOM_CENTER.below(), Blocks.STONE);
            helper.assertTrue(scanTheRoom(helper).edges().size() == 24, "a block on the floor was not outlined");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseSeesPastThinBlocksButNotThroughWater(GameTestHelper helper) {
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.setBlock(ROOM_CENTER.below(), Blocks.WHITE_CARPET);
        helper.setBlock(ROOM_CENTER.offset(1, -1, 1), Blocks.OAK_PRESSURE_PLATE);
        helper.setBlock(ROOM_CENTER.east(), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            helper.assertTrue(scanTheRoom(helper).edges().size() == 12, "a carpet, ladder or pressure plate was outlined");
            helper.assertTrue(GroundScan.around(helper.getLevel(), helper.absolutePos(ROOM_CENTER), 2, false, Optional.empty(), List.of()).edges().isEmpty(),
                    "walls were made up where the range ends");
            BlockPos.betweenClosed(ROOM_CENTER.offset(-1, -1, -1), ROOM_CENTER.offset(1, 1, 1))
                    .forEach(pos -> helper.setBlock(pos, Blocks.WATER));
            helper.assertTrue(scanTheRoom(helper).edges().isEmpty(), "a flooded room was outlined");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseTellsThePlayersOwnRoomFromOthers(GameTestHelper helper) {
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            GroundScan.Result fromInside = scanTheRoom(helper);
            helper.assertTrue(fromInside.otherRooms() == 0 && fromInside.edges().stream()
                            .allMatch(edge -> edge.feature() == GroundScan.Feature.PLAYERS_ROOM),
                    "the player's own room counted as another");
            GroundScan.Result fromAbove = GroundScan.around(helper.getLevel(), helper.absolutePos(ROOM_CENTER.above(3)),
                    RANGE_AROUND_THE_ROOM, false, Optional.empty(), List.of());
            helper.assertTrue(fromAbove.otherRooms() == 1, "found " + fromAbove.otherRooms() + " rooms underfoot");
            helper.assertTrue(fromAbove.nearestInOtherRooms().equals(helper.absolutePos(ROOM_CENTER.above())),
                    "the nearest part of the room was " + fromAbove.nearestInOtherRooms());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseTellsTwoRoomsAndLavaApart(GameTestHelper helper) {
        buildStoneBoxAround(helper, 1, 1, 1);
        BlockPos.betweenClosed(ROOM_CENTER.offset(0, -1, -1), ROOM_CENTER.offset(0, 1, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos feet = ROOM_CENTER.east();
        helper.setBlock(feet, Blocks.STONE_SLAB);
        helper.setBlock(ROOM_CENTER.offset(-1, -1, -1), Blocks.LAVA);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            GroundScan.Result found = GroundScan.around(helper.getLevel(), helper.absolutePos(feet),
                    RANGE_AROUND_THE_ROOM, true, Optional.empty(), List.of());
            helper.assertTrue(found.otherRooms() == 1, "found " + found.otherRooms() + " other rooms");
            helper.assertTrue(found.nearestInOtherRooms().equals(helper.absolutePos(ROOM_CENTER.west())),
                    "the nearest part of the other room was " + found.nearestInOtherRooms());
            helper.assertTrue(found.edges().stream().map(GroundScan.Edge::feature).distinct().toList()
                    .equals(List.of(GroundScan.Feature.values())), "lava is not drawn over the rooms");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseOutlinesBuriedLavaOnlyWithItsNode(GameTestHelper helper) {
        buildStoneBoxAround(helper, 0, 0, 0);
        helper.setBlock(ROOM_CENTER, Blocks.LAVA);
        helper.assertTrue(scanTheRoom(helper).edges().isEmpty(), "lava was outlined without the node");
        List<GroundScan.Edge> edges = GroundScan.around(helper.getLevel(), helper.absolutePos(ROOM_CENTER),
                RANGE_AROUND_THE_ROOM, true, Optional.empty(), List.of()).edges();
        helper.assertTrue(edges.size() == 12 && edges.stream()
                .allMatch(edge -> edge.feature() == GroundScan.Feature.LAVA && edge.length() == 1),
                "one block of lava was outlined as " + edges);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseSkipsSmallGapsAndOpenAirButFindsArchaeology(GameTestHelper helper) {
        BlockPos besideRoom = ROOM_CENTER.offset(0, -1, 2);
        helper.assertTrue(scanTheRoom(helper).edges().isEmpty(), "open air was outlined");
        buildStoneBoxAround(helper, 1, 0, 0);
        helper.setBlock(besideRoom, Blocks.SUSPICIOUS_GRAVEL);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            GroundScan.Result found = scanTheRoom(helper);
            helper.assertTrue(found.edges().isEmpty(), "a 3-block gap was outlined");
            helper.assertTrue(found.finds().equals(List.of(helper.absolutePos(besideRoom))),
                    "expected one find, not " + found.finds());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseSpendsGritAndNeedsEnoughOfIt(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        int cost = ServerConfigs.GROUNDSENSE_GRIT_LEVEL_1.get();
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 2 * cost - 1);
        helper.assertTrue(ReverieAbilities.GROUNDSENSE.get().canUse(player, 1), "refused with enough Grit");
        ReverieAbilities.GROUNDSENSE.get().onUse(player, 1);
        helper.assertTrue(grit(player) == cost - 1, "it left " + grit(player) + " Grit");
        helper.assertFalse(ReverieAbilities.GROUNDSENSE.get().canUse(player, 1), "usable without enough Grit");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseCostsHalfOnThePlayersSurvey(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        int cost = ServerConfigs.GROUNDSENSE_GRIT_LEVEL_1.get();
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), cost);
            player.moveTo(helper.absoluteVec(SURVEY_CORNER.above().getBottomCenter()));
            ReverieAbilities.GROUNDSENSE.get().onUse(player, 1);
            helper.assertTrue(grit(player) == cost - cost / 2, "a stamp on the survey left " + grit(player) + " Grit");
            player.moveTo(helper.absoluteVec(SURVEY_CORNER.above(4).getBottomCenter()));
            helper.assertFalse(ReverieAbilities.GROUNDSENSE.get().canUse(player, 1), "it was half price off the survey");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseDoesNotTakeTheOpenEndForARoom(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        end.getChunk(0, 0);
        BlockPos ground = end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(8, 0, 8));
        end.setBlockAndUpdate(ground, Blocks.END_STONE.defaultBlockState());
        helper.assertTrue(GroundScan.around(end, ground.above(), RANGE_AROUND_THE_ROOM, false, Optional.empty(), List.of()).edges().isEmpty(),
                "open air in the End was outlined");
        BlockPos platform = ground.above(5);
        BlockPos.betweenClosed(platform.offset(-1, 0, -1), platform.offset(1, 0, 1))
                .forEach(pos -> end.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState()));
        helper.assertTrue(GroundScan.around(end, platform.above(), RANGE_AROUND_THE_ROOM, false, Optional.empty(), List.of()).otherRooms() == 0,
                "the air under an End island counted as a room");
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void groundsenseHidesProtectedStructures(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos hidden = helper.absolutePos(ROOM_CENTER);
        LevelChunk chunk = protectOneBlock(helper, hidden);
        List<BoundingBox> pieces = ProtectedStructures.piecesKeepingOut(player, ReverieAbilities.GROUNDSENSE.get(),
                hidden.above(2), RANGE_AROUND_THE_ROOM);
        helper.assertTrue(pieces.equals(List.of(new BoundingBox(hidden))), "hid " + pieces);
        helper.assertTrue(AbilityAPI.isKeptOutByAStructureAt(player, ReverieAbilities.HUNTERS_MARK.get(), hidden),
                "Hunter's Mark reaches into a protected structure");
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(ProtectedStructures.piecesKeepingOut(player, ReverieAbilities.GROUNDSENSE.get(),
                hidden, RANGE_AROUND_THE_ROOM).isEmpty(), "something was hidden from a creative player");
        endProtection(chunk);
        logOut(helper, player);
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.setBlock(ROOM_CENTER.offset(2, 0, 0), Blocks.SUSPICIOUS_SAND);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            BlockPos above = helper.absolutePos(ROOM_CENTER.above(3));
            GroundScan.Result found = GroundScan.around(helper.getLevel(), above, 5, false, Optional.empty(), List.of());
            helper.assertTrue(found.otherRooms() == 1 && found.finds().size() == 1
                    && found.isInAnotherRoom().test(hidden) && !found.isInAnotherRoom().test(hidden.east(2))
                    && !found.isInAnotherRoom().test(hidden.east(40)), "the room was not sensed");
            GroundScan.Result besideTheRoom = GroundScan.around(helper.getLevel(), above, 5, false,
                    Optional.of(new BoundingBox(above).inflatedBy(1)), List.of());
            helper.assertTrue(besideTheRoom.otherRooms() == 0 && besideTheRoom.finds().isEmpty(),
                    "something outside the area was sensed");
            GroundScan.Result withHiddenRoom = GroundScan.around(helper.getLevel(), above, 5, false, Optional.empty(),
                    List.of(new BoundingBox(hidden).inflatedBy(2)));
            helper.assertTrue(withHiddenRoom.otherRooms() == 0 && withHiddenRoom.edges().isEmpty()
                    && withHiddenRoom.finds().isEmpty(), "a hidden room was sensed");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void diggingInsideThePlayersOwnRoomDoesNotEcho(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_PICKAXE);
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            player.getAttribute(ReverieAttributes.GROUNDSENSE_ECHO).setBaseValue(1);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 20);
            BlockPos dug = ROOM_CENTER.below();
            lookFrom(helper, player, dug.north(), 0, 0);
            ReverieAbilities.GROUNDSENSE.get().onUse(player, 1);
            Direction.Plane.HORIZONTAL.forEach(side -> {
                helper.setBlock(dug, Blocks.STONE);
                lookFrom(helper, player, dug.relative(side), 0, 0);
                digByHand(helper, player, dug);
                helper.assertTrue(grit(player) == 0, "a block in the player's own room echoed from the " + side);
            });
            logOut(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void breakingALadderDoesNotEcho(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_PICKAXE);
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            player.getAttribute(ReverieAttributes.GROUNDSENSE_ECHO).setBaseValue(1);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 20);
            BlockPos ladder = ROOM_CENTER.above(2);
            helper.setBlock(ladder, Blocks.LADDER);
            lookFrom(helper, player, ladder.above(), 0, 90);
            ReverieAbilities.GROUNDSENSE.get().onUse(player, 1);
            digByHand(helper, player, ladder);
            helper.assertTrue(grit(player) == 0, "breaking a ladder echoed");
            logOut(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void breakingIntoASensedRoomEchoesOnce(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_PICKAXE);
        buildStoneBoxAround(helper, 1, 1, 1);
        helper.runAfterDelay(TICKS_FOR_SKY_LIGHT_TO_LEAVE, () -> {
            player.getAttribute(ReverieAttributes.GROUNDSENSE_ECHO).setBaseValue(0.5);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 20);
            lookFrom(helper, player, ROOM_CENTER.below(), 0, 0);
            ReverieAbilities.GROUNDSENSE.get().onUse(player, 1);
            digByHand(helper, player, ROOM_CENTER.west(2));
            helper.assertTrue(grit(player) == 0, "the player's own room echoed");
            helper.setBlock(ROOM_CENTER.west(2), Blocks.STONE);
            lookFrom(helper, player, ROOM_CENTER.above(3), 0, 90);
            digByHand(helper, player, ROOM_CENTER.offset(2, 2, 2));
            helper.assertTrue(grit(player) == 0, "a block that opened nothing echoed");
            digByHand(helper, player, ROOM_CENTER.above(2));
            helper.assertTrue(grit(player) == 10, "breaking in gave back " + grit(player) + " Grit, not 10");
            helper.setBlock(ROOM_CENTER.above(2), Blocks.STONE);
            digByHand(helper, player, ROOM_CENTER.above(2));
            helper.assertTrue(grit(player) == 10, "one stamp echoed twice");
            helper.setBlock(ROOM_CENTER.above(2), Blocks.STONE);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 20);
            ReverieAbilities.GROUNDSENSE.get().onUse(player, 1);
            ReverieAbilities.GROUNDSENSE.get().echoIfPlayerArrivedInARoom(player);
            helper.assertTrue(grit(player) == 0, "the stamp echoed before the player went anywhere");
            lookFrom(helper, player, ROOM_CENTER.below(), 0, 0);
            ReverieAbilities.GROUNDSENSE.get().echoIfPlayerArrivedInARoom(player);
            helper.assertTrue(grit(player) == 10, "arriving in the room gave back " + grit(player) + " Grit, not 10");
            logOut(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void claySoilHardensIntoExtraGritOnlyWithTheNodeAndInClay(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeASurveyFilledWith(helper, player, Blocks.CLAY, OPPOSITE_SURVEY_CORNER).thenExecute(() -> {
            digFourFromTheSurvey(helper, player);
            helper.assertTrue(grit(player) == 1, "clay paid extra without the node");
            player.getAttribute(ReverieAttributes.GRIT_READ_THE_SOIL).setBaseValue(1);
            BlockPos.betweenClosed(SURVEY_CORNER, SURVEY_CORNER.south(3)).forEach(pos -> helper.setBlock(pos, Blocks.CLAY));
            digFourFromTheSurvey(helper, player);
            helper.assertTrue(grit(player) == 3, "four clay blocks brought 1 Grit to " + grit(player) + ", not 3");
            BlockPos.betweenClosed(SURVEY_CORNER, SURVEY_CORNER.south(3)).forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
            digFourFromTheSurvey(helper, player);
            helper.assertTrue(grit(player) == 4, "dirt in a clay survey paid extra");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static void digFourFromTheSurvey(GameTestHelper helper, ServerPlayer player) {
        BlockPos.betweenClosed(SURVEY_CORNER, SURVEY_CORNER.south(3)).forEach(pos -> digByHand(helper, player, pos));
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void looseSoilComesDownWithoutUndermine(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.GRIT_READ_THE_SOIL).setBaseValue(1 / 0.35);
        stakeASurveyFilledWith(helper, player, Blocks.SNOW_BLOCK, OPPOSITE_SURVEY_CORNER.above(3)).thenExecute(() -> {
            digByHandAndUndermine(helper, player, SURVEY_CORNER);
            helper.assertBlockNotPresent(Blocks.SNOW_BLOCK, SURVEY_CORNER.above());
            helper.assertBlockPresent(Blocks.SNOW_BLOCK, SURVEY_CORNER.above(2));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavatingASurveyCleanGivesBackAShareOfItsGrit(GameTestHelper helper) {
        excavateASurveyCleanWithEarnBonus(helper, 0);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theEarnBonusDoesNotAddToRefunds(GameTestHelper helper) {
        excavateASurveyCleanWithEarnBonus(helper, 1);
    }

    private static void excavateASurveyCleanWithEarnBonus(GameTestHelper helper, double earnBonus) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.GRIT_EARN_BONUS).setBaseValue(earnBonus);
        player.getAttribute(ReverieAttributes.EXCAVATE_CLEAN_SWEEP).setBaseValue(0.5);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 4);
            excavate(player);
            helper.assertTrue(grit(player) == 0, "an unfinished dig gave back " + grit(player) + " Grit");
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "the survey was not cleared");
            helper.assertTrue(grit(player) == 8, "a clean sweep of 8 blocks left " + grit(player) + " of 10 Grit, not 8");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateBreaksNaturalBouldersOnlyWithItsNodeAndForDoubleTheGrit(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos placedStone = SURVEY_CORNER.east();
        BlockPos ore = OPPOSITE_SURVEY_CORNER;
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            helper.setBlock(SURVEY_CORNER, Blocks.STONE);
            helper.setBlock(placedStone, Blocks.STONE);
            helper.setBlock(ore, Blocks.IRON_ORE);
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placedStone), null);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            helper.assertBlockPresent(Blocks.STONE, SURVEY_CORNER);
            helper.assertTrue(grit(player) == 3, "13 blocks left " + grit(player) + " of 10 Grit, not 3");
            player.getAttribute(ReverieAttributes.EXCAVATE_BOULDER_BREAKER).setBaseValue(1);
            excavate(player);
            helper.assertBlockPresent(Blocks.AIR, SURVEY_CORNER);
            helper.assertBlockPresent(Blocks.STONE, placedStone);
            helper.assertBlockPresent(Blocks.IRON_ORE, ore);
            helper.assertTrue(grit(player) == 2, "a boulder left " + grit(player) + " of 3 Grit, not 2");
            PlacedBlocks.forget(helper.getLevel(), helper.absolutePos(placedStone));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateLeavesBouldersAloneWithoutASurvey(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.EXCAVATE_BOULDER_BREAKER).setBaseValue(1);
        BlockPos dirt = DIG_POS.relative(player.getDirection());
        BlockPos stone = dirt.above();
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(dirt, Blocks.DIRT);
            helper.setBlock(stone, Blocks.STONE);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            helper.assertBlockPresent(Blocks.AIR, dirt);
            helper.assertBlockPresent(Blocks.STONE, stone);
            helper.assertTrue(grit(player) == 9,
                    "one dirt block left " + grit(player) + " of 10 Grit, not 9");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyStaysOpenUntilExcavateHasBrokenItsBoulders(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.EXCAVATE_BOULDER_BREAKER).setBaseValue(1);
        player.getAttribute(ReverieAttributes.EXCAVATE_CLEAN_SWEEP).setBaseValue(0.5);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)
                    .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 40);
            ExcavateJob job = ReverieAbilities.EXCAVATE.get().prepareJob(player, 1);
            while (job.processWave()) {
                checkSurveyTwice(player);
                helper.assertTrue(survey(player) != null, "the survey finished in the middle of the dig");
            }
            BlockPos.betweenClosed(SURVEY_CORNER, topCorner).forEach(pos -> helper.assertBlockPresent(Blocks.AIR, pos));
            helper.assertTrue(grit(player) == 28, "the clean sweep left " + grit(player) + " of 40 Grit, not 28");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish after the dig");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateDigsTheEarthUnderBouldersFirstAndRefundsItBeforeGritRunsOut(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.EXCAVATE_BOULDER_BREAKER).setBaseValue(1);
        player.getAttribute(ReverieAttributes.EXCAVATE_CLEAN_SWEEP).setBaseValue(0.5);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER.above(), topCorner).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0, "earth was left under the boulders");
            long bouldersLeft = BlockPos.betweenClosedStream(SURVEY_CORNER.above(), topCorner)
                    .filter(pos -> helper.getBlockState(pos).is(Blocks.STONE)).count();
            helper.assertTrue(bouldersLeft == 10 && grit(player) == 0, "10 Grit less 8 for the earth plus 4 back"
                    + " should break 6 of 16 boulders, but left " + bouldersLeft + " and " + grit(player) + " Grit");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish with its earth gone");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theEarthRefundPaysForBouldersAndClearingThemRefundsTheirShareToo(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.EXCAVATE_BOULDER_BREAKER).setBaseValue(1);
        player.getAttribute(ReverieAttributes.EXCAVATE_CLEAN_SWEEP).setBaseValue(0.5);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER)
                    .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 20);
            excavate(player);
            BlockPos.betweenClosed(SURVEY_CORNER, topCorner).forEach(pos -> helper.assertBlockPresent(Blocks.AIR, pos));
            helper.assertTrue(grit(player) == 8, "8 for the earth with 4 back, then 16 for the boulders with 8 back,"
                    + " left " + grit(player) + " of 20 Grit, not 8");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aSurveyOfOnlyStoneFinishesOnceExcavated(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.EXCAVATE_BOULDER_BREAKER).setBaseValue(1);
        stakeASurveyFilledWith(helper, player, Blocks.STONE, OPPOSITE_SURVEY_CORNER).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) != null, "the survey finished with stone left");
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            excavate(player);
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the excavated stone survey did not finish");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void restoringAFillOnlyGrowsGrassOnTop(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.BACKFILL_RESTORATION).setBaseValue(0.5);
        BlockPos topCorner = SURVEY_CORNER.offset(1, 1, 1);
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, topCorner).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIRT, 8));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            lookFrom(helper, player, topCorner.above(), 0, 90);
            backfill(helper, player);
            helper.assertBlockPresent(Blocks.DIRT, SURVEY_CORNER);
            helper.assertBlockPresent(Blocks.GRASS_BLOCK, topCorner);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateUnearthsFindsWithKeenSpade(GameTestHelper helper) {
        excavateAWholeSurveyOfCertainFinds(helper, 1, finds ->
                helper.assertTrue(finds >= 32, "32 certain finds gave " + finds + " items"));
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateUnearthsNothingWithoutKeenSpade(GameTestHelper helper) {
        excavateAWholeSurveyOfCertainFinds(helper, 0, finds ->
                helper.assertTrue(finds == 0, "Excavate unearthed " + finds + " items without Keen Spade"));
    }

    private static void excavateAWholeSurveyOfCertainFinds(GameTestHelper helper, double keenSpade, IntConsumer checkFinds) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.GRIT_FIND_CHANCE).setBaseValue(1);
            player.getAttribute(ReverieAttributes.EXCAVATE_KEEN_SPADE).setBaseValue(keenSpade);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 16);
            withJackpotChance(0, () -> excavate(player));
            helper.assertTrue(itemsCarriedBesidesTheShovel(player) == 0, "Excavate handed over a find early");
            checkSurveyTwice(player);
            helper.assertTrue(survey(player) == null, "the survey did not finish");
            checkFinds.accept(itemsCarriedBesidesTheShovel(player));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavatedPlacedEarthDoesNotCountAsCleared(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER.above(), OPPOSITE_SURVEY_CORNER.above())
                    .forEach(pos -> PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(pos), null));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 16);
            excavate(player);
            surveys.updateAndFinishIfCleared(player);
            int blocksCleared = surveys.updateAndFinishIfCleared(player).orElseThrow().blocksCleared();
            helper.assertTrue(blocksCleared == 16, blocksCleared + " blocks counted as cleared, not 16");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dirtComesLooseWithReadTheSoil(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIAMOND_SHOVEL);
        stakeASurveyFilledWithDirt(helper, player, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            helper.assertFalse(comesLooseWithinManyDigs(helper, player), "dirt came loose without the node");
            player.getAttribute(ReverieAttributes.GRIT_READ_THE_SOIL).setBaseValue(4);
            helper.assertTrue(comesLooseWithinManyDigs(helper, player), "dirt never came loose");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static boolean comesLooseWithinManyDigs(GameTestHelper helper, ServerPlayer player) {
        for (int dug = 0; dug < 250; dug++) {
            helper.setBlock(OPPOSITE_SURVEY_CORNER.above(), Blocks.DIRT);
            digByHand(helper, player, OPPOSITE_SURVEY_CORNER.above());
            if (ReverieAbilities.GRIT.get().surveys().looseEarthOf(player).isPresent()) {
                return true;
            }
        }
        return false;
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void gravelHidesMoreFindsWithReadTheSoil(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        BlockPos.betweenClosed(SURVEY_CORNER.below(), OPPOSITE_SURVEY_CORNER.below())
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        stakeASurveyFilledWith(helper, player, Blocks.GRAVEL, OPPOSITE_SURVEY_CORNER.above()).thenExecute(() -> {
            BlockPos gravel = helper.absolutePos(SURVEY_CORNER);
            double usualChance = surveys.findChance(player, gravel);
            helper.assertTrue(usualChance == ServerConfigs.GRIT_SURVEY_FIND_CHANCE.get(), "gravel helped without the node");
            player.getAttribute(ReverieAttributes.GRIT_READ_THE_SOIL).setBaseValue(1);
            helper.assertTrue(surveys.findChance(player, gravel) == usualChance + 0.001, "gravel hid no more finds");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void excavateCostsLessAtHigherLevels(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 3, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.EXCAVATE.get(), 2);
            helper.assertTrue(ExcavateAbility.gritPerBlock(player) == 0.45,
                    "level 2 costs " + ExcavateAbility.gritPerBlock(player) + " Grit a block, not 0.45");
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.EXCAVATE.get(), 3);
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 6);
            excavate(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 0,
                    "6 Grit left " + dirtLeftInTheSurvey(helper) + " of 16 blocks at level 3");
            helper.assertTrue(grit(player) == 0, "16 blocks left " + grit(player) + " of 6 Grit at level 3");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFillStillRestoresTheGroundAroundABlockItHadToSpare(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.BACKFILL_RESTORATION).setBaseValue(1);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            helper.spawnWithNoFreeWill(EntityType.PIG, OPPOSITE_SURVEY_CORNER);
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIRT, 15));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            lookFrom(helper, player, SURVEY_CORNER.offset(1, 1, 1), 0, 90);
            backfill(helper, player);
            helper.assertBlockPresent(Blocks.AIR, OPPOSITE_SURVEY_CORNER);
            helper.assertBlockPresent(Blocks.GRASS_BLOCK, SURVEY_CORNER);
            helper.assertTrue(grit(player) == 10, "a restored fill left " + grit(player) + " of 10 Grit, not 10");
            helper.killAllEntitiesOfClass(Pig.class);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fillingASurveyCompletelyRestoresGrassAndGrit(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.BACKFILL_RESTORATION).setBaseValue(0.5);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.DIRT, 16));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            lookFrom(helper, player, SURVEY_CORNER.offset(1, 1, 1), 0, 90);
            backfill(helper, player);
            helper.assertBlockPresent(Blocks.GRASS_BLOCK, SURVEY_CORNER);
            helper.assertBlockPresent(Blocks.GRASS_BLOCK, OPPOSITE_SURVEY_CORNER);
            helper.assertTrue(grit(player) == 8, "a restored fill left " + grit(player) + " of 10 Grit, not 8");
            player.setShiftKeyDown(true);
            backfill(helper, player);
            helper.assertBlockPresent(Blocks.AIR, SURVEY_CORNER);
            helper.assertTrue(grit(player) == 10, "taking back a restored fill left " + grit(player) + " Grit, not 10");
            helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 16, "the dirt was not given back");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillCostsLessGritAtHigherLevels(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        for (int level = 1; level <= 3; level++) {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.BACKFILL.get(), level);
            double expected = ServerConfigs.BACKFILL_GRIT_PER_BLOCK.get() * (1.2 - 0.2 * level);
            helper.assertTrue(Math.abs(BackfillAbility.gritPerBlock(player) - expected) < 0.0001,
                    "level " + level + " pays " + BackfillAbility.gritPerBlock(player) + " a block, not " + expected);
        }
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillCatchesAFallOnlyWithSoftLanding(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(64);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        BlockPos falling = DIG_POS.above(5);
        lookFrom(helper, player, falling, 0, 90);
        player.setOnGround(false);
        player.fallDistance = 10;
        player.setKnownMovement(new Vec3(0, -0.6, 0));
        helper.assertFalse(ReverieAbilities.BACKFILL.get().canUse(player, 1), "a fall was caught without the node");
        player.getAttribute(ReverieAttributes.BACKFILL_SOFT_LANDING).setBaseValue(1);
        startToBackfill(helper, player);
        BlockPos pad = falling.below(4);
        BlockPos.betweenClosed(pad.offset(-1, 0, -1), pad.offset(1, 0, 1))
                .forEach(pos -> helper.assertBlockPresent(Blocks.DIRT, pos));
        helper.assertBlockPresent(Blocks.AIR, pad.above());
        BlockPos lava = DIG_POS.east(4);
        helper.setBlock(lava, Blocks.LAVA);
        lookFrom(helper, player, lava.above(3), 0, 90);
        player.setOnGround(false);
        helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks()
                .contains(helper.absolutePos(lava.above())), "the pad was not put on top of the lava");
        helper.setBlock(lava, Blocks.AIR);
        lookFrom(helper, player, pad.above(), 0, 90);
        player.fallDistance = 30;
        player.causeFallDamage(30, 1, helper.getLevel().damageSources().fall());
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the landing hurt");
        player.setOnGround(false);
        lookFrom(helper, player, pad.above().east(4), 0, 90);
        helper.assertFalse(ReverieAbilities.BACKFILL.get().isLandingSoftlyOnLastBuild(player),
                "a landing beside the pad was soft");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFillGoesBackForBlocksAMobWasStandingIn(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            prepareToFillTheEmptiedSurvey(helper, player);
            Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, SURVEY_CORNER.offset(1, 0, 1));
            startToBackfill(helper, player);
            for (int tick = 0; tick < 9; tick++) {
                ReverieAbilities.BACKFILL.get().placeNextBlocks(player);
            }
            helper.assertBlockPresent(Blocks.AIR, SURVEY_CORNER.offset(1, 0, 1));
            pig.discard();
            finishBackfilling(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 16, "the fill left a hole where the mob had stood");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aGravelFillGoesBackForTheWholeColumnAMobStoodIn(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        BlockPos topCorner = OPPOSITE_SURVEY_CORNER.above();
        stakeASurveyFilledWithDirt(helper, player, topCorner).thenExecute(() -> {
            BlockPos.betweenClosed(SURVEY_CORNER, topCorner).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            BlockPos.betweenClosed(SURVEY_CORNER.below(), OPPOSITE_SURVEY_CORNER.below())
                    .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.GRAVEL, 64));
            AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
            lookFrom(helper, player, SURVEY_CORNER.offset(1, 2, 1), 0, 90);
            BlockPos mobPos = SURVEY_CORNER.offset(1, 0, 1);
            Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, mobPos);
            startToBackfill(helper, player);
            for (int tick = 0; tick < 9; tick++) {
                ReverieAbilities.BACKFILL.get().placeNextBlocks(player);
            }
            helper.assertBlockPresent(Blocks.AIR, mobPos);
            pig.discard();
            finishBackfilling(player);
            helper.assertBlockPresent(Blocks.GRAVEL, mobPos);
            helper.assertBlockPresent(Blocks.GRAVEL, mobPos.above());
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFillStopsWithoutARefundWhenItsSurveyEnds(GameTestHelper helper) {
        interruptAFillAndCheckItIsNotRefunded(helper, player -> ReverieAbilities.GRIT.get().surveys().end(player));
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFillStopsWithoutARefundWhenThePlayerMayNotBuild(GameTestHelper helper) {
        interruptAFillAndCheckItIsNotRefunded(helper, player -> player.setGameMode(GameType.ADVENTURE));
    }

    private static void interruptAFillAndCheckItIsNotRefunded(GameTestHelper helper, Consumer<ServerPlayer> interrupt) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.BACKFILL_RESTORATION).setBaseValue(1);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            prepareToFillTheEmptiedSurvey(helper, player);
            startToBackfill(helper, player);
            interrupt.accept(player);
            finishBackfilling(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 1, "the interrupted fill carried on");
            helper.assertTrue(grit(player) == 9, "an interrupted fill was refunded, leaving " + grit(player) + " Grit");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aLandingInterruptsAFillStillUnderway(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        player.getAttribute(ReverieAttributes.BACKFILL_SOFT_LANDING).setBaseValue(1);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            prepareToFillTheEmptiedSurvey(helper, player);
            startToBackfill(helper, player);
            helper.assertFalse(ReverieAbilities.BACKFILL.get().canUse(player, 1), "a second build started mid-build");
            player.setOnGround(false);
            player.fallDistance = 10;
            startToBackfill(helper, player);
            finishBackfilling(player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 9,
                    "the landing did not replace the fill but left " + dirtLeftInTheSurvey(helper) + " blocks");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void serverTicksFinishABuildByThemselves(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.IRON_SHOVEL);
        stakeAFilledSurvey(helper, player).thenExecute(() -> {
            prepareToFillTheEmptiedSurvey(helper, player);
            letScheduledJobsRun(player);
            startToBackfill(helper, player);
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 1, "the fill did not start with one block");
        }).thenIdle(15).thenExecute(() -> {
            helper.assertTrue(dirtLeftInTheSurvey(helper) == 16, "15 ticks placed " + dirtLeftInTheSurvey(helper));
            logOut(helper, player);
        }).thenSucceed();
    }

    private static void prepareToFillTheEmptiedSurvey(GameTestHelper helper, ServerPlayer player) {
        BlockPos.betweenClosed(SURVEY_CORNER, OPPOSITE_SURVEY_CORNER).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(Items.DIRT, 64));
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 10);
        lookFrom(helper, player, SURVEY_CORNER.offset(1, 1, 1), 0, 90);
    }

    private static void letScheduledJobsRun(ServerPlayer player) {
        Map<UUID, ServerPlayer> playersByUuid = ObfuscationReflectionHelper.getPrivateValue(
                PlayerList.class, player.server.getPlayerList(), "playersByUUID");
        playersByUuid.put(player.getUUID(), player);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void backfillPathsStopAtSolidGround(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        BlockPos start = new BlockPos(1, 5, 2);
        BlockPos.betweenClosed(start.offset(0, -4, -1), start.offset(5, 0, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos cave = start.offset(4, -4, 0);
        helper.setBlock(cave, Blocks.AIR);
        helper.setBlock(start.east(), Blocks.MUD);
        lookFrom(helper, player, start.above(), -90, 45);
        helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks().isEmpty(),
                "stairs reached a cave through solid ground");
        BlockPos gap = start.east(2);
        BlockPos.betweenClosed(gap.offset(0, -4, -1), gap.offset(3, 0, 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        lookFrom(helper, player, start.above(), -90, 0);
        helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks()
                .contains(helper.absolutePos(gap)), "a bridge did not cross the ground in front of a gap");
        for (Block steppedOver : List.of(Blocks.OAK_PRESSURE_PLATE, Blocks.OAK_SLAB)) {
            helper.setBlock(start.east().above(), steppedOver);
            helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks()
                    .contains(helper.absolutePos(gap)), "a bridge stopped at " + steppedOver);
        }
        helper.setBlock(start.east().above(), Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 8));
        helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks().isEmpty(),
                "a bridge went under deep snow");
        helper.setBlock(start.east().above(), Blocks.AIR);
        lookFrom(helper, player, start.east().above(), -90, 45);
        helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks()
                .contains(helper.absolutePos(gap.below())), "stairs did not go down from an edge");
        BlockPos caveBesideTheStairs = gap.offset(1, -2, 1);
        helper.setBlock(caveBesideTheStairs.above(), Blocks.STONE);
        helper.assertFalse(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks()
                .contains(helper.absolutePos(caveBesideTheStairs)), "stairs reached a cave beside them");
        helper.setBlock(gap.above(), Blocks.OAK_FENCE);
        lookFrom(helper, player, start.above(), -90, 0);
        helper.assertTrue(BackfillPlan.aimedBy(player, 1, Optional.empty()).blocks().isEmpty(),
                "a bridge went through a wall");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aCausewayGrowsFromItsEndUntilThePlayerSneaks(GameTestHelper helper) {
        ServerPlayer player = digger(helper, 1, Items.DIRT);
        player.getMainHandItem().setCount(64);
        AbilityAPI.setResourceValue(player, ReverieAbilities.GRIT.get(), 20);
        BlockPos start = new BlockPos(1, 5, 2);
        helper.setBlock(start, Blocks.STONE);
        lookFrom(helper, player, start.above(), -90, 0);
        BackfillJob job = new BackfillJob(player, BackfillPlan.aimedBy(player, 1, Optional.empty()));
        helper.assertFalse(job.canBecomeACauseway(player), "a bridge grew without the node");
        player.getAttribute(ReverieAttributes.BACKFILL_CAUSEWAY).setBaseValue(10);
        helper.assertTrue(job.canBecomeACauseway(player), "the node did not let the bridge grow");
        for (int i = 0; i < 4; i++) {
            job.placeNextBlocks(player);
        }
        lookFrom(helper, player, start.east().above(), -90, 0);
        player.setKnownMovement(new Vec3(0.2, 0, 0));
        job.growCauseway(player);
        helper.assertBlockPresent(Blocks.DIRT, start.east(4));
        helper.assertBlockPresent(Blocks.AIR, start.east(5));
        while (job.placeNextBlocks(player)) {
            helper.assertTrue(job.isStillPlacing(player), "the bridge stalled");
        }
        lookFrom(helper, player, start.east(5).above(), 0, 0);
        player.setKnownMovement(Vec3.ZERO);
        helper.assertTrue(job.growCauseway(player).isEmpty(), "the causeway grew under a player standing still");
        player.setKnownMovement(new Vec3(0, 0, 0.2));
        BlockPos blockedCell = start.offset(4, 0, 3);
        helper.spawnWithNoFreeWill(EntityType.CHICKEN, blockedCell).setNoGravity(true);
        List<BlockPos> grown = job.growCauseway(player);
        helper.assertTrue(!grown.isEmpty() && !grown.contains(helper.absolutePos(blockedCell)),
                "the causeway did not grow around a mob but " + grown);
        helper.assertBlockPresent(Blocks.AIR, blockedCell);
        helper.assertBlockPresent(Blocks.DIRT, start.offset(5, 0, 3));
        helper.assertBlockPresent(Blocks.AIR, start.offset(5, 0, 4));
        helper.assertTrue(job.growCauseway(player).isEmpty(), "the causeway grew with nothing ahead to fill");
        helper.assertTrue(job.canCausewayGrow(player), "the causeway stopped early");
        lookFrom(helper, player, start.offset(5, 1, 1), 0, 0);
        helper.assertFalse(job.growCauseway(player).isEmpty(), "one blocked cell ended the causeway");
        player.setShiftKeyDown(true);
        helper.assertFalse(job.canCausewayGrow(player), "sneaking did not stop the causeway");
        job.takeBack(player);
        helper.assertBlockPresent(Blocks.AIR, start.offset(5, 0, 3));
        helper.assertTrue(grit(player) == 20, "taking it back left " + grit(player) + " Grit, not 20");
        logOut(helper, player);
        helper.succeed();
    }

    private static LevelChunk protectOneBlock(GameTestHelper helper, BlockPos pos) {
        Structure structure = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getOrThrow(BuiltinStructures.BURIED_TREASURE);
        ((IStructure) structure).structureShield$setIsShielded(true);
        LevelChunk chunk = helper.getLevel().getChunkAt(pos);
        chunk.setStartForStructure(structure, new StructureStart(structure, chunk.getPos(), 0,
                new PiecesContainer(List.of(new BuriedTreasurePieces.BuriedTreasurePiece(pos)))));
        chunk.addReferenceForStructure(structure, chunk.getPos().toLong());
        ProtectedStructureIndex.INSTANCE.clear();
        return chunk;
    }

    private static void endProtection(LevelChunk chunk) {
        chunk.setAllStarts(Map.of());
        chunk.setAllReferences(Map.of());
        ProtectedStructureIndex.INSTANCE.clear();
    }

    private static void buildStoneBoxAround(GameTestHelper helper, int hollowX, int hollowY, int hollowZ) {
        BlockPos.betweenClosed(ROOM_CENTER.offset(-2, -2, -2), ROOM_CENTER.offset(2, 2, 2)).forEach(pos -> {
            BlockPos fromCenter = pos.subtract(ROOM_CENTER);
            boolean isHollow = Math.abs(fromCenter.getX()) <= hollowX && Math.abs(fromCenter.getY()) <= hollowY
                    && Math.abs(fromCenter.getZ()) <= hollowZ;
            helper.setBlock(pos, isHollow ? Blocks.AIR : Blocks.STONE);
        });
    }

    private static GroundScan.Result scanTheRoom(GameTestHelper helper) {
        return GroundScan.around(helper.getLevel(), helper.absolutePos(ROOM_CENTER), RANGE_AROUND_THE_ROOM, false, Optional.empty(), List.of());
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
