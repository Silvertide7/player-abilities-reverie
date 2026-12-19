package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HeartOfTheVeinGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos GLINT_POS = new BlockPos(4, 2, 3);
    private static final BlockPos FEEDING_POS = new BlockPos(4, 2, 5);
    private static final BlockPos TOO_FAR_TO_FEED_POS = new BlockPos(4, 2, 12);
    private static final int GLINT_LIFETIME_TICKS = 200;
    private static final int ORES_FED_PER_TIER_AT_LEVEL_1 = 3;
    private static final ResourceLocation TEST_GLINT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "heart_test_glint");

    private HeartOfTheVeinGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void miningTheSameKindNearbyChargesATierAndOnlyTheAttributeAddsLifeAtLevelOne(
            GameTestHelper helper) {
        ServerPlayer player = minerWithHeartOfTheVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            lightTestGlint(helper, player, GlintAbility.FIRST_TIER);
            mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            helper.assertTrue(litGlint(player).ticksLeft() <= GLINT_LIFETIME_TICKS, "level 1 feeding added life");
            player.getAttribute(ReverieAttributes.HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE).setBaseValue(1.0);
            int ticksLeftBeforeFeeding = litGlint(player).ticksLeft();
            mine(helper, player, FEEDING_POS, Blocks.DEEPSLATE_IRON_ORE);
            helper.assertTrue(litGlint(player).tier() == GlintAbility.FIRST_TIER, "the glint charged too early");
            helper.assertTrue(litGlint(player).ticksLeft() > ticksLeftBeforeFeeding,
                    "the seconds-per-ore attribute added no life");
            mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            helper.assertTrue(litGlint(player).tier() == GlintAbility.FIRST_TIER + 1,
                    "three fed ores did not charge a tier");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void otherOresAndFarOresDoNotFeedTheGlint(GameTestHelper helper) {
        ServerPlayer player = minerWithHeartOfTheVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            lightTestGlint(helper, player, GlintAbility.FIRST_TIER);
            int ticksLeftBeforeMining = litGlint(player).ticksLeft();
            for (int mined = 0; mined < ORES_FED_PER_TIER_AT_LEVEL_1; mined++) {
                mine(helper, player, FEEDING_POS, Blocks.GOLD_ORE);
                mine(helper, player, TOO_FAR_TO_FEED_POS, Blocks.IRON_ORE);
            }
            helper.assertTrue(litGlint(player).tier() == GlintAbility.FIRST_TIER, "unrelated ore charged the glint");
            helper.assertTrue(litGlint(player).ticksLeft() <= ticksLeftBeforeMining, "unrelated ore added life");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelOneChargesNoHigherThanTierThree(GameTestHelper helper) {
        ServerPlayer player = minerWithHeartOfTheVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            lightTestGlint(helper, player, 3);
            for (int fed = 0; fed < ORES_FED_PER_TIER_AT_LEVEL_1; fed++) {
                mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            }
            helper.assertTrue(litGlint(player).tier() == 3, "level 1 charged past tier 3");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void creativeBreaksDoNotFeedTheGlint(GameTestHelper helper) {
        ServerPlayer player = minerWithHeartOfTheVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            lightTestGlint(helper, player, GlintAbility.FIRST_TIER);
            player.setGameMode(GameType.CREATIVE);
            for (int mined = 0; mined < ORES_FED_PER_TIER_AT_LEVEL_1; mined++) {
                mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            }
            helper.assertTrue(litGlint(player).tier() == GlintAbility.FIRST_TIER, "creative breaks charged the glint");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aNewGlintStartsWithNoFedOres(GameTestHelper helper) {
        ServerPlayer player = minerWithHeartOfTheVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            lightTestGlint(helper, player, GlintAbility.FIRST_TIER);
            for (int fed = 0; fed < ORES_FED_PER_TIER_AT_LEVEL_1 - 1; fed++) {
                mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            }
            helper.assertTrue(ReverieAbilities.GLINT.get().end(player, helper.absolutePos(GLINT_POS)),
                    "the fed glint could not be ended");
            lightTestGlint(helper, player, GlintAbility.FIRST_TIER);
            mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            helper.assertTrue(litGlint(player).tier() == GlintAbility.FIRST_TIER,
                    "fed ores carried over from an ended glint");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelTwoFeedingAFlareCannotReachTheFabledTier(GameTestHelper helper) {
        ServerPlayer player = minerWithHeartOfTheVein(helper);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.HEART_OF_THE_VEIN.get(), 2);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(GLINT_POS, Blocks.IRON_ORE);
            helper.assertTrue(ReverieAbilities.GLINT.get().tryCreateAtTier(player, helper.absolutePos(GLINT_POS),
                    GLINT_LIFETIME_TICKS, TEST_GLINT_SOURCE, 3, true), "test flare was not lit");
            for (int fed = 0; fed < ORES_FED_PER_TIER_AT_LEVEL_1 * 2; fed++) {
                mine(helper, player, FEEDING_POS, Blocks.IRON_ORE);
            }
            helper.assertTrue(litGlint(player).tierIfStruckNow() <= GlintAbility.HIGHEST_TIER,
                    "level 2 fed a flare into the fabled tier");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static ServerPlayer minerWithHeartOfTheVein(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "heart-test");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GLINT.get(), 1);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.HEART_OF_THE_VEIN.get(), 1);
        return player;
    }

    private static void lightTestGlint(GameTestHelper helper, ServerPlayer player, int tier) {
        helper.setBlock(GLINT_POS, Blocks.IRON_ORE);
        helper.assertTrue(ReverieAbilities.GLINT.get().tryCreateAtTier(player, helper.absolutePos(GLINT_POS),
                GLINT_LIFETIME_TICKS, TEST_GLINT_SOURCE, tier, false), "test glint was not lit");
    }

    private static void mine(GameTestHelper helper, ServerPlayer player, BlockPos pos, Block ore) {
        helper.setBlock(pos, ore);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), "ore was not mined");
    }

    private static GlintAbility.LitGlint litGlint(ServerPlayer player) {
        return ReverieAbilities.GLINT.get().litGlints(player).getFirst();
    }
}
