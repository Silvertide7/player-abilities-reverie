package net.silvertide.pa_reverie_test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.GatedAbility;
import net.silvertide.player_abilities.data.AbilityAttachments;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.MAX_STACKS;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.TEST_GRANT_SOURCE;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.playerWithMomentumHolding;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoodcuttingAttributeGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final BlockPos LOG_POS = new BlockPos(2, 1, 2);
    private static final int LEVEL_1_HOLD_TICKS = 60;
    private static final int TICKS_PER_SECOND = 20;

    private WoodcuttingAttributeGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void chargeAttributesAddOneChargeEachThroughTheRelimitPath(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.TIMBER.get(), 1);
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, ReverieAbilities.CANOPY_LEAP.get(), 1);
        assertMaxCharges(helper, player, ReverieAbilities.TIMBER.get(), 1);
        assertMaxCharges(helper, player, ReverieAbilities.CANOPY_LEAP.get(), 1);
        setAttribute(player, ReverieAttributes.FELLING_BLOW_CHARGES, 1);
        setAttribute(player, ReverieAttributes.CANOPY_LEAP_CHARGES, 1);
        AbilityAPI.refreshChargeLimits(player);
        assertMaxCharges(helper, player, ReverieAbilities.TIMBER.get(), 2);
        assertMaxCharges(helper, player, ReverieAbilities.CANOPY_LEAP.get(), 2);
        logOut(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void surgeAndHoldAttributesChangeOnlyTheGain(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        setAttribute(player, ReverieAttributes.MOMENTUM_SURGE_CHANCE, 1);
        setAttribute(player, ReverieAttributes.MOMENTUM_HOLD_SECONDS, 1);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            chop(helper, player);
            helper.assertValueEqual(stacks(player), 2, "stacks after a surging chop");
            helper.assertValueEqual(player.getData(AbilityAttachments.ABILITY_DATA)
                            .getResourceState(ReverieAbilities.FELLERS_MOMENTUM.get()).getHoldTicksRemaining(),
                    LEVEL_1_HOLD_TICKS + TICKS_PER_SECOND, "hold ticks with one extra second");
            AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS - 1);
        }).thenIdle(1).thenExecute(() -> {
            chop(helper, player);
            helper.assertValueEqual(stacks(player), MAX_STACKS, "surge capped at max");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void woodsongMomentumCapsAtMaxAndSkipsPlayersWithoutTheMeter(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        setAttribute(player, ReverieAttributes.WOODSONG_MOMENTUM, 4);
        AbilityAPI.setResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(), MAX_STACKS - 1);
        ReverieAbilities.WOODSONG.get().onUseComplete(player, 1, false);
        helper.assertValueEqual(stacks(player), MAX_STACKS, "woodsong momentum capped at max");
        AbilityAPI.revoke(player, TEST_GRANT_SOURCE, ReverieAbilities.FELLERS_MOMENTUM.get());
        ReverieAbilities.WOODSONG.get().onUseComplete(player, 1, false);
        helper.assertValueEqual(stacks(player), 0, "momentum granted without Feller's Momentum");
        logOut(helper, player);
        helper.succeed();
    }

    private static void setAttribute(ServerPlayer player, Holder<Attribute> attribute, double value) {
        player.getAttribute(attribute).setBaseValue(value);
    }

    private static int stacks(ServerPlayer player) {
        return AbilityAPI.getResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get());
    }

    private static void chop(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(LOG_POS, Blocks.OAK_LOG);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(LOG_POS)), "log was not broken");
    }

    private static void assertMaxCharges(GameTestHelper helper, ServerPlayer player, GatedAbility ability,
                                         int expected) {
        helper.assertValueEqual(AbilityAPI.getMaxCharges(player, ability), expected,
                ability.getId() + " max charges");
    }
}
