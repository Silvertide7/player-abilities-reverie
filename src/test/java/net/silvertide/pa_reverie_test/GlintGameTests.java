package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.event.GlintEndedEvent;
import net.silvertide.pa_reverie.event.GlintLitEvent;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.ArrayList;
import java.util.List;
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
            for (int breakCount = 0; breakCount < LONE_ORE_BREAKS; breakCount++) {
                mineOreNextToTheVein(helper, player);
                helper.assertTrue(glint().litOrePositions(player).isEmpty(), "a lone ore made a glint");
            }
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void diagonalDeepslateVariantGlintsAndStrikeDoublesDrops(GameTestHelper helper) {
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
            helper.assertTrue(rawIronDropped == 2, "strike dropped " + rawIronDropped + " raw iron, expected 2");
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
            PlacedBlocks.remember(helper.getLevel(), placedOrePos);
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
                helper.assertTrue(rawIronDropped == 1 + EXTRA_COPIES_SET_BY_LISTENER,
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

    private static List<ItemEntity> dropsNearTestOres(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(MINED_ORE_POS)).inflate(4.0));
    }
}
