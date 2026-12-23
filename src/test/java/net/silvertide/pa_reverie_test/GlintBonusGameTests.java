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
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GlintBonusGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos STRUCK_ORE_POS = new BlockPos(4, 4, 4);
    private static final int STONE_RADIUS = 2;
    private static final int GLINT_LIFETIME_TICKS = 400;
    private static final ResourceLocation TEST_GLINT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "bonus_test_glint");

    private GlintBonusGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aTierFiveStrikeCanBloomOreIntoTheStoneAround(GameTestHelper helper) {
        ServerPlayer player = miner(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            surroundWithStone(helper);
            withOnlyThisBonus(ServerConfigs.GLINT_BONUS_ORE_BLOOM_WEIGHT, () -> strikeTierFiveGlint(helper, player));
            int bloomedOres = 0;
            for (BlockPos pos : stoneAroundTheOre()) {
                BlockPos absolute = helper.absolutePos(pos);
                if (helper.getLevel().getBlockState(absolute).is(Blocks.IRON_ORE)) {
                    helper.assertFalse(PlacedBlocks.isPlaced(helper.getLevel(), absolute),
                            "bloomed ore was recorded as placed");
                    bloomedOres++;
                }
            }
            int mostBloomed = ServerConfigs.GLINT_BONUS_ROLLS_AT_TIER_5.get()
                    * ServerConfigs.GLINT_BONUS_ORE_BLOOM_BLOCKS.get();
            helper.assertTrue(bloomedOres > 0 && bloomedOres <= mostBloomed,
                    "a tier 5 strike bloomed " + bloomedOres + " ores");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aTierFiveStrikeCanDropExperienceBottles(GameTestHelper helper) {
        ServerPlayer player = miner(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            withOnlyThisBonus(ServerConfigs.GLINT_BONUS_EXPERIENCE_BOTTLES_WEIGHT,
                    () -> strikeTierFiveGlint(helper, player));
            int bottles = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                            new AABB(helper.absolutePos(STRUCK_ORE_POS)).inflate(2))
                    .stream()
                    .filter(item -> item.getItem().is(Items.EXPERIENCE_BOTTLE))
                    .mapToInt(item -> item.getItem().getCount())
                    .sum();
            helper.assertTrue(bottles >= ServerConfigs.GLINT_BONUS_ROLLS_AT_TIER_5.get(),
                    "a tier 5 strike dropped " + bottles + " experience bottles");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aTierThreeStrikeCanRollTheWhetstoneButNotATierSixBonus(GameTestHelper helper) {
        ServerPlayer player = miner(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            ItemStack pickaxe = player.getMainHandItem();
            pickaxe.setDamageValue(pickaxe.getMaxDamage() / 2);
            int damageBefore = pickaxe.getDamageValue();
            withOnlyThisBonus(ServerConfigs.GLINT_BONUS_WHETSTONE_WEIGHT, () -> strikeGlintAtTier(helper, player, 3));
            helper.assertTrue(player.getMainHandItem().getDamageValue() < damageBefore,
                    "a tier 3 whetstone roll did not repair the pickaxe");
            withOnlyThisBonus(ServerConfigs.GLINT_BONUS_GEM_POCKET_WEIGHT, () -> strikeGlintAtTier(helper, player, 3));
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                            new AABB(helper.absolutePos(STRUCK_ORE_POS)).inflate(2))
                    .stream().noneMatch(item -> item.getItem().is(Items.DIAMOND) || item.getItem().is(Items.EMERALD)
                            || item.getItem().is(Items.AMETHYST_SHARD)),
                    "a tier 3 strike rolled the Fabled-only gem pocket");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void anEchoGlintLightsTheNextOreOneTierLower(GameTestHelper helper) {
        ServerPlayer player = miner(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(STRUCK_ORE_POS.east(), Blocks.IRON_ORE);
            withOnlyThisBonus(ServerConfigs.GLINT_BONUS_ECHO_GLINT_WEIGHT, () -> strikeTierFiveGlint(helper, player));
            List<GlintAbility.LitGlint> lit = ReverieAbilities.GLINT.get().litGlints(player);
            helper.assertTrue(lit.size() == 1 && lit.getFirst().pos().equals(helper.absolutePos(STRUCK_ORE_POS.east()))
                            && lit.getFirst().tier() == GlintAbility.HIGHEST_TIER - 1,
                    "the echo glint was " + lit);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void aFabledStrikeCanOpenAGemPocket(GameTestHelper helper) {
        ServerPlayer player = miner(helper);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            helper.setBlock(STRUCK_ORE_POS, Blocks.IRON_ORE);
            BlockPos absolute = helper.absolutePos(STRUCK_ORE_POS);
            GlintAbility glint = ReverieAbilities.GLINT.get();
            helper.assertTrue(glint.tryCreateAtTier(player, absolute, GLINT_LIFETIME_TICKS, TEST_GLINT_SOURCE,
                    GlintAbility.HIGHEST_TIER, true), "tier 5 flare was not lit");
            helper.assertTrue(glint.raiseTier(player, absolute), "the flare could not be charged to Fabled");
            withOnlyThisBonus(ServerConfigs.GLINT_BONUS_GEM_POCKET_WEIGHT,
                    () -> helper.assertTrue(player.gameMode.destroyBlock(absolute), "the glint was not struck"));
            boolean gemDropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(2))
                    .stream().anyMatch(item -> !item.getItem().is(Items.RAW_IRON));
            helper.assertTrue(gemDropped, "a Fabled strike opened no gem pocket");
            logOut(helper, player);
        }).thenSucceed();
    }

    private static ServerPlayer miner(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "bonus-test");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.GLINT.get(), 1);
        return player;
    }

    private static void surroundWithStone(GameTestHelper helper) {
        for (BlockPos pos : stoneAroundTheOre()) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    private static Iterable<BlockPos> stoneAroundTheOre() {
        return BlockPos.betweenClosed(STRUCK_ORE_POS.offset(-STONE_RADIUS, -STONE_RADIUS, -STONE_RADIUS),
                STRUCK_ORE_POS.offset(STONE_RADIUS, STONE_RADIUS, STONE_RADIUS));
    }

    private static void strikeTierFiveGlint(GameTestHelper helper, ServerPlayer player) {
        strikeGlintAtTier(helper, player, GlintAbility.HIGHEST_TIER);
    }

    private static void strikeGlintAtTier(GameTestHelper helper, ServerPlayer player, int tier) {
        helper.setBlock(STRUCK_ORE_POS, Blocks.IRON_ORE);
        BlockPos absolute = helper.absolutePos(STRUCK_ORE_POS);
        helper.assertTrue(ReverieAbilities.GLINT.get().tryCreateAtTier(player, absolute, GLINT_LIFETIME_TICKS,
                TEST_GLINT_SOURCE, tier, false), "test glint was not lit");
        helper.assertTrue(player.gameMode.destroyBlock(absolute), "the glint was not struck");
    }

    private static void withOnlyThisBonus(ModConfigSpec.IntValue keptWeight, Runnable strike) {
        ModConfigSpec.IntValue[] weights = {ServerConfigs.GLINT_BONUS_EXPERIENCE_BOTTLES_WEIGHT,
                ServerConfigs.GLINT_BONUS_WHETSTONE_WEIGHT, ServerConfigs.GLINT_BONUS_PMMO_SURGE_WEIGHT,
                ServerConfigs.GLINT_BONUS_MINERS_RUSH_WEIGHT,
                ServerConfigs.GLINT_BONUS_ORE_BLOOM_WEIGHT, ServerConfigs.GLINT_BONUS_ECHO_GLINT_WEIGHT,
                ServerConfigs.GLINT_BONUS_GEM_POCKET_WEIGHT};
        int[] originalWeights = new int[weights.length];
        for (int i = 0; i < weights.length; i++) {
            originalWeights[i] = weights[i].get();
            weights[i].set(weights[i] == keptWeight ? 1 : 0);
        }
        try {
            StrikeBonusesOffUnlessATestAsks.allowBonusRollsWhile(strike);
        } finally {
            for (int i = 0; i < weights.length; i++) {
                weights[i].set(originalWeights[i]);
            }
        }
    }
}
