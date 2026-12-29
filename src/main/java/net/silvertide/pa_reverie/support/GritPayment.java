package net.silvertide.pa_reverie.support;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

public final class GritPayment {
    public static final double ROUNDING_ERROR = 0.000001;

    private double gritPaidButNotUsed;
    private int gritSpent;

    public static int mostPaymentsAffordable(Player player, double gritEachTime) {
        return player.isCreative() || gritEachTime == 0 ? Integer.MAX_VALUE
                : (int) (AbilityAPI.getResourceValue(player, ReverieAbilities.GRIT.get()) / gritEachTime + ROUNDING_ERROR);
    }

    public boolean canPay(ServerPlayer player, double grit) {
        return player.isCreative() || gritPaidButNotUsed
                + AbilityAPI.getResourceValue(player, ReverieAbilities.GRIT.get()) + ROUNDING_ERROR >= grit;
    }

    public void pay(ServerPlayer player, double grit) {
        if (player.isCreative()) {
            return;
        }
        double gritOwed = grit - gritPaidButNotUsed;
        int gritToPay = (int) Math.ceil(gritOwed - ROUNDING_ERROR);
        if (gritToPay > 0) {
            AbilityAPI.addResourceValue(player, ReverieAbilities.GRIT.get(), -gritToPay);
        }
        gritSpent += gritToPay;
        gritPaidButNotUsed = gritToPay - gritOwed;
    }

    public int gritSpent() {
        return gritSpent;
    }

    public void forgetGritSpent() {
        gritSpent = 0;
    }

    public int refund(ServerPlayer player, double shareOfWhatWasSpent) {
        int gritToRefund = (int) (gritSpent * shareOfWhatWasSpent);
        gritSpent -= gritToRefund;
        if (gritToRefund > 0) {
            AbilityAPI.addResourceValue(player, ReverieAbilities.GRIT.get(), gritToRefund);
        }
        return gritToRefund;
    }
}
