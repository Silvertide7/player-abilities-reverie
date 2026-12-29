package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.TreeScanner;
import net.silvertide.pa_reverie.support.WoodsongCastData;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoodsongScanGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final int TRUNK_HEIGHT = 4;
    private static final BlockPos SCAN_CENTER = new BlockPos(4, 2, 4);
    private static final int SCAN_RADIUS = 6;
    private static final int TREE_CAP_ABOVE_THIS_GROVE = 10;

    private WoodsongScanGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void floatingLogsPillarsBesideTheTrunkAndBranchesAddNoTrees(GameTestHelper helper) {
        growTree(helper, 2, 2);
        growTree(helper, 7, 7);
        helper.setBlock(new BlockPos(0, 5, 2), Blocks.BIRCH_LOG);
        helper.setBlock(new BlockPos(1, 5, 1), Blocks.CHERRY_LOG);
        helper.setBlock(new BlockPos(4, 0, 4), Blocks.GRASS_BLOCK);
        for (int y = 1; y <= TRUNK_HEIGHT; y++) {
            helper.setBlock(new BlockPos(4, y, 4), Blocks.OAK_LOG);
        }
        WoodsongCastData castData = scanGrove(helper, TREE_CAP_ABOVE_THIS_GROVE);
        helper.assertValueEqual(castData.totalTreesFound(), 2, "trees found");
        castData.forEachFoundTree((logType, treeCount) ->
                helper.assertValueEqual(logType, (Block) Blocks.OAK_LOG, "log type paid out"));
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void songStopsCountingAtTheTreeCap(GameTestHelper helper) {
        growTree(helper, 2, 2);
        growTree(helper, 7, 7);
        helper.assertValueEqual(scanGrove(helper, 1).totalTreesFound(), 1, "trees found with a cap of 1");
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void trunkBuiltEntirelyFromPlacedLogsAddsNoTree(GameTestHelper helper) {
        growTree(helper, 2, 2);
        growTree(helper, 7, 7);
        for (int y = 1; y <= TRUNK_HEIGHT; y++) {
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(new BlockPos(7, y, 7)), null);
        }
        helper.assertValueEqual(scanGrove(helper, TREE_CAP_ABOVE_THIS_GROVE).totalTreesFound(), 1, "trees found");
        helper.succeed();
    }

    private static WoodsongCastData scanGrove(GameTestHelper helper, int maxTrees) {
        WoodsongCastData castData = new WoodsongCastData(maxTrees);
        for (int radius = 1; radius <= SCAN_RADIUS; radius++) {
            TreeScanner.scanShell(helper.getLevel(), helper.absolutePos(SCAN_CENTER), radius, castData);
        }
        return castData;
    }

    private static void growTree(GameTestHelper helper, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = TRUNK_HEIGHT; y <= TRUNK_HEIGHT + 1; y++) {
                    helper.setBlock(new BlockPos(x + dx, y, z + dz), Blocks.OAK_LEAVES);
                }
            }
        }
        helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
        for (int y = 1; y <= TRUNK_HEIGHT; y++) {
            helper.setBlock(new BlockPos(x, y, z), Blocks.OAK_LOG);
        }
    }
}
