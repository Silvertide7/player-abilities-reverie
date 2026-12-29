package net.silvertide.pa_reverie_test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.event.GlintChargedEvent;
import net.silvertide.pa_reverie.event.GlintEndedEvent;
import net.silvertide.pa_reverie.event.GlintFlareFadedEvent;
import net.silvertide.pa_reverie.event.GlintLitEvent;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GlintGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos MINED_ORE_POS = new BlockPos(1, 1, 1);
    private static final BlockPos NEIGHBOR_ORE_POS = new BlockPos(2, 2, 2);
    private static final int MOST_BREAKS_A_TWENTY_PERCENT_CHANCE_COULD_PLAUSIBLY_NEED = 200;
    private static final int LONE_ORE_BREAKS = 60;
    private static final BlockPos SECOND_NEIGHBOR_ORE_POS = new BlockPos(3, 2, 2);
    private static final BlockPos UNLIT_ORE_BESIDE_NEIGHBOR_POS = new BlockPos(2, 2, 3);
    private static final int LEVEL_1_LIFETIME_TICKS = 200;
    private static final int LEVEL_2_LIFETIME_TICKS = 300;
    private static final int LIFETIME_TICKS_CHOSEN_BY_CALLER = 40;
    private static final int EXTRA_COPIES_SET_BY_LISTENER = 3;
    private static final int EXPERIENCE_GIVEN_FOR_THE_DROPS = 25;
    private static final int STRIKES_TO_SEE_FORTUNE = 60;
    private static final int LONG_LIFETIME_TICKS = 400;
    private static final int FLARE_TICKS = 40;
    private static final int FLARE_TIER_BONUS = 2;
    private static final int CHARGES_PAST_THE_FABLED_TIER = 4;
    private static final int FLARE_GRACE_TICKS = 4;
    private static final int ITEMS_IN_AN_OVERSIZED_DROP = 100;
    private static final int EXTRA_TICKS_ADDED = 100;
    private static final int BREAKS_TO_SEE_PITY = 30;
    private static final int EXPERIENCE_PER_TIER = 3;
    private static final int TIER_FIVE_STRIKES_TO_SEE_ITS_FORTUNE = 30;
    private static final int MOST_RAW_IRON_FORTUNE_III_CAN_ROLL = 4;
    private static final int LIFETIME_SECONDS_ADDED_BY_ATTRIBUTE = 5;
    private static final int TICKS_PER_SECOND = 20;
    private static final ResourceLocation TEST_GLINT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "test_glint");

    private GlintGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void loneOreNeverGlints(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            setGlintChance(player, 1);
            for (int breakCount = 0; breakCount < LONE_ORE_BREAKS; breakCount++) {
                mineOreNextToTheVein(helper, player);
                helper.assertTrue(glint().litOrePositions(player).isEmpty(), "a lone ore made a glint");
            }
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void diagonalDeepslateVariantGlintsAndStrikeGivesAtLeastTwo(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        Consumer<GlintStrikeEvent> recordStrike = strikes::add;
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.DEEPSLATE_IRON_ORE);
            int breaksUntilGlint = 0;
            while (glint().litOrePositions(player).isEmpty()) {
                helper.assertTrue(breaksUntilGlint <= MOST_BREAKS_A_TWENTY_PERCENT_CHANCE_COULD_PLAUSIBLY_NEED,
                        "no glint after " + breaksUntilGlint + " breaks");
                mineOreNextToTheVein(helper, player);
                breaksUntilGlint++;
            }
            helper.assertTrue(glint().litOrePositions(player).equals(List.of(helper.absolutePos(NEIGHBOR_ORE_POS))),
                    "the glint is not on the neighbouring ore");
            mineOreNextToTheVein(helper, player);
            helper.assertTrue(glint().litOrePositions(player).size() == 1, "a second glint formed past capacity");

            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(NEIGHBOR_ORE_POS)),
                        "glinting ore was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
            }
            int rawIronDropped = dropsNearTestOres(helper).stream()
                    .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                    .mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(strikes.size() == 1 && isRawIronFromOneIronOreStrikeAtTier(rawIronDropped,
                            strikes.getFirst().getTier()),
                    "strike dropped " + rawIronDropped + " raw iron");
            helper.assertTrue(strikes.size() == 1 && strikes.getFirst().isStruckByHand()
                            && strikes.getFirst().getSameKindOresBrokenWhileLit() == 1,
                    "strike event was not posted once with the breaks made while lit");
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "glint survived its strike");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void createRefusesPlacedOresOtherBlocksPlayersWithoutGlintAndFullCapacity(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos placedOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
            helper.setBlock(MINED_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            PlacedBlocks.remember(helper.getLevel(), placedOrePos, null);
            setGlintChance(player, 1);
            helper.assertFalse(createTestGlint(player, placedOrePos), "a placed ore glinted");
            for (int breakCount = 0; breakCount < LONE_ORE_BREAKS; breakCount++) {
                mineOreNextToTheVein(helper, player);
            }
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "mining beside a placed ore made a glint");

            PlacedBlocks.forget(helper.getLevel(), placedOrePos);
            helper.setBlock(MINED_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, placedOrePos), "a natural ore did not glint");
            helper.assertFalse(createTestGlint(player, helper.absolutePos(MINED_ORE_POS)),
                    "a second glint formed past capacity");

            helper.destroyBlock(NEIGHBOR_ORE_POS);
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.setBlock(SECOND_NEIGHBOR_ORE_POS, Blocks.STONE);
            helper.assertFalse(createTestGlint(player, helper.absolutePos(SECOND_NEIGHBOR_ORE_POS)),
                    "a block outside the glint ores tag glinted");
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
            helper.assertFalse(createTestGlint(player, helper.absolutePos(MINED_ORE_POS)),
                    "an ore glinted for a player without Glint");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = LEVEL_1_LIFETIME_TICKS + 60)
    public static void rolledGlintFadesAfterItsLevelLifetimeAndEndsWhenRevoked(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos orePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            setGlintChance(player, 1);
            mineOreNextToTheVein(helper, player);
            helper.assertTrue(glint().litOrePositions(player).equals(List.of(orePos)), "ore did not glint");
        }).thenIdle(LEVEL_1_LIFETIME_TICKS - 20).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(glint().litOrePositions(player).size() == 1, "glint faded early");
        }).thenIdle(25).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "glint outlived its lifetime");
            helper.assertTrue(createTestGlint(player, orePos), "ore did not glint again");
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "glint survived the ability being revoked");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void createdGlintLastsTheLifetimeItsCallerChose(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos orePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertFalse(glint().tryCreate(player, orePos, 0, TEST_GLINT_SOURCE),
                    "a glint with no lifetime formed");
            player.setHealth(0);
            helper.assertFalse(createTestGlint(player, orePos), "an ore glinted for a dead player");
            player.setHealth(player.getMaxHealth());
            helper.assertTrue(createTestGlint(player, orePos), "ore did not glint");
        }).thenIdle(LIFETIME_TICKS_CHOSEN_BY_CALLER - 10).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(glint().litOrePositions(player).size() == 1, "glint faded early");
        }).thenIdle(15).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(glint().litOrePositions(player).isEmpty(),
                    "glint outlived the lifetime its caller chose");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void strikeListenerSeesTheSourceRelightsBeforeTheRollAndSetsExtraCopies(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos rolledOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        BlockPos relitOrePos = helper.absolutePos(SECOND_NEIGHBOR_ORE_POS);
        List<ResourceLocation> struckSources = new ArrayList<>();
        Consumer<GlintStrikeEvent> relightAndTripleTheRolledGlint = strike -> {
            struckSources.add(strike.getSource());
            if (strike.getPos().equals(rolledOrePos)) {
                helper.assertTrue(createTestGlint(player, relitOrePos), "listener could not light the freed slot");
                strike.setExtraCopiesOfDrops(EXTRA_COPIES_SET_BY_LISTENER);
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(SECOND_NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            setGlintChance(player, 1);
            mineOreNextToTheVein(helper, player);
            helper.assertTrue(glint().litOrePositions(player).equals(List.of(rolledOrePos)),
                    "roll did not light the ore");

            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, relightAndTripleTheRolledGlint);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(rolledOrePos), "rolled glint was not broken");
                int rawIronDropped = dropsNearTestOres(helper).stream()
                        .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                        .mapToInt(drop -> drop.getItem().getCount()).sum();
                int copiesDropped = 1 + EXTRA_COPIES_SET_BY_LISTENER;
                helper.assertTrue(rawIronDropped % copiesDropped == 0
                                && isRawIronFromOneIronOreStrikeAtTier(rawIronDropped / copiesDropped,
                                GlintAbility.HIGHEST_TIER_A_GLINT_SPAWNS_AT),
                        "strike dropped " + rawIronDropped + " raw iron");
                helper.assertTrue(glint().litOrePositions(player).equals(List.of(relitOrePos)),
                        "the glint lit by the listener is not the only one");
                helper.assertTrue(player.gameMode.destroyBlock(relitOrePos), "relit glint was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(relightAndTripleTheRolledGlint);
            }
            helper.assertTrue(struckSources.equals(List.of(GlintAbility.SOURCE_OF_ROLLED_GLINTS, TEST_GLINT_SOURCE)),
                    "strike sources were " + struckSources);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void strikesRollTheirDropsWithAnExtraFortuneLevelAndNeverBelowTheMinimum(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "glint-fortune-test");
        ItemStack fortunePickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, fortunePickaxe);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
        fortunePickaxe.enchant(helper.getLevel().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 2);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            int fewestRawIronFromAStrike = Integer.MAX_VALUE;
            int mostRawIronFromAStrike = 0;
            for (int strike = 0; strike < STRIKES_TO_SEE_FORTUNE; strike++) {
                dropsNearTestOres(helper).forEach(ItemEntity::discard);
                helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
                helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
                int rawIronDropped = dropsNearTestOres(helper).stream()
                        .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                        .mapToInt(drop -> drop.getItem().getCount()).sum();
                fewestRawIronFromAStrike = Math.min(fewestRawIronFromAStrike, rawIronDropped);
                mostRawIronFromAStrike = Math.max(mostRawIronFromAStrike, rawIronDropped);
            }
            helper.assertTrue(fewestRawIronFromAStrike >= 2,
                    "a strike dropped " + fewestRawIronFromAStrike + " raw iron, below the minimum of 2");
            helper.assertTrue(mostRawIronFromAStrike == MOST_RAW_IRON_FORTUNE_III_CAN_ROLL,
                    "no strike with a Fortune II pickaxe rolled a Fortune III result of 4 raw iron");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void glintsChargeToTierFiveAndStrikeHarderForEachTier(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "glint-tier-test");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        Consumer<GlintStrikeEvent> recordStrike = strikes::add;
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
            helper.assertTrue(glint().litGlints(player).getFirst().tier() == GlintAbility.FIRST_TIER,
                    "a glint lit by another ability did not start at tier 1");
            for (int tier = GlintAbility.FIRST_TIER; tier < GlintAbility.HIGHEST_TIER; tier++) {
                helper.assertTrue(glint().raiseTier(player, litOrePos), "could not raise the glint past tier " + tier);
            }
            helper.assertFalse(glint().raiseTier(player, litOrePos), "the glint rose past the highest tier");
            helper.assertTrue(glint().litGlints(player).getFirst().tier() == GlintAbility.HIGHEST_TIER,
                    "the glint is not at the highest tier");
            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
            }
            helper.assertTrue(strikes.size() == 1 && strikes.getFirst().getTier() == GlintAbility.HIGHEST_TIER,
                    "the strike event did not carry tier 5");
            int extraExperience = strikes.getFirst().getExtraExperience();
            helper.assertTrue(extraExperience == EXPERIENCE_PER_TIER * GlintAbility.HIGHEST_TIER,
                    "tier 5 strike gave " + extraExperience + " extra experience");

            int mostRawIronFromATierFiveStrike = 0;
            for (int strike = 0; strike < TIER_FIVE_STRIKES_TO_SEE_ITS_FORTUNE; strike++) {
                dropsNearTestOres(helper).forEach(ItemEntity::discard);
                helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
                helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
                for (int tier = GlintAbility.FIRST_TIER; tier < GlintAbility.HIGHEST_TIER; tier++) {
                    glint().raiseTier(player, litOrePos);
                }
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
                mostRawIronFromATierFiveStrike = Math.max(mostRawIronFromATierFiveStrike,
                        dropsNearTestOres(helper).stream()
                                .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                                .mapToInt(drop -> drop.getItem().getCount()).sum());
            }
            helper.assertTrue(mostRawIronFromATierFiveStrike > MOST_RAW_IRON_FORTUNE_III_CAN_ROLL,
                    "tier 5 strikes never beat a Fortune III roll; most was " + mostRawIronFromATierFiveStrike);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void chargingPostsAnEventPerTierAndTheEndedEventCarriesTheTier(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<Integer> chargedTiers = new ArrayList<>();
        List<Integer> endedTiers = new ArrayList<>();
        Consumer<GlintChargedEvent> recordCharge = charged -> {
            if (charged.getPlayer() == player) {
                chargedTiers.add(charged.getTier());
            }
        };
        Consumer<GlintEndedEvent> recordEnd = ended -> {
            if (ended.getPlayer() == player) {
                endedTiers.add(ended.getTier());
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
            NeoForge.EVENT_BUS.addListener(GlintChargedEvent.class, recordCharge);
            NeoForge.EVENT_BUS.addListener(GlintEndedEvent.class, recordEnd);
            try {
                glint().raiseTier(player, litOrePos);
                glint().raiseTier(player, litOrePos);
                helper.assertTrue(glint().end(player, litOrePos), "the charged glint could not be ended");
                helper.assertFalse(glint().raiseTier(player, litOrePos), "an ended glint was charged");
                helper.assertFalse(glint().raiseTier(player, helper.absolutePos(MINED_ORE_POS)),
                        "an ore that was never lit was charged");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordCharge);
                NeoForge.EVENT_BUS.unregister(recordEnd);
            }
            helper.assertTrue(chargedTiers.equals(List.of(2, 3)), "charged events carried tiers " + chargedTiers);
            helper.assertTrue(endedTiers.equals(List.of(3)), "ended events carried tiers " + endedTiers);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void flareStruckInTimePaysTwoTiersHigher(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        Consumer<GlintStrikeEvent> recordStrike = strike -> {
            if (strike.getPlayer() == player) {
                strikes.add(strike);
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createLongLivedTestGlint(player, litOrePos), "test glint was not lit");
            helper.assertTrue(glint().litGlints(player).getFirst().flareTicksLeft() == 0,
                    "a glint flared with no flare chance");
            helper.assertTrue(glint().end(player, litOrePos), "the plain glint could not be ended");

            player.getAttribute(ReverieAttributes.GLINT_FLARE_CHANCE).setBaseValue(1.0);
            helper.assertTrue(createLongLivedTestGlint(player, litOrePos), "flare was not lit");
            helper.assertTrue(glint().litGlints(player).getFirst().flareTicksLeft() > 0,
                    "a certain flare did not flare");
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "flare was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
            }
            helper.assertTrue(strikes.size() == 1 && strikes.getFirst().isStruckWhileFlaring()
                            && strikes.getFirst().getTier() == GlintAbility.FIRST_TIER + FLARE_TIER_BONUS,
                    "a flare struck in time was not paid two tiers higher");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void chargingAFlareWhileItFlaresReachesTheFabledTier(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        Consumer<GlintStrikeEvent> recordStrike = strike -> {
            if (strike.getPlayer() == player) {
                strikes.add(strike);
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            player.getAttribute(ReverieAttributes.GLINT_FLARE_CHANCE).setBaseValue(1.0);
            helper.assertTrue(createLongLivedTestGlint(player, litOrePos), "flare was not lit");
            List<Integer> tiersIfStruck = new ArrayList<>();
            tiersIfStruck.add(glint().litGlints(player).getFirst().tierIfStruckNow());
            for (int charge = 0; charge < CHARGES_PAST_THE_FABLED_TIER; charge++) {
                glint().raiseTier(player, litOrePos);
                tiersIfStruck.add(glint().litGlints(player).getFirst().tierIfStruckNow());
            }
            helper.assertTrue(tiersIfStruck.equals(List.of(3, 4, 5, 6, 6)),
                    "a flare charged while flaring would have paid tiers " + tiersIfStruck);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "fabled flare was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
            }
            helper.assertTrue(strikes.size() == 1 && strikes.getFirst().getTier() == GlintAbility.FABLED_TIER,
                    "the fabled flare was not paid at tier 6");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aTierFiveFlareChargedWhileItFlaresReachesTheFabledTier(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(glint().tryCreateAtTier(player, litOrePos, LONG_LIFETIME_TICKS, TEST_GLINT_SOURCE,
                    GlintAbility.HIGHEST_TIER, true), "tier 5 flare was not lit");
            helper.assertTrue(glint().litGlints(player).getFirst().tierIfStruckNow() == GlintAbility.HIGHEST_TIER,
                    "an uncharged tier 5 flare went past tier 5");
            helper.assertTrue(glint().raiseTier(player, litOrePos), "a tier 5 flare could not be charged");
            helper.assertTrue(glint().litGlints(player).getFirst().tierIfStruckNow() == GlintAbility.FABLED_TIER,
                    "a charged tier 5 flare did not reach the fabled tier");
            helper.assertFalse(glint().raiseTier(player, litOrePos), "a fabled flare was charged again");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void flareSettlesIntoItsOwnTierAndPostsAFadedEvent(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<Integer> fadedTiers = new ArrayList<>();
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        Consumer<GlintFlareFadedEvent> recordFade = faded -> {
            if (faded.getPlayer() == player) {
                fadedTiers.add(faded.getTier());
            }
        };
        Consumer<GlintStrikeEvent> recordStrike = strike -> {
            if (strike.getPlayer() == player) {
                strikes.add(strike);
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            player.getAttribute(ReverieAttributes.GLINT_FLARE_CHANCE).setBaseValue(1.0);
            NeoForge.EVENT_BUS.addListener(GlintFlareFadedEvent.class, recordFade);
            helper.assertTrue(createLongLivedTestGlint(player, litOrePos), "flare was not lit");
        }).thenIdle(FLARE_TICKS + FLARE_GRACE_TICKS + 2).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            NeoForge.EVENT_BUS.unregister(recordFade);
            helper.assertTrue(fadedTiers.equals(List.of(GlintAbility.FIRST_TIER)),
                    "flare faded events carried tiers " + fadedTiers);
            helper.assertTrue(glint().litGlints(player).getFirst().flareTicksLeft() == 0, "the flare never settled");
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "settled flare was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
            }
            helper.assertTrue(strikes.size() == 1 && !strikes.getFirst().isStruckWhileFlaring()
                            && strikes.getFirst().getTier() == GlintAbility.FIRST_TIER,
                    "a settled flare was not paid at its own tier");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void chargingAfterTheFlareSettlesCannotReachTheFabledTier(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            player.getAttribute(ReverieAttributes.GLINT_FLARE_CHANCE).setBaseValue(1.0);
            helper.assertTrue(createLongLivedTestGlint(player, litOrePos), "flare was not lit");
        }).thenIdle(FLARE_TICKS + FLARE_GRACE_TICKS + 2).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            for (int charge = 0; charge < CHARGES_PAST_THE_FABLED_TIER; charge++) {
                glint().raiseTier(player, litOrePos);
            }
            int tierIfStruck = glint().litGlints(player).getFirst().tierIfStruckNow();
            helper.assertTrue(tierIfStruck == GlintAbility.HIGHEST_TIER,
                    "a glint charged after its flare would pay tier " + tierIfStruck);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void anotherPlayerBreakingYourGlintEndsItWithoutAStrike(GameTestHelper helper) {
        ServerPlayer owner = minerWithGlint(helper);
        ServerPlayer otherPlayer = connectedPlayer(helper, "glint-other-player-test");
        otherPlayer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        List<GlintEndedEvent> endings = new ArrayList<>();
        Consumer<GlintStrikeEvent> recordStrike = strikes::add;
        Consumer<GlintEndedEvent> recordEnd = ended -> {
            if (ended.getPlayer() == owner) {
                endings.add(ended);
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(owner, litOrePos), "test glint was not lit");
            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            NeoForge.EVENT_BUS.addListener(GlintEndedEvent.class, recordEnd);
            try {
                helper.assertTrue(otherPlayer.gameMode.destroyBlock(litOrePos), "the other player could not break it");
                glint().endGlintsThatExpiredOrLostTheirOre(owner);
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
                NeoForge.EVENT_BUS.unregister(recordEnd);
            }
            int rawIronDropped = dropsNearTestOres(helper).stream()
                    .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                    .mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(strikes.isEmpty(), "another player's break struck the glint");
            helper.assertTrue(endings.size() == 1, "the owner's glint did not end once");
            helper.assertTrue(rawIronDropped == 1, "the other player got " + rawIronDropped + " raw iron");
            logOut(helper, owner);
            logOut(helper, otherPlayer);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void oversizedStrikeDropsAreSplitIntoFullStacksAndLoggingOutEndsGlints(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintEndedEvent> endings = new ArrayList<>();
        Consumer<GlintStrikeEvent> dropAHundredCobblestone = strike -> {
            if (strike.getPlayer() == player) {
                strike.getDrops().clear();
                strike.getDrops().add(new ItemStack(Items.COBBLESTONE, ITEMS_IN_AN_OVERSIZED_DROP));
            }
        };
        Consumer<GlintEndedEvent> recordEnd = ended -> {
            if (ended.getPlayer() == player) {
                endings.add(ended);
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, dropAHundredCobblestone);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(dropAHundredCobblestone);
            }
            List<ItemEntity> cobblestoneDrops = dropsNearTestOres(helper).stream()
                    .filter(drop -> drop.getItem().is(Items.COBBLESTONE)).toList();
            int cobblestoneDropped = cobblestoneDrops.stream().mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(cobblestoneDropped == ITEMS_IN_AN_OVERSIZED_DROP
                            && cobblestoneDrops.stream().allMatch(drop -> drop.getItem().getCount() <= 64),
                    "an oversized drop gave " + cobblestoneDropped + " cobblestone in " + cobblestoneDrops.size()
                            + " stacks");

            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "second test glint was not lit");
            NeoForge.EVENT_BUS.addListener(GlintEndedEvent.class, recordEnd);
            try {
                logOut(helper, player);
            } finally {
                NeoForge.EVENT_BUS.unregister(recordEnd);
            }
            helper.assertTrue(endings.size() == 1, "logging out ended " + endings.size() + " glints");
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void endedEventsSayWhyTheGlintEnded(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintEndedEvent.Reason> reasons = new ArrayList<>();
        Consumer<GlintEndedEvent> recordReason = ended -> {
            if (ended.getPlayer() == player) {
                reasons.add(ended.getReason());
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            NeoForge.EVENT_BUS.addListener(GlintEndedEvent.class, recordReason);
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "first glint was not lit");
            glint().end(player, litOrePos);
            helper.assertTrue(createTestGlint(player, litOrePos), "second glint was not lit");
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.STONE);
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "third glint was not lit");
        }).thenIdle(LIFETIME_TICKS_CHOSEN_BY_CALLER + 2).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(createTestGlint(player, litOrePos), "fourth glint was not lit");
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
            helper.assertTrue(createTestGlint(player, litOrePos), "fifth glint was not lit");
            logOut(helper, player);
            NeoForge.EVENT_BUS.unregister(recordReason);
            helper.assertTrue(reasons.equals(List.of(GlintEndedEvent.Reason.ENDED_BY_ABILITY,
                            GlintEndedEvent.Reason.ORE_LOST, GlintEndedEvent.Reason.EXPIRED,
                            GlintEndedEvent.Reason.GLINT_DEACTIVATED, GlintEndedEvent.Reason.PLAYER_LEFT)),
                    "ended reasons were " + reasons);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void abilitiesCanExtendLightTheNextOreAndCreateFlares(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos nearestOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        BlockPos fartherOrePos = helper.absolutePos(SECOND_NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(MINED_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(SECOND_NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            Optional<BlockPos> firstLit = glint().tryLightNearestInVein(player, helper.absolutePos(MINED_ORE_POS),
                    Blocks.IRON_ORE.defaultBlockState(), LIFETIME_TICKS_CHOSEN_BY_CALLER, TEST_GLINT_SOURCE,
                    GlintAbility.FIRST_TIER);
            helper.assertTrue(firstLit.equals(Optional.of(nearestOrePos)), "the nearest ore was not lit");
            helper.assertTrue(glint().tryLightNearestInVein(player, helper.absolutePos(MINED_ORE_POS),
                            Blocks.IRON_ORE.defaultBlockState(), LIFETIME_TICKS_CHOSEN_BY_CALLER, TEST_GLINT_SOURCE,
                            GlintAbility.FIRST_TIER)
                    .isEmpty(), "a second ore lit past capacity");

            int ticksLeftBefore = glint().litGlints(player).getFirst().ticksLeft();
            helper.assertTrue(glint().addTicks(player, nearestOrePos, EXTRA_TICKS_ADDED),
                    "could not add time to the glint");
            helper.assertTrue(glint().litGlints(player).getFirst().ticksLeft() == ticksLeftBefore + EXTRA_TICKS_ADDED,
                    "the added time did not show in ticks left");
            helper.assertFalse(glint().addTicks(player, fartherOrePos, EXTRA_TICKS_ADDED),
                    "time was added to an ore that is not lit");

            glint().end(player, nearestOrePos);
            helper.assertTrue(glint().tryCreateFlare(player, fartherOrePos, LONG_LIFETIME_TICKS, TEST_GLINT_SOURCE),
                    "a flare was not created");
            helper.assertTrue(glint().litGlints(player).getFirst().flareTicksLeft() > 0,
                    "a created flare is not flaring");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void pityGuaranteesTheRollAfterAMiss(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos neighborOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.GLINT_PITY_PER_MISS).setBaseValue(1.0);
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            int missesInARow = 0;
            int mostMissesInARow = 0;
            for (int breakCount = 0; breakCount < BREAKS_TO_SEE_PITY; breakCount++) {
                mineOreNextToTheVein(helper, player);
                if (glint().litOrePositions(player).isEmpty()) {
                    missesInARow++;
                    mostMissesInARow = Math.max(mostMissesInARow, missesInARow);
                } else {
                    missesInARow = 0;
                    glint().end(player, neighborOrePos);
                }
            }
            helper.assertTrue(mostMissesInARow <= 1, "full pity still missed " + mostMissesInARow + " times in a row");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void debugCommandLightsChargesAndClearsTheOreLookedAt(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos orePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            Vec3 standingSpot = Vec3.atCenterOf(orePos).add(0, 0, -2.5);
            player.moveTo(standingSpot.x, standingSpot.y - player.getEyeHeight(), standingSpot.z);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(orePos));
            CommandSourceStack source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            CommandDispatcher<CommandSourceStack> commands = helper.getLevel().getServer().getCommands()
                    .getDispatcher();
            try {
                helper.assertTrue(commands.execute("glint light 3", source) == 1, "glint light failed");
                helper.assertTrue(glint().litGlints(player).getFirst().tier() == 3, "the command did not light tier 3");
                helper.assertTrue(commands.execute("glint charge", source) == 1, "glint charge failed");
                helper.assertTrue(glint().litGlints(player).getFirst().tier() == 4, "the command did not charge");
                helper.assertTrue(commands.execute("glint clear", source) == 1, "glint clear failed");
                helper.assertTrue(glint().litOrePositions(player).isEmpty(), "the command did not clear");
                helper.assertTrue(commands.execute("glint flare", source) == 1, "glint flare failed");
                helper.assertTrue(glint().litGlints(player).getFirst().flareTicksLeft() > 0,
                        "the command did not light a flare");
            } catch (CommandSyntaxException exception) {
                helper.fail("glint command did not parse: " + exception.getMessage());
            }
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void rolledGlintsSpawnNoHigherThanTierThree(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        List<Integer> litTiers = new ArrayList<>();
        Consumer<GlintLitEvent> recordTier = lit -> {
            if (lit.getPlayer() == player) {
                litTiers.add(lit.getTier());
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            setGlintChance(player, 1);
            player.getAttribute(ReverieAttributes.GLINT_TIER_CHANCE).setBaseValue(1.0);
            NeoForge.EVENT_BUS.addListener(GlintLitEvent.class, recordTier);
            try {
                mineOreNextToTheVein(helper, player);
            } finally {
                NeoForge.EVENT_BUS.unregister(recordTier);
            }
            helper.assertTrue(litTiers.equals(List.of(GlintAbility.HIGHEST_TIER_A_GLINT_SPAWNS_AT)),
                    "a certain tier roll lit tiers " + litTiers);
            int litTier = glint().litGlints(player).getFirst().tier();
            helper.assertTrue(litTier == GlintAbility.HIGHEST_TIER_A_GLINT_SPAWNS_AT,
                    "the lit glint is at tier " + litTier);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void silkTouchStrikeGivesTheOreBlockOnceAndNoBonus(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "glint-silk-touch-test");
        ItemStack silkTouchPickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        silkTouchPickaxe.enchant(helper.getLevel().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, silkTouchPickaxe);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            Consumer<GlintStrikeEvent> tryToPayExperienceForNothing =
                    strike -> strike.setExtraExperience(EXPERIENCE_GIVEN_FOR_THE_DROPS);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, tryToPayExperienceForNothing);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(tryToPayExperienceForNothing);
            }
            int ironOreDropped = dropsNearTestOres(helper).stream()
                    .filter(drop -> drop.getItem().is(Items.IRON_ORE))
                    .mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(ironOreDropped == 1 && dropsNearTestOres(helper).size() == 1,
                    "silk touch strike dropped " + ironOreDropped + " iron ore among other drops");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                            new AABB(litOrePos).inflate(4.0)).isEmpty(),
                    "silk touch strike dropped experience");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void dropsAddedByLaterListenersSurviveTheStrikeUncopied(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "glint-later-listener-test");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        Consumer<BlockDropsEvent> addAStickToThisBreak = drops -> {
            if (drops.getPos().equals(litOrePos)) {
                drops.getDrops().add(new ItemEntity(helper.getLevel(),
                        litOrePos.getX(), litOrePos.getY(), litOrePos.getZ(), new ItemStack(Items.STICK)));
            }
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockDropsEvent.class, addAStickToThisBreak);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(addAStickToThisBreak);
            }
            int sticksDropped = dropsNearTestOres(helper).stream()
                    .filter(drop -> drop.getItem().is(Items.STICK))
                    .mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(sticksDropped == 1, "the later listener's stick dropped " + sticksDropped + " times");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void strikeListenerCanExchangeTheDropsForExperience(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos litOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        Consumer<GlintStrikeEvent> exchangeDropsForExperience = strike -> {
            helper.assertTrue(strike.getDrops().stream().anyMatch(stack -> stack.is(Items.RAW_IRON)),
                    "strike drops did not include the raw iron");
            strike.getDrops().clear();
            strike.setExtraExperience(EXPERIENCE_GIVEN_FOR_THE_DROPS);
        };
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(createTestGlint(player, litOrePos), "test glint was not lit");
            dropsNearTestOres(helper).forEach(ItemEntity::discard);
            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, exchangeDropsForExperience);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(litOrePos), "glint was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(exchangeDropsForExperience);
            }
            helper.assertTrue(dropsNearTestOres(helper).isEmpty(), "exchanged drops still dropped");
            int experienceDropped = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                            new AABB(litOrePos).inflate(4.0)).stream()
                    .mapToInt(ExperienceOrb::getValue).sum();
            helper.assertTrue(experienceDropped == EXPERIENCE_GIVEN_FOR_THE_DROPS,
                    "strike dropped " + experienceDropped + " experience");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void strikingByHandRollsForTheNextGlintInTheVeinAndPostsNoEndedEvent(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        List<GlintEndedEvent> endedEvents = new ArrayList<>();
        Consumer<GlintEndedEvent> recordEnded = endedEvents::add;
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(SECOND_NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            setGlintChance(player, 1);
            mineOreNextToTheVein(helper, player);
            NeoForge.EVENT_BUS.addListener(GlintEndedEvent.class, recordEnded);
            try {
                helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(NEIGHBOR_ORE_POS)),
                        "glinting ore was not broken");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordEnded);
            }
            helper.assertTrue(endedEvents.isEmpty(), "a struck glint posted an ended event");
            helper.assertTrue(
                    glint().litOrePositions(player).equals(List.of(helper.absolutePos(SECOND_NEIGHBOR_ORE_POS))),
                    "the strike did not light the next ore of the vein");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void everyGlintThatLightsPostsALitEventWithItsSourceAndLifetime(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos orePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        List<GlintLitEvent> litEvents = new ArrayList<>();
        Consumer<GlintLitEvent> recordLit = litEvents::add;
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            setGlintChance(player, 1);
            player.getAttribute(ReverieAttributes.GLINT_CAPACITY).setBaseValue(1);
            NeoForge.EVENT_BUS.addListener(GlintLitEvent.class, recordLit);
            try {
                mineOreNextToTheVein(helper, player);
                helper.assertFalse(createTestGlint(player, orePos), "an ore that was already lit glinted again");
                helper.assertTrue(litEvents.size() == 1, "expected 1 lit event, got " + litEvents.size());
                GlintLitEvent rolled = litEvents.getFirst();
                helper.assertTrue(rolled.getPlayer() == player && rolled.getPos().equals(orePos)
                                && rolled.getSource().equals(GlintAbility.SOURCE_OF_ROLLED_GLINTS)
                                && rolled.getLifetimeTicks() == LEVEL_1_LIFETIME_TICKS && rolled.getGlintLevel() == 1,
                        "rolled glint's lit event carried the wrong details");

                AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
                AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
                helper.assertTrue(createTestGlint(player, orePos), "ore did not glint");
                GlintLitEvent created = litEvents.getLast();
                helper.assertTrue(litEvents.size() == 2 && created.getSource().equals(TEST_GLINT_SOURCE)
                                && created.getLifetimeTicks() == LIFETIME_TICKS_CHOSEN_BY_CALLER,
                        "created glint's lit event carried the wrong details");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordLit);
            }
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void abilityBreakStrikesOneOfTwoGlintsWithoutRollingForAnother(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos struckOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        BlockPos otherLitOrePos = helper.absolutePos(SECOND_NEIGHBOR_ORE_POS);
        List<GlintStrikeEvent> strikes = new ArrayList<>();
        Consumer<GlintStrikeEvent> recordStrike = strikes::add;
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(SECOND_NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(UNLIT_ORE_BESIDE_NEIGHBOR_POS, Blocks.IRON_ORE);
            player.getAttribute(ReverieAttributes.GLINT_CAPACITY).setBaseValue(1);
            setGlintChance(player, 1);
            helper.assertTrue(createTestGlint(player, struckOrePos) && createTestGlint(player, otherLitOrePos),
                    "two glints did not light at capacity 2");
            helper.assertFalse(createTestGlint(player, helper.absolutePos(UNLIT_ORE_BESIDE_NEIGHBOR_POS)),
                    "a third glint formed past capacity 2");

            NeoForge.EVENT_BUS.addListener(GlintStrikeEvent.class, recordStrike);
            try {
                helper.assertTrue(PlayerBlockBreaker.destroyAsPlayer(player, struckOrePos, false),
                        "ability did not break the glinting ore");
            } finally {
                NeoForge.EVENT_BUS.unregister(recordStrike);
            }
            helper.assertTrue(strikes.size() == 1 && !strikes.getFirst().isStruckByHand(),
                    "ability break was not one strike marked as not by hand");
            helper.assertTrue(glint().litOrePositions(player).equals(List.of(otherLitOrePos)),
                    "ability strike rolled for another glint or ended the other one");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void litGlintCanBeReadEndedAndReplacedFromItsEndedEvent(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos endedOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        BlockPos replacementOrePos = helper.absolutePos(SECOND_NEIGHBOR_ORE_POS);
        List<GlintEndedEvent> endedEvents = new ArrayList<>();
        Consumer<GlintEndedEvent> recordAndLightTheReplacement = ended -> {
            if (ended.getPlayer() != player) {
                return;
            }
            endedEvents.add(ended);
            if (ended.getPos().equals(endedOrePos)) {
                helper.assertTrue(createTestGlint(player, replacementOrePos),
                        "listener could not light the freed slot");
            }
        };
        NeoForge.EVENT_BUS.addListener(GlintEndedEvent.class, recordAndLightTheReplacement);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(SECOND_NEIGHBOR_ORE_POS, Blocks.GOLD_ORE);
            helper.assertTrue(createTestGlint(player, endedOrePos), "ore did not glint");
            mineOreNextToTheVein(helper, player);
            GlintAbility.LitGlint litGlint = glint().litGlints(player).getFirst();
            helper.assertTrue(litGlint.pos().equals(endedOrePos) && litGlint.source().equals(TEST_GLINT_SOURCE)
                            && litGlint.ticksLeft() == LIFETIME_TICKS_CHOSEN_BY_CALLER
                            && litGlint.sameKindOresBrokenWhileLit() == 1,
                    "lit glint read back as " + litGlint);

            helper.assertTrue(glint().end(player, endedOrePos), "lit glint was not ended");
            helper.assertFalse(glint().end(player, endedOrePos), "a glint that had already ended was ended again");
            helper.assertTrue(endedEvents.size() == 1 && endedEvents.getFirst().getSource().equals(TEST_GLINT_SOURCE)
                            && endedEvents.getFirst().getSameKindOresBrokenWhileLit() == 1,
                    "ending a glint did not post one ended event with its details");
            helper.assertTrue(glint().litOrePositions(player).equals(List.of(replacementOrePos)),
                    "the replacement lit by the listener is not the only glint");
        }).thenIdle(LIFETIME_TICKS_CHOSEN_BY_CALLER + 5).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(endedEvents.size() == 2 && endedEvents.getLast().getPos().equals(replacementOrePos),
                    "an expired glint did not post an ended event");
            helper.assertTrue(createTestGlint(player, replacementOrePos), "ore did not glint again");
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
            helper.assertTrue(endedEvents.size() == 3, "revoking Glint did not post an ended event");
            logOut(helper, player);
        }).thenExecute(() -> NeoForge.EVENT_BUS.unregister(recordAndLightTheReplacement)).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void rolledLifetimeFollowsLevelAndTheLifetimeAttribute(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.assertValueEqual(glint().lifetimeTicksOfRolledGlint(player), LEVEL_1_LIFETIME_TICKS,
                    "rolled lifetime at level 1");
            player.getAttribute(ReverieAttributes.GLINT_LIFETIME_SECONDS)
                    .setBaseValue(LIFETIME_SECONDS_ADDED_BY_ATTRIBUTE);
            helper.assertValueEqual(glint().lifetimeTicksOfRolledGlint(player),
                    LEVEL_1_LIFETIME_TICKS + LIFETIME_SECONDS_ADDED_BY_ATTRIBUTE * TICKS_PER_SECOND,
                    "rolled lifetime with the lifetime attribute");
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 2);
            player.getAttribute(ReverieAttributes.GLINT_LIFETIME_SECONDS).setBaseValue(0);
            helper.assertValueEqual(glint().lifetimeTicksOfRolledGlint(player), LEVEL_2_LIFETIME_TICKS,
                    "rolled lifetime at level 2");
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
            helper.assertValueEqual(glint().lifetimeTicksOfRolledGlint(player), 0, "rolled lifetime without Glint");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static GlintAbility glint() {
        return ReverieAbilities.GLINT.get();
    }

    private static ServerPlayer minerWithGlint(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "glint-test");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, glint(), 1);
        return player;
    }

    private static boolean createLongLivedTestGlint(ServerPlayer player, BlockPos pos) {
        return glint().tryCreate(player, pos, LONG_LIFETIME_TICKS, TEST_GLINT_SOURCE);
    }

    private static boolean createTestGlint(ServerPlayer player, BlockPos pos) {
        return glint().tryCreate(player, pos, LIFETIME_TICKS_CHOSEN_BY_CALLER, TEST_GLINT_SOURCE);
    }

    private static void setGlintChance(ServerPlayer player, double chance) {
        player.getAttribute(ReverieAttributes.GLINT_CHANCE).setBaseValue(chance);
    }

    private static void mineOreNextToTheVein(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(MINED_ORE_POS, Blocks.IRON_ORE);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(MINED_ORE_POS)), "ore was not broken");
    }

    private static boolean isRawIronFromOneIronOreStrikeAtTier(int rawIron, int highestPossibleTier) {
        int mostRawIronAFortuneRollCanGive = highestPossibleTier + 1;
        return rawIron >= 2 && rawIron <= mostRawIronAFortuneRollCanGive;
    }

    private static List<ItemEntity> dropsNearTestOres(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(MINED_ORE_POS)).inflate(4.0));
    }
}
