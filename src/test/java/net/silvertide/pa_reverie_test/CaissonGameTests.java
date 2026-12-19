package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CaissonGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos POOL_CENTER = new BlockPos(4, 5, 4);
    private static final int POOL_RADIUS = 3;
    private static final int TICKS_INTO_THE_CAST = 10;

    private CaissonGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theCastKeepsGoingOnceItsOwnBubbleHasDriedThePlayer(GameTestHelper helper) {
        for (BlockPos water : BlockPos.betweenClosed(POOL_CENTER.offset(-POOL_RADIUS, -POOL_RADIUS, -POOL_RADIUS),
                POOL_CENTER.offset(POOL_RADIUS, POOL_RADIUS, POOL_RADIUS))) {
            helper.setBlock(water, Blocks.WATER);
        }
        ServerPlayer player = connectedPlayer(helper, "caisson-test");
        BlockPos absoluteCenter = helper.absolutePos(POOL_CENTER);
        player.moveTo(absoluteCenter.getX() + 0.5, absoluteCenter.getY(), absoluteCenter.getZ() + 0.5);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.CAISSON.get(), 1);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.baseTick();
            AbilityAPI.use(player, ReverieAbilities.CAISSON.get());
            for (int tick = 0; tick < TICKS_INTO_THE_CAST; tick++) {
                player.baseTick();
                AbilityAPI.serverTick(player);
            }
            helper.assertBlockPresent(ReverieBlocks.DRY_AIR.get(), POOL_CENTER);
            helper.assertTrue(AbilityAPI.getActiveUse(player).isPresent(),
                    "the cast cancelled itself once the bubble dried the player");
            logOut(helper, player);
        }).thenSucceed();
    }
}
