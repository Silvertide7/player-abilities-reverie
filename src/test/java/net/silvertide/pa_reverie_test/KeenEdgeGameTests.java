package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.MAX_STACKS;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.playerWithMomentumHolding;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KeenEdgeGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos LOG_POS = new BlockPos(1, 1, 1);
    private static final int CHOPS = 200;
    private static final int FEWEST_SPARED_AT_LEVEL_2 = 50;
    private static final int MOST_SPARED_AT_LEVEL_2 = 110;
    private static final int FEWEST_SPARED_AT_LEVEL_1 = 20;
    private static final int MOST_SPARED_AT_LEVEL_1 = 60;
    private static final double KEEN_EDGE_CHANCE_FILLING_LEVEL_2_TO_CERTAIN = 0.6;

    private KeenEdgeGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelTwoSparesAboutFortyPercentAtFullMomentum(GameTestHelper helper) {
        assertSparedChopsWithin(helper, 2, MAX_STACKS, FEWEST_SPARED_AT_LEVEL_2, MOST_SPARED_AT_LEVEL_2);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelOneSparesAboutTwentyPercentAtFullMomentum(GameTestHelper helper) {
        assertSparedChopsWithin(helper, 1, MAX_STACKS, FEWEST_SPARED_AT_LEVEL_1, MOST_SPARED_AT_LEVEL_1);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void keenEdgeChanceAddsToLevelTwoUntilEveryChopIsSpared(GameTestHelper helper) {
        assertSparedChopsWithin(helper, 2, MAX_STACKS, KEEN_EDGE_CHANCE_FILLING_LEVEL_2_TO_CERTAIN, CHOPS, CHOPS);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void nothingSparedBelowFullMomentum(GameTestHelper helper) {
        assertSparedChopsWithin(helper, 2, 0, 0, 0);
    }

    private static void assertSparedChopsWithin(GameTestHelper helper, int level, int momentumStacks,
                                                int fewestSpared, int mostSpared) {
        assertSparedChopsWithin(helper, level, momentumStacks, 0.0, fewestSpared, mostSpared);
    }

    private static void assertSparedChopsWithin(GameTestHelper helper, int level, int momentumStacks,
                                                double keenEdgeChance, int fewestSpared, int mostSpared) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        WoodcuttingAttributeGameTests.setAttribute(player, ReverieAttributes.KEEN_EDGE_CHANCE, keenEdgeChance);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.KEEN_EDGE.get(), level);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int chop = 0; chop < CHOPS; chop++) {
                AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), momentumStacks);
                helper.setBlock(LOG_POS, Blocks.OAK_LOG);
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(LOG_POS)), "log was not broken");
            }
            int sparedChops = CHOPS - player.getMainHandItem().getDamageValue();
            helper.assertTrue(sparedChops >= fewestSpared && sparedChops <= mostSpared,
                    "spared " + sparedChops + " of " + CHOPS + " chops, expected " + fewestSpared + ".." + mostSpared);
            helper.assertValueEqual(player.getStats().getValue(Stats.ITEM_USED.get(Items.IRON_AXE)), CHOPS,
                    "axe uses counted, spared chops included");
            logOut(helper, player);
        }).thenSucceed();
    }
}
