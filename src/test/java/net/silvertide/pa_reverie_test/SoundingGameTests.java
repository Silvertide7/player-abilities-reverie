package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.SoundingAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoundingGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos STANDING_POS = new BlockPos(4, 1, 1);
    private static final BlockPos GLINT_POS = new BlockPos(4, 2, 3);
    private static final double CERTAIN_RANGE = 8;
    private static final double OUTER_RANGE = 16;
    private static final double CERTAIN_TO_SHOW_IN_THE_OUTER_BAND = 1.0;
    private static final ResourceLocation TEST_GLINT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "sounding_test_glint");

    private SoundingGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void soundingRingsYourGlintSpendsItAndGoesOnCooldown(GameTestHelper helper) {
        ServerPlayer player = sounderFacingAnOre(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.assertTrue(ReverieAbilities.GLINT.get().tryCreate(player, helper.absolutePos(GLINT_POS), 200,
                    TEST_GLINT_SOURCE), "test glint was not lit");
            AbilityAPI.use(player, sounding());
            helper.assertTrue(ReverieAbilities.GLINT.get().litOrePositions(player).isEmpty(),
                    "the glint was not spent");
            helper.assertBlockPresent(Blocks.IRON_ORE, GLINT_POS);
            helper.assertTrue(AbilityAPI.getCooldown(player, sounding()).isPresent(), "sounding spent no charge");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void soundingRefusesAnOreThatIsNotYourGlint(GameTestHelper helper) {
        ServerPlayer player = sounderFacingAnOre(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.use(player, sounding());
            helper.assertFalse(AbilityAPI.getCooldown(player, sounding()).isPresent(),
                    "sounding fired without a glint");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void theRingRevealsSameKindOreByRangeAndSkipsPlacedAndOtherOre(GameTestHelper helper) {
        BlockPos origin = new BlockPos(2, 2, 2);
        BlockPos close = origin.east(4);
        BlockPos inTheOuterBand = origin.east(12);
        BlockPos pastTheOuterRange = origin.east(20);
        BlockPos deepslateKind = origin.above(3);
        BlockPos placed = origin.south(5);
        BlockPos otherKind = origin.south(3);
        for (BlockPos ore : List.of(origin, close, inTheOuterBand, pastTheOuterRange, placed)) {
            helper.setBlock(ore, Blocks.IRON_ORE);
        }
        helper.setBlock(deepslateKind, Blocks.DEEPSLATE_IRON_ORE);
        helper.setBlock(otherKind, Blocks.GOLD_ORE);
        PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placed), null);
        List<BlockPos> revealed = SoundingAbility.oresTheRingReveals(helper.getLevel(), helper.absolutePos(origin),
                Blocks.IRON_ORE.defaultBlockState(), CERTAIN_RANGE, OUTER_RANGE, CERTAIN_TO_SHOW_IN_THE_OUTER_BAND,
                helper.getLevel().getRandom());
        helper.assertTrue(revealed.contains(helper.absolutePos(close)), "close ore was not revealed");
        helper.assertTrue(revealed.contains(helper.absolutePos(inTheOuterBand)), "outer band ore was not revealed");
        helper.assertTrue(revealed.contains(helper.absolutePos(deepslateKind)), "deepslate iron was not revealed");
        helper.assertFalse(revealed.contains(helper.absolutePos(pastTheOuterRange)), "ore past the edge was revealed");
        helper.assertFalse(revealed.contains(helper.absolutePos(placed)), "placed ore was revealed");
        helper.assertFalse(revealed.contains(helper.absolutePos(otherKind)), "gold was revealed by iron");
        helper.assertFalse(revealed.contains(helper.absolutePos(origin)), "the rung glint itself was revealed");
        helper.succeed();
    }

    private static ServerPlayer sounderFacingAnOre(GameTestHelper helper) {
        for (int x = 0; x <= 8; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = 0; z <= 6; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        for (BlockPos air : List.of(STANDING_POS, STANDING_POS.above(), STANDING_POS.south(),
                STANDING_POS.south().above())) {
            helper.setBlock(air, Blocks.AIR);
        }
        helper.setBlock(GLINT_POS, Blocks.IRON_ORE);
        ServerPlayer player = connectedPlayer(helper, "sounding-test");
        BlockPos absoluteStandingPos = helper.absolutePos(STANDING_POS);
        player.moveTo(absoluteStandingPos.getX() + 0.5, absoluteStandingPos.getY(), absoluteStandingPos.getZ() + 0.5,
                0.0f, 0.0f);
        player.setYHeadRot(0.0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GLINT.get(), 1);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, sounding(), 1);
        return player;
    }

    private static SoundingAbility sounding() {
        return ReverieAbilities.SOUNDING.get();
    }
}
