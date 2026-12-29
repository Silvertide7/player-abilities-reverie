package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.playerWithMomentumHolding;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlacedBlocksGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos LOG_POS = new BlockPos(2, 1, 1);
    private static final BlockPos PISTON_POS = LOG_POS.west();
    private static final BlockPos LOG_POS_AFTER_PUSH = LOG_POS.east();
    private static final int TICKS_FOR_A_PISTON_TO_FINISH_MOVING = 6;

    private PlacedBlocksGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void placedLogGrantsNoMomentumAndIsForgottenOnceBroken(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        BlockPos logPos = helper.absolutePos(LOG_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(LOG_POS, Blocks.OAK_LOG);
            PlacedBlocks.remember(helper.getLevel(), logPos, null);
            helper.assertTrue(player.gameMode.destroyBlock(logPos), "placed log was not broken");
            helper.assertTrue(momentumStacks(player) == 0, "a placed log granted momentum");
        }).thenIdle(1).thenExecute(() -> {
            helper.assertFalse(PlacedBlocks.isPlaced(helper.getLevel(), logPos), "a broken log is still recorded");
            helper.setBlock(LOG_POS, Blocks.OAK_LOG);
            helper.assertTrue(player.gameMode.destroyBlock(logPos), "natural log was not broken");
            helper.assertTrue(momentumStacks(player) == 1, "a natural log granted no momentum");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void logPlacedWithAnItemIsRecorded(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.OAK_LOG);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.placeAt(player, player.getMainHandItem(), LOG_POS.below(), Direction.UP);
            helper.assertBlockPresent(Blocks.OAK_LOG, LOG_POS);
            helper.assertTrue(PlacedBlocks.isPlaced(helper.getLevel(), helper.absolutePos(LOG_POS)),
                    "a log placed with an item is not recorded");
            helper.assertFalse(PlacedBlocks.isPlacedBySomeoneElse(player, helper.absolutePos(LOG_POS)),
                    "a log the player placed belongs to someone else");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void stickyPistonCarriesThePlacedRecordOutAndBack(GameTestHelper helper) {
        ServerPlayer placer = playerWithMomentumHolding(helper, 1, Items.OAK_LOG);
        BlockPos logPos = helper.absolutePos(LOG_POS);
        BlockPos logPosAfterPush = helper.absolutePos(LOG_POS_AFTER_PUSH);
        helper.startSequence().thenExecute(() -> {
            helper.setBlock(LOG_POS, Blocks.OAK_LOG);
            PlacedBlocks.remember(helper.getLevel(), logPos, placer.getUUID());
            helper.setBlock(PISTON_POS,
                    Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
            helper.setBlock(PISTON_POS.above(), Blocks.REDSTONE_BLOCK);
        }).thenIdle(TICKS_FOR_A_PISTON_TO_FINISH_MOVING).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.OAK_LOG, LOG_POS_AFTER_PUSH);
            helper.assertTrue(PlacedBlocks.isPlaced(helper.getLevel(), logPosAfterPush),
                    "the pushed log is no longer recorded as placed");
            helper.assertFalse(PlacedBlocks.isPlaced(helper.getLevel(), logPos),
                    "the position the log left is still recorded");
            helper.setBlock(PISTON_POS.above(), Blocks.AIR);
        }).thenIdle(TICKS_FOR_A_PISTON_TO_FINISH_MOVING).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.OAK_LOG, LOG_POS);
            helper.assertTrue(PlacedBlocks.isPlaced(helper.getLevel(), logPos),
                    "the pulled log is no longer recorded as placed");
            helper.assertFalse(PlacedBlocks.isPlacedBySomeoneElse(placer, logPos), "the pulled log lost its placer");
            helper.assertFalse(PlacedBlocks.isPlaced(helper.getLevel(), logPosAfterPush),
                    "the position the pulled log left is still recorded");
            logOut(helper, placer);
        }).thenSucceed();
    }

    private static int momentumStacks(ServerPlayer player) {
        return AbilityAPI.getResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get());
    }
}
