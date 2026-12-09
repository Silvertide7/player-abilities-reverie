package net.silvertide.pa_reverie_test;

import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.MAX_STACKS;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.playerWithMomentumHolding;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MomentumScalingPassivesGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final double AMOUNT_TOLERANCE = 1.0e-6;
    private static final double BASE_MOVEMENT_SPEED = 0.1;
    private static final double BASE_STEP_HEIGHT = 0.6;
    private static final double BASE_BLOCK_REACH = 4.5;
    private static final double LEVEL_2_SPEED_BONUS_PER_STACK = 0.02;
    private static final double STEP_HEIGHT_BONUS_AT_FULL = 0.5;
    private static final double LEVEL_2_REACH_BONUS_PER_STACK = 0.1;
    private static final double LEVEL_1_REACH_BONUS_PER_STACK = 0.05;
    private static final int PARTIAL_STACKS = 3;

    private MomentumScalingPassivesGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void woodsmansStrideScalesSpeedPerStackAndStepsUpAtFull(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.WOODSMANS_STRIDE.get(), 2);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int stacks = 1; stacks <= MAX_STACKS; stacks++) {
                AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), stacks);
                assertAttribute(helper, player, Attributes.MOVEMENT_SPEED,
                        BASE_MOVEMENT_SPEED * (1 + LEVEL_2_SPEED_BONUS_PER_STACK * stacks));
                assertAttribute(helper, player, Attributes.STEP_HEIGHT,
                        stacks == MAX_STACKS ? BASE_STEP_HEIGHT + STEP_HEIGHT_BONUS_AT_FULL : BASE_STEP_HEIGHT);
            }
            AbilityAPI.addResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), -MAX_STACKS);
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED);
            assertAttribute(helper, player, Attributes.STEP_HEIGHT, BASE_STEP_HEIGHT);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fullMomentumWithoutStrideChangesNoSpeed(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED);
            assertAttribute(helper, player, Attributes.STEP_HEIGHT, BASE_STEP_HEIGHT);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void revokingMomentumAtFullStacksLeavesStrideNothingToRead(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.WOODSMANS_STRIDE.get(), 2);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, ReverieAbilities.FELLERS_MOMENTUM.get());
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED);
            assertAttribute(helper, player, Attributes.STEP_HEIGHT, BASE_STEP_HEIGHT);
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void togglingStrideAtFullMomentumRemovesAndRestoresAtOnce(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.WOODSMANS_STRIDE.get(), 2);
        double fullStrideSpeed = BASE_MOVEMENT_SPEED * (1 + LEVEL_2_SPEED_BONUS_PER_STACK * MAX_STACKS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, fullStrideSpeed);
            AbilityAPI.setPassiveEnabled(player, ReverieAbilities.WOODSMANS_STRIDE.get(), false);
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED);
            assertAttribute(helper, player, Attributes.STEP_HEIGHT, BASE_STEP_HEIGHT);
            AbilityAPI.setPassiveEnabled(player, ReverieAbilities.WOODSMANS_STRIDE.get(), true);
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, fullStrideSpeed);
            assertAttribute(helper, player, Attributes.STEP_HEIGHT, BASE_STEP_HEIGHT + STEP_HEIGHT_BONUS_AT_FULL);
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, ReverieAbilities.WOODSMANS_STRIDE.get());
            assertAttribute(helper, player, Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void longReachExtendsBlockReachPerStackAndLevel(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.LONG_REACH.get(), 1);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), PARTIAL_STACKS);
            assertAttribute(helper, player, Attributes.BLOCK_INTERACTION_RANGE,
                    BASE_BLOCK_REACH + LEVEL_1_REACH_BONUS_PER_STACK * PARTIAL_STACKS);
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
            assertAttribute(helper, player, Attributes.BLOCK_INTERACTION_RANGE,
                    BASE_BLOCK_REACH + LEVEL_1_REACH_BONUS_PER_STACK * MAX_STACKS);
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.LONG_REACH.get(), 2);
            assertAttribute(helper, player, Attributes.BLOCK_INTERACTION_RANGE,
                    BASE_BLOCK_REACH + LEVEL_2_REACH_BONUS_PER_STACK * MAX_STACKS);
            AbilityAPI.setPassiveEnabled(player, ReverieAbilities.LONG_REACH.get(), false);
            assertAttribute(helper, player, Attributes.BLOCK_INTERACTION_RANGE, BASE_BLOCK_REACH);
            logOut(helper, player);
        }).thenSucceed();
    }

    private static void assertAttribute(GameTestHelper helper, ServerPlayer player, Holder<Attribute> attribute,
                                        double expected) {
        double actual = player.getAttributeValue(attribute);
        helper.assertTrue(Math.abs(actual - expected) < AMOUNT_TOLERANCE,
                attribute.getRegisteredName() + " was " + actual + ", expected " + expected);
    }
}
