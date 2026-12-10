package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAuras;
import net.silvertide.player_abilities.api.aura.AuraAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RainDanceGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final int TOP_LEVEL = 3;
    private static final int TICKS_RUN = 400;
    private static final BlockPos FARMLAND_POS = new BlockPos(2, 1, 3);
    private static final BlockPos WHEAT_POS = FARMLAND_POS.above();
    private static final BlockPos FARMLAND_UNDER_PLAYER_POS = new BlockPos(2, 1, 2);
    private static final BlockPos TORCHFLOWER_FARMLAND_POS = new BlockPos(3, 1, 3);
    private static final BlockPos TORCHFLOWER_CROP_POS = TORCHFLOWER_FARMLAND_POS.above();
    private static final double FARMLAND_TOP_HEIGHT = 0.9375;

    private RainDanceGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void rainFollowingThePlayerWetsFarmlandAndGrowsCrops(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "rain-dance-test");
        player.setPos(helper.absoluteVec(new Vec3(2.5, 2, 2.5)));
        helper.setBlock(FARMLAND_POS, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        helper.setBlock(WHEAT_POS, Blocks.WHEAT.defaultBlockState());
        helper.assertTrue(AuraAPI.start(player, ReverieAuras.RAIN_DANCE.get(), TICKS_RUN + 1, TOP_LEVEL),
                "aura did not start");
        for (int tick = 0; tick < TICKS_RUN; tick++) {
            AuraAPI.serverTick(player);
        }
        helper.assertTrue(helper.getBlockState(FARMLAND_POS).getValue(FarmBlock.MOISTURE) == 7, "farmland stayed dry");
        helper.assertTrue(helper.getBlockState(WHEAT_POS).getValue(CropBlock.AGE) > 0, "wheat did not grow");
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void cropsGrowWhileStandingOnFarmlandAndTorchflowersBloom(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "rain-dance-test");
        helper.setBlock(FARMLAND_UNDER_PLAYER_POS, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(FARMLAND_POS, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(WHEAT_POS, Blocks.WHEAT.defaultBlockState());
        helper.setBlock(TORCHFLOWER_FARMLAND_POS, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(TORCHFLOWER_CROP_POS, Blocks.TORCHFLOWER_CROP.defaultBlockState());
        player.setPos(helper.absoluteVec(new Vec3(2.5, FARMLAND_UNDER_PLAYER_POS.getY() + FARMLAND_TOP_HEIGHT, 2.5)));
        helper.assertTrue(AuraAPI.start(player, ReverieAuras.RAIN_DANCE.get(), TICKS_RUN + 1, TOP_LEVEL),
                "aura did not start");
        for (int tick = 0; tick < TICKS_RUN; tick++) {
            AuraAPI.serverTick(player);
        }
        helper.assertTrue(helper.getBlockState(WHEAT_POS).getValue(CropBlock.AGE) > 0,
                "wheat beside a player standing on farmland did not grow");
        helper.assertBlockPresent(Blocks.TORCHFLOWER, TORCHFLOWER_CROP_POS);
        logOut(helper, player);
        helper.succeed();
    }
}
