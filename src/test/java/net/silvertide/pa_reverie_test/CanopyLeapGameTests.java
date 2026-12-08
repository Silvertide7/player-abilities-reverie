package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.CanopyLeapAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.TimberJob;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.HashSet;
import java.util.Set;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.MAX_STACKS;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.playerWithMomentumHolding;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CanopyLeapGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final int STARTING_COOLDOWN_TICKS = 200;
    private static final int TICKS_SHAVED_PER_LOG = 20;
    private static final BlockPos HAND_CHOP_POS = new BlockPos(2, 1, 2);

    private CanopyLeapGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void handBrokenLogShavesOneSecondButOtherBlocksDoNot(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.setCooldown(player, canopyLeap(), STARTING_COOLDOWN_TICKS);
        handBreak(helper, player, Blocks.OAK_LOG);
        assertRemainingCooldown(helper, player, STARTING_COOLDOWN_TICKS - TICKS_SHAVED_PER_LOG);
        handBreak(helper, player, Blocks.STONE);
        assertRemainingCooldown(helper, player, STARTING_COOLDOWN_TICKS - TICKS_SHAVED_PER_LOG);
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fellingBlowWaveShavesNothing(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.setCooldown(player, canopyLeap(), STARTING_COOLDOWN_TICKS);
        Set<BlockPos> trunk = new HashSet<>();
        for (int height = 1; height <= 4; height++) {
            BlockPos relativeLog = new BlockPos(4, height, 4);
            helper.setBlock(relativeLog, Blocks.OAK_LOG);
            trunk.add(helper.absolutePos(relativeLog));
        }
        new TimberJob(player, trunk, Blocks.OAK_LOG, TimberJob.PROCESS_INTERVAL_TICKS, false).processWave();
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 4, 4));
        assertRemainingCooldown(helper, player, STARTING_COOLDOWN_TICKS);
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void splitTheGrainEchoesShaveNothingBeyondTheHandChop(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.SPLIT_THE_GRAIN.get(), 3);
        AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS);
        AbilityAPI.setCooldown(player, canopyLeap(), STARTING_COOLDOWN_TICKS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int height = 1; height <= 6; height++) {
                helper.setBlock(new BlockPos(2, height, 2), Blocks.OAK_LOG);
            }
            helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(HAND_CHOP_POS)), "trunk base was not broken");
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 2, 2));
            assertRemainingCooldown(helper, player, STARTING_COOLDOWN_TICKS - TICKS_SHAVED_PER_LOG);
            logOut(helper, player);
        }).thenSucceed();
    }

    private static CanopyLeapAbility canopyLeap() {
        return ReverieAbilities.CANOPY_LEAP.get();
    }

    private static void handBreak(GameTestHelper helper, ServerPlayer player, Block block) {
        helper.setBlock(HAND_CHOP_POS, block);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(HAND_CHOP_POS)), "block was not broken");
    }

    private static void assertRemainingCooldown(GameTestHelper helper, ServerPlayer player, int expectedTicks) {
        int remainingTicks = AbilityAPI.getCooldown(player, canopyLeap()).orElseThrow().remainingTicks();
        helper.assertValueEqual(remainingTicks, expectedTicks, "Canopy Leap cooldown ticks remaining");
    }
}
