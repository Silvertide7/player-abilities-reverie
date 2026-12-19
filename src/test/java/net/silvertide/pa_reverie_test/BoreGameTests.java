package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.BoreAbility;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.BoreDig;
import net.silvertide.player_abilities.api.AbilityAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BoreGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos STANDING_POS = new BlockPos(4, 1, 1);
    private static final int TICKS_TO_CLEAR_THE_CUT = 20;
    private static final int TICKS_PAST_A_LEVEL_ONE_BORE = 125;
    private static final int COOLDOWN_TICKS_BEFORE_THE_STRIKE = 1200;
    private static final int STRIKE_REFUND_SECONDS = 10;
    private static final float FACING_WEST = 90.0f;
    private static final int EXTRA_DRILL_SECONDS = 5;
    private static final int SMALL_BUDGET = 8;
    private static final ResourceLocation TEST_GLINT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "bore_test_glint");

    private BoreGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void standingDrillCutsAThreeByThreeAheadLeavesOreAndSpendsItsCharge(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos oreInTheCut = STANDING_POS.offset(1, 2, 1);
            helper.setBlock(oreInTheCut, Blocks.IRON_ORE);
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            for (int ahead = 1; ahead <= 2; ahead++) {
                for (int across = -1; across <= 1; across++) {
                    for (int up = 0; up <= 2; up++) {
                        BlockPos pos = STANDING_POS.offset(across, up, ahead);
                        if (!pos.equals(oreInTheCut)) {
                            helper.assertBlockPresent(Blocks.AIR, pos);
                        }
                    }
                }
            }
            helper.assertBlockPresent(Blocks.IRON_ORE, oreInTheCut);
            helper.assertBlockPresent(Blocks.STONE, STANDING_POS.offset(2, 1, 1));
            helper.assertTrue(AbilityAPI.getCooldown(player, bore()).isPresent(), "the bore did not spend its charge");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillBreaksTheCentreFirstThenGoesClockwiseFromTheTop(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos centre = STANDING_POS.offset(0, 1, 1);
            startBoreAndTick(player, 1);
            helper.assertBlockPresent(Blocks.AIR, centre);
            helper.assertBlockPresent(Blocks.AIR, centre.above());
            helper.assertBlockPresent(Blocks.STONE, centre.below());
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillFollowsWhereYouLook(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            player.setYRot(FACING_WEST);
            player.setYHeadRot(FACING_WEST);
            tick(player, TICKS_TO_CLEAR_THE_CUT);
            helper.assertBlockPresent(Blocks.AIR, STANDING_POS.offset(-2, 1, 0));
            helper.assertBlockPresent(Blocks.AIR, STANDING_POS.offset(-1, 1, 0));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void crouchingDrillCutsANarrowHole(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.setPose(Pose.CROUCHING);
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            for (int ahead = 1; ahead <= 2; ahead++) {
                helper.assertBlockPresent(Blocks.AIR, STANDING_POS.south(ahead));
                helper.assertBlockPresent(Blocks.AIR, STANDING_POS.south(ahead).above());
            }
            helper.assertBlockPresent(Blocks.STONE, STANDING_POS.south().east());
            helper.assertBlockPresent(Blocks.STONE, STANDING_POS.south().west());
            helper.assertBlockPresent(Blocks.STONE, STANDING_POS.south().above(2));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillLeavesStoneHoldingBackLava(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(STANDING_POS.offset(0, 1, 3), Blocks.LAVA);
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            helper.assertBlockPresent(Blocks.STONE, STANDING_POS.offset(0, 1, 2));
            helper.assertBlockPresent(Blocks.AIR, STANDING_POS.offset(0, 1, 1));
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillLeavesBedrockAndCutsAroundIt(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos bedrock = STANDING_POS.offset(0, 1, 1);
            helper.setBlock(bedrock, Blocks.BEDROCK);
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            helper.assertBlockPresent(Blocks.BEDROCK, bedrock);
            helper.assertBlockPresent(Blocks.AIR, bedrock.above());
            helper.assertBlockPresent(Blocks.AIR, bedrock.south());
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillStopsWhenThePickaxeLeavesYourHand(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            startBoreAndTick(player, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            tick(player, 1);
            helper.assertFalse(AbilityAPI.getActiveEffects(player).containsKey(bore()), "the drill kept running");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillEndsWhenItsTimeRunsOut(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            startBoreAndTick(player, 1);
            helper.assertTrue(AbilityAPI.getActiveEffects(player).containsKey(bore()), "the drill did not start");
            tick(player, TICKS_PAST_A_LEVEL_ONE_BORE);
            helper.assertFalse(AbilityAPI.getActiveEffects(player).containsKey(bore()), "the drill outlasted its time");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillRestartedAfterARelogEndsInsteadOfGettingAFreshBudget(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            startBoreAndTick(player, 3);
            AbilityAPI.restartActiveEffects(player);
            helper.assertFalse(AbilityAPI.getActiveEffects(player).containsKey(bore()),
                    "the relogged drill kept going");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void tappingAgainWhileDrillingSpendsNoCharge(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, bore(), 3);
            startBoreAndTick(player, 2);
            AbilityAPI.use(player, bore());
            int chargesLeft = AbilityAPI.getCharges(player, bore());
            helper.assertTrue(chargesLeft == 1, "a second tap left " + chargesLeft + " of 2 charges");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void wideDrillKeepsTheFloorUnlessYouLookDown(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, bore(), 1);
            player.getAttribute(ReverieAttributes.BORE_EXTRA_RADIUS).setBaseValue(2);
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            helper.assertBlockPresent(Blocks.AIR, STANDING_POS.south());
            helper.assertBlockPresent(Blocks.STONE, STANDING_POS.south().below());
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void drillLeavesWaterloggedBlocks(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos slabPos = STANDING_POS.offset(0, 1, 1);
            helper.setBlock(slabPos, Blocks.STONE_SLAB.defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, true));
            startBoreAndTick(player, TICKS_TO_CLEAR_THE_CUT);
            helper.assertBlockPresent(Blocks.STONE_SLAB, slabPos);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void extraSecondsLengthenTheDrill(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.BORE_EXTRA_SECONDS).setBaseValue(EXTRA_DRILL_SECONDS);
            startBoreAndTick(player, TICKS_PAST_A_LEVEL_ONE_BORE);
            helper.assertTrue(AbilityAPI.getActiveEffects(player).containsKey(bore()), "extra seconds were not added");
            tick(player, EXTRA_DRILL_SECONDS * 20);
            helper.assertFalse(AbilityAPI.getActiveEffects(player).containsKey(bore()), "the drill never ended");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void deepslateSpecializationMakesDeepslateCostLikeStone(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            int deepslateBrokenUnspecialized = deepslateBrokenWithASmallBudget(helper, player, false);
            int deepslateBrokenSpecialized = deepslateBrokenWithASmallBudget(helper, player, true);
            helper.assertTrue(deepslateBrokenUnspecialized == SMALL_BUDGET / 2,
                    "unspecialized drill broke " + deepslateBrokenUnspecialized + " deepslate");
            helper.assertTrue(deepslateBrokenSpecialized == SMALL_BUDGET,
                    "specialized drill broke " + deepslateBrokenSpecialized + " deepslate");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static int deepslateBrokenWithASmallBudget(GameTestHelper helper, ServerPlayer player,
                                                       boolean deepslateCostsLikeStone) {
        for (int x = 2; x <= 6; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = 2; z <= 4; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.DEEPSLATE);
                }
            }
        }
        BoreDig dig = new BoreDig(player, 1, SMALL_BUDGET, 10.0, false, deepslateCostsLikeStone);
        for (int tick = 0; tick < TICKS_TO_CLEAR_THE_CUT && !dig.isFinished(); tick++) {
            dig.tick();
        }
        int broken = 0;
        for (int x = 2; x <= 6; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = 2; z <= 4; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).isAir()) {
                        broken++;
                    }
                }
            }
        }
        return broken;
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void strikingAGlintTakesTimeOffBoresCooldown(GameTestHelper helper) {
        ServerPlayer player = borerStandingInStone(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GLINT.get(), 1);
            player.getAttribute(ReverieAttributes.BORE_STRIKE_REFUND_SECONDS).setBaseValue(STRIKE_REFUND_SECONDS);
            AbilityAPI.setCooldown(player, bore(), COOLDOWN_TICKS_BEFORE_THE_STRIKE);
            BlockPos orePos = helper.absolutePos(STANDING_POS.south(2));
            helper.setBlock(STANDING_POS.south(2), Blocks.IRON_ORE);
            GlintAbility glint = ReverieAbilities.GLINT.get();
            helper.assertTrue(glint.tryCreate(player, orePos, 100, TEST_GLINT_SOURCE), "test glint was not lit");
            helper.assertTrue(player.gameMode.destroyBlock(orePos), "glint was not broken");
            int remainingTicks = AbilityAPI.getCooldown(player, bore()).orElseThrow().remainingTicks();
            helper.assertTrue(remainingTicks == COOLDOWN_TICKS_BEFORE_THE_STRIKE - STRIKE_REFUND_SECONDS * 20,
                    "bore cooldown after a strike was " + remainingTicks + " ticks");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static ServerPlayer borerStandingInStone(GameTestHelper helper) {
        for (int x = 0; x <= 8; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = 0; z <= 6; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        helper.setBlock(STANDING_POS, Blocks.AIR);
        helper.setBlock(STANDING_POS.above(), Blocks.AIR);
        ServerPlayer player = connectedPlayer(helper, "bore-test");
        BlockPos absoluteStandingPos = helper.absolutePos(STANDING_POS);
        player.moveTo(absoluteStandingPos.getX() + 0.5, absoluteStandingPos.getY(), absoluteStandingPos.getZ() + 0.5,
                0.0f, 0.0f);
        player.setYHeadRot(0.0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, bore(), 1);
        return player;
    }

    private static void startBoreAndTick(ServerPlayer player, int ticks) {
        AbilityAPI.use(player, bore());
        tick(player, ticks);
    }

    private static void tick(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            AbilityAPI.serverTick(player);
        }
    }

    private static BoreAbility bore() {
        return ReverieAbilities.BORE.get();
    }
}
