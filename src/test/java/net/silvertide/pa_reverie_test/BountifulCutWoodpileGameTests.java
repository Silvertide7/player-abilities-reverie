package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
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
public final class BountifulCutWoodpileGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos LOG_POS = new BlockPos(1, 1, 1);
    private static final int CHOPS = 200;
    private static final int FEWEST_LOGS_WITH_ABOUT_TWENTY_PERCENT_EXTRA = CHOPS + 20;
    private static final int MOST_LOGS_WITH_ABOUT_TWENTY_PERCENT_EXTRA = CHOPS + 65;

    private BountifulCutWoodpileGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fullMeterGathersLogsWithAboutOneInFiveDoubled(GameTestHelper helper) {
        assertLogsGatheredWithin(helper, MAX_STACKS,
                FEWEST_LOGS_WITH_ABOUT_TWENTY_PERCENT_EXTRA, MOST_LOGS_WITH_ABOUT_TWENTY_PERCENT_EXTRA);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void emptyMeterNeitherGathersNorDoubles(GameTestHelper helper) {
        assertLogsGatheredWithin(helper, 0, 0, 0);
    }

    private static void assertLogsGatheredWithin(GameTestHelper helper, int momentumStacks, int fewest, int most) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.NETHERITE_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.BOUNTIFUL_CUT.get(), 1);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.WOODPILE.get(), 1);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int chop = 0; chop < CHOPS; chop++) {
                AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), momentumStacks);
                helper.setBlock(LOG_POS, Blocks.OAK_LOG);
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(LOG_POS)), "log was not broken");
            }
            int gatheredLogs = player.getInventory().countItem(Items.OAK_LOG);
            helper.assertTrue(gatheredLogs >= fewest && gatheredLogs <= most,
                    "gathered " + gatheredLogs + " logs from " + CHOPS + " chops, expected " + fewest + ".." + most);
            logOut(helper, player);
        }).thenSucceed();
    }
}
