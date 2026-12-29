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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.ShatterAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShatterGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos STANDING_POS = new BlockPos(4, 1, 1);
    private static final BlockPos AIMED_ORE = new BlockPos(4, 2, 3);
    private static final List<BlockPos> REST_OF_THE_VEIN = List.of(
            new BlockPos(4, 2, 4), new BlockPos(5, 2, 4), new BlockPos(5, 3, 5),
            new BlockPos(4, 2, 5), new BlockPos(3, 1, 5), new BlockPos(3, 1, 6), new BlockPos(4, 1, 6));
    private static final int TICKS_TO_FILL_THE_CHARGE = 25;
    private static final int LEVEL_ONE_MAX_ORES = 4;
    private static final int TIER_ONE_STRIKE_RAW_IRON_WITHOUT_FORTUNE = 2;
    private static final int LEVEL_ONE_CHARGE_TICKS = 20;
    private static final ResourceLocation TEST_GLINT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "shatter_test_glint");

    private ShatterGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void shatterBreaksTheConnectedVeinUpToTheLevelCapAndSpendsItsCharge(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            helper.assertTrue(ironOreLeft(helper) == REST_OF_THE_VEIN.size() + 1 - LEVEL_ONE_MAX_ORES,
                    "shatter left " + ironOreLeft(helper) + " iron ore");
            helper.assertBlockPresent(Blocks.AIR, AIMED_ORE);
            helper.assertBlockPresent(Blocks.STONE, AIMED_ORE.east());
            helper.assertTrue(AbilityAPI.getCooldown(player, shatter()).isPresent(), "shatter spent no charge");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void lettingGoBeforeTheChargeFillsSpendsNothing(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.use(player, shatter());
            tick(player, 5);
            AbilityAPI.releaseUse(player);
            helper.assertTrue(ironOreLeft(helper) == REST_OF_THE_VEIN.size() + 1, "an early release broke ore");
            helper.assertFalse(AbilityAPI.getCooldown(player, shatter()).isPresent(),
                    "an early release spent a charge");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void shatteringYourOwnGlintBreaksDeeperStrikesItAndHalvesTheCooldown(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GLINT.get(), 1);
            BlockPos glintPos = helper.absolutePos(AIMED_ORE);
            helper.assertTrue(ReverieAbilities.GLINT.get().tryCreate(player, glintPos, 200, TEST_GLINT_SOURCE),
                    "test glint was not lit");
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            helper.assertTrue(ironOreLeft(helper) == 0, "a glint shatter left " + ironOreLeft(helper) + " iron ore");
            int remainingTicks = AbilityAPI.getCooldown(player, shatter()).orElseThrow().remainingTicks();
            int ticksTheCooldownRanAfterTheShatter = TICKS_TO_FILL_THE_CHARGE - LEVEL_ONE_CHARGE_TICKS;
            int levelOneCooldownTicks = ServerConfigs.SHATTER_COOLDOWN_SECONDS_LEVEL_1.get() * 20;
            helper.assertTrue(remainingTicks == levelOneCooldownTicks / 2 - ticksTheCooldownRanAfterTheShatter,
                    "a glint shatter left " + remainingTicks + " cooldown ticks");
            helper.assertTrue(ReverieAbilities.GLINT.get().litOrePositions(player).isEmpty(), "the glint is still lit");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void shatterLeavesPlacedOre(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            BlockPos placedOre = REST_OF_THE_VEIN.getFirst();
            PlacedBlocks.remember(helper.getLevel(), helper.absolutePos(placedOre), null);
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            helper.assertBlockPresent(Blocks.IRON_ORE, placedOre);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void faultLineShattersAcrossAOneBlockGap(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, shatter(), 3);
            BlockPos acrossTheGap = new BlockPos(7, 2, 4);
            helper.setBlock(acrossTheGap, Blocks.IRON_ORE);
            player.getAttribute(ReverieAttributes.SHATTER_FAULT_LINE).setBaseValue(1.0);
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            helper.assertBlockPresent(Blocks.AIR, acrossTheGap);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void splinterCopiesTheDropsOfShatteredOre(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.SHATTER_SPLINTER_CHANCE).setBaseValue(1.0);
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            int rawIron = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                            new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12)).stream()
                    .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                    .mapToInt(drop -> drop.getItem().getCount())
                    .sum();
            helper.assertTrue(rawIron == LEVEL_ONE_MAX_ORES * 2, "splintered shatter dropped " + rawIron + " raw iron");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void extraChargesAttributeAddsShatterCharges(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.getAttribute(ReverieAttributes.SHATTER_EXTRA_CHARGES).setBaseValue(1.0);
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            int chargesLeft = AbilityAPI.getCharges(player, shatter());
            helper.assertTrue(chargesLeft == 1, "with one extra charge, a shatter left " + chargesLeft + " charges");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void shatterRefusesAPickaxeTooWeakForTheOre(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            helper.assertTrue(ironOreLeft(helper) == REST_OF_THE_VEIN.size() + 1, "a wooden pickaxe shattered iron");
            helper.assertFalse(AbilityAPI.getCooldown(player, shatter()).isPresent(),
                    "a refused shatter spent a charge");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void withoutFaultLineTheShatterStopsAtAGap(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, shatter(), 3);
            BlockPos acrossTheGap = new BlockPos(7, 2, 4);
            helper.setBlock(acrossTheGap, Blocks.IRON_ORE);
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            helper.assertBlockPresent(Blocks.IRON_ORE, acrossTheGap);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void splinterDoesNotCopyAStruckGlintsPayout(GameTestHelper helper) {
        ServerPlayer player = shattererFacingAVein(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GLINT.get(), 1);
            player.getAttribute(ReverieAttributes.SHATTER_SPLINTER_CHANCE).setBaseValue(1.0);
            BlockPos glintPos = helper.absolutePos(AIMED_ORE);
            helper.assertTrue(ReverieAbilities.GLINT.get().tryCreate(player, glintPos, 200, TEST_GLINT_SOURCE),
                    "test glint was not lit");
            chargeShatter(player, TICKS_TO_FILL_THE_CHARGE);
            int rawIronAtTheGlint = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(glintPos)).stream()
                    .filter(drop -> drop.getItem().is(Items.RAW_IRON))
                    .mapToInt(drop -> drop.getItem().getCount())
                    .sum();
            helper.assertTrue(rawIronAtTheGlint == TIER_ONE_STRIKE_RAW_IRON_WITHOUT_FORTUNE,
                    "the struck glint dropped " + rawIronAtTheGlint + " raw iron");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static int ironOreLeft(GameTestHelper helper) {
        int ironOre = helper.getBlockState(AIMED_ORE).is(Blocks.IRON_ORE) ? 1 : 0;
        for (BlockPos vein : REST_OF_THE_VEIN) {
            if (helper.getBlockState(vein).is(Blocks.IRON_ORE)) {
                ironOre++;
            }
        }
        return ironOre;
    }

    private static ServerPlayer shattererFacingAVein(GameTestHelper helper) {
        for (int x = 0; x <= 8; x++) {
            for (int y = 0; y <= 4; y++) {
                for (int z = 0; z <= 7; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        for (BlockPos air : List.of(STANDING_POS, STANDING_POS.above(),
                STANDING_POS.south(), STANDING_POS.south().above())) {
            helper.setBlock(air, Blocks.AIR);
        }
        helper.setBlock(AIMED_ORE, Blocks.IRON_ORE);
        for (BlockPos vein : REST_OF_THE_VEIN) {
            helper.setBlock(vein, Blocks.IRON_ORE);
        }
        ServerPlayer player = connectedPlayer(helper, "shatter-test");
        BlockPos absoluteStandingPos = helper.absolutePos(STANDING_POS);
        player.moveTo(absoluteStandingPos.getX() + 0.5, absoluteStandingPos.getY(), absoluteStandingPos.getZ() + 0.5,
                0.0f, 0.0f);
        player.setYHeadRot(0.0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, shatter(), 1);
        return player;
    }

    private static void chargeShatter(ServerPlayer player, int ticks) {
        AbilityAPI.use(player, shatter());
        tick(player, ticks);
    }

    private static void tick(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            AbilityAPI.serverTick(player);
        }
    }

    private static ShatterAbility shatter() {
        return ReverieAbilities.SHATTER.get();
    }
}
