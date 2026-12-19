package net.silvertide.pa_reverie_test;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieEffects;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PeacefulReverieGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final int EFFECT_DURATION_TICKS = 600;
    private static final int LEVEL_THREE_AMPLIFIER = 2;

    private PeacefulReverieGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void clearingEveryEffectEndsTheReverieAndItsInvisibilityWithoutCrashing(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "reverie-test");
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            player.addEffect(new MobEffectInstance(ReverieEffects.PEACEFUL_REVERIE_EFFECT, EFFECT_DURATION_TICKS,
                    LEVEL_THREE_AMPLIFIER));
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, EFFECT_DURATION_TICKS));
            player.removeAllEffects();
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, EFFECT_DURATION_TICKS));
        }).thenIdle(2).thenExecute(() -> {
            helper.assertFalse(player.hasEffect(MobEffects.INVISIBILITY),
                    "the reverie's invisibility outlived the reverie");
            logOut(helper, player);
        }).thenSucceed();
    }
}
