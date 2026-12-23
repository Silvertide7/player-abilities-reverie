package net.silvertide.pa_reverie_test;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;

@EventBusSubscriber(modid = PAReverieTest.MOD_ID)
public final class StrikeBonusesOffUnlessATestAsks {
    private static boolean bonusRollsAllowed;

    private StrikeBonusesOffUnlessATestAsks() {
    }

    static void allowBonusRollsWhile(Runnable strike) {
        bonusRollsAllowed = true;
        try {
            strike.run();
        } finally {
            bonusRollsAllowed = false;
        }
    }

    @SubscribeEvent
    public static void turnBonusRollsOffSoRandomBonusesCannotUpsetOtherTests(GlintStrikeEvent event) {
        if (!bonusRollsAllowed) {
            event.setBonusRolls(0);
        }
    }
}
