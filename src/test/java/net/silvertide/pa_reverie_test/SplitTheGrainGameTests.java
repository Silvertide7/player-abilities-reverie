package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.MomentumEchoAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.TimberJob;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.Set;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.MAX_STACKS;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.playerWithMomentumHolding;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SplitTheGrainGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final int TRUNK_HEIGHT = 6;
    private static final int TRUNK_X = 2;
    private static final int TRUNK_Z = 2;

    private SplitTheGrainGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void onlyTheChopThatFillsTheMeterEchoes(GameTestHelper helper) {
        ServerPlayer player = playerWithSplitTheGrain(helper, 2);
        AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS - 2);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            buildTrunk(helper);
            chopTrunkBase(helper, player);
            assertExactlyLowestLogsGone(helper, 1);
            buildTrunk(helper);
        }).thenIdle(1).thenExecute(() -> {
            chopTrunkBase(helper, player);
            assertExactlyLowestLogsGone(helper, 2);
            helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 3, "axe damage after one plain and one echoing chop");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelThreeEchoesAtLeastTwoAndDeliversThem(GameTestHelper helper) {
        ServerPlayer player = playerWithSplitTheGrain(helper, 3);
        AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            buildTrunk(helper);
            chopTrunkBase(helper, player);
            assertAtLeastLowestLogsGone(helper, 3);
            int echoedLogs = countLowestLogsGone(helper) - 1;
            helper.assertValueEqual(player.getInventory().countItem(Items.OAK_LOG), echoedLogs, "delivered logs, echoes only");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void axeWithTwoDurabilityLeftDoesNotEcho(GameTestHelper helper) {
        assertEchoesWithDurabilityLeft(helper, 2, 0);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void axeWithThreeDurabilityLeftEchoesOnceAndSurvives(GameTestHelper helper) {
        assertEchoesWithDurabilityLeft(helper, 3, 1);
    }

    private static void assertEchoesWithDurabilityLeft(GameTestHelper helper, int durabilityLeft, int expectedEchoes) {
        ServerPlayer player = playerWithSplitTheGrain(helper, 3);
        ItemStack axe = player.getMainHandItem();
        axe.setDamageValue(axe.getMaxDamage() - durabilityLeft);
        AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            buildTrunk(helper);
            chopTrunkBase(helper, player);
            assertExactlyLowestLogsGone(helper, 1 + expectedEchoes);
            helper.assertTrue(player.getMainHandItem() == axe, "axe broke");
            helper.assertValueEqual(axe.getMaxDamage() - axe.getDamageValue(), 1, "durability left on the axe");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void noEchoWhileFellingOrToggledOffOrWithoutMomentum(GameTestHelper helper) {
        ServerPlayer player = playerWithSplitTheGrain(helper, 2);
        AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            buildTrunk(helper);
            TimberJob job = new TimberJob(player, Set.of(helper.absolutePos(trunkLog(1))), Blocks.OAK_LOG,
                    TimberJob.PROCESS_INTERVAL_TICKS, false);
            job.processWave();
            assertExactlyLowestLogsGone(helper, 1);
            AbilityAPI.setPassiveEnabled(player, splitTheGrain(), false);
            buildTrunk(helper);
            chopTrunkBase(helper, player);
            assertExactlyLowestLogsGone(helper, 1);
            AbilityAPI.setPassiveEnabled(player, splitTheGrain(), true);
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, ReverieAbilities.FELLERS_MOMENTUM.get());
        }).thenIdle(1).thenExecute(() -> {
            buildTrunk(helper);
            chopTrunkBase(helper, player);
            assertExactlyLowestLogsGone(helper, 1);
            logOut(helper, player);
        }).thenSucceed();
    }

    private static MomentumEchoAbility splitTheGrain() {
        return ReverieAbilities.SPLIT_THE_GRAIN.get();
    }

    private static ServerPlayer playerWithSplitTheGrain(GameTestHelper helper, int level) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, splitTheGrain(), level);
        return player;
    }

    private static BlockPos trunkLog(int height) {
        return new BlockPos(TRUNK_X, height, TRUNK_Z);
    }

    private static void buildTrunk(GameTestHelper helper) {
        for (int height = 1; height <= TRUNK_HEIGHT; height++) {
            helper.setBlock(trunkLog(height), Blocks.OAK_LOG);
        }
    }

    private static void chopTrunkBase(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(trunkLog(1))), "trunk base was not broken");
    }

    private static int countLowestLogsGone(GameTestHelper helper) {
        int height = 1;
        while (height <= TRUNK_HEIGHT && helper.getBlockState(trunkLog(height)).isAir()) {
            height++;
        }
        return height - 1;
    }

    private static void assertExactlyLowestLogsGone(GameTestHelper helper, int logsGone) {
        assertAtLeastLowestLogsGone(helper, logsGone);
        helper.assertBlockPresent(Blocks.OAK_LOG, trunkLog(logsGone + 1));
    }

    private static void assertAtLeastLowestLogsGone(GameTestHelper helper, int logsGone) {
        for (int height = 1; height <= logsGone; height++) {
            helper.assertBlockPresent(Blocks.AIR, trunkLog(height));
        }
        helper.assertBlockPresent(Blocks.OAK_LOG, trunkLog(TRUNK_HEIGHT));
    }
}
