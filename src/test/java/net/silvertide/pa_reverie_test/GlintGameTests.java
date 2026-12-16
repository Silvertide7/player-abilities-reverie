package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlacedBlocks;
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
    private static final int LEVEL_1_LIFETIME_TICKS = 200;

    private GlintGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void loneOreNeverGlints(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int breakCount = 0; breakCount < LONE_ORE_BREAKS; breakCount++) {
                mine(helper, player, MINED_ORE_POS);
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
                mine(helper, player, MINED_ORE_POS);
                breaksUntilGlint++;
            }
            helper.assertTrue(glint().litOrePositions(player).equals(List.of(helper.absolutePos(NEIGHBOR_ORE_POS))),
                    "the glint is not on the neighbouring ore");
            mine(helper, player, MINED_ORE_POS);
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
    public static void createRefusesPlacedOresAndRespectsCapacity(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos placedOrePos = helper.absolutePos(NEIGHBOR_ORE_POS);
            helper.setBlock(MINED_ORE_POS, Blocks.IRON_ORE);
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            PlacedBlocks.remember(helper.getLevel(), placedOrePos);
            helper.assertFalse(glint().tryCreate(player, placedOrePos, false), "a placed ore glinted");
            for (int breakCount = 0; breakCount < LONE_ORE_BREAKS; breakCount++) {
                mine(helper, player, MINED_ORE_POS);
            }
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "mining beside a placed ore made a glint");

            PlacedBlocks.forget(helper.getLevel(), placedOrePos);
            helper.setBlock(MINED_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(glint().tryCreate(player, placedOrePos, false), "a natural ore did not glint");
            helper.assertFalse(glint().tryCreate(player, helper.absolutePos(MINED_ORE_POS), false),
                    "a second glint formed past capacity");
            helper.assertFalse(glint().tryCreate(player, helper.absolutePos(MINED_ORE_POS).above(3), false),
                    "air glinted");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = LEVEL_1_LIFETIME_TICKS + 60)
    public static void glintFadesAfterItsLifetimeAndEndsWhenRevoked(GameTestHelper helper) {
        ServerPlayer player = minerWithGlint(helper);
        BlockPos orePos = helper.absolutePos(NEIGHBOR_ORE_POS);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(NEIGHBOR_ORE_POS, Blocks.IRON_ORE);
            helper.assertTrue(glint().tryCreate(player, orePos, false), "ore did not glint");
        }).thenIdle(LEVEL_1_LIFETIME_TICKS - 20).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(glint().litOrePositions(player).size() == 1, "glint faded early");
        }).thenIdle(25).thenExecute(() -> {
            glint().endGlintsThatExpiredOrLostTheirOre(player);
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "glint outlived its lifetime");
            helper.assertTrue(glint().tryCreate(player, orePos, false), "ore did not glint again");
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, glint());
            helper.assertTrue(glint().litOrePositions(player).isEmpty(), "glint survived the ability being revoked");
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

    private static void mine(GameTestHelper helper, ServerPlayer player, BlockPos relativePos) {
        helper.setBlock(relativePos, Blocks.IRON_ORE);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(relativePos)), "ore was not broken");
    }

    private static List<ItemEntity> dropsNearTestOres(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(MINED_ORE_POS)).inflate(4.0));
    }
}
