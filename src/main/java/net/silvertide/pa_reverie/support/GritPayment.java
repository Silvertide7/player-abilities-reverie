package net.silvertide.pa_reverie.support;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

public final class GritPayment {
    private final double gritPerBlock;
    private double gritPaidButNotUsed;
    private int gritSpent;

    public GritPayment(double gritPerBlock) {
        this.gritPerBlock = gritPerBlock;
    }

    public static int mostBlocksAffordable(Player player, double gritPerBlock) {
        return player.isCreative() || gritPerBlock == 0 ? Integer.MAX_VALUE
                : (int) (AbilityAPI.getResourceValue(player, ReverieAbilities.GRIT.get()) / gritPerBlock);
    }

    public boolean canPayForABlock(ServerPlayer player) {
        return player.isCreative() || gritPaidButNotUsed
                + AbilityAPI.getResourceValue(player, ReverieAbilities.GRIT.get()) >= gritPerBlock;
    }

    public void payForABlock(ServerPlayer player) {
        if (player.isCreative()) {
            return;
        }
        double gritOwed = gritPerBlock - gritPaidButNotUsed;
        int gritToPay = Math.max(0, (int) Math.ceil(gritOwed));
        if (gritToPay > 0) {
            AbilityAPI.addResourceValue(player, ReverieAbilities.GRIT.get(), -gritToPay);
        }
        gritSpent += gritToPay;
        gritPaidButNotUsed = gritToPay - gritOwed;
    }

    public void refund(ServerPlayer player, double shareOfWhatWasSpent) {
        int gritToRefund = (int) (gritSpent * shareOfWhatWasSpent);
        if (gritToRefund > 0) {
            AbilityAPI.addResourceValue(player, ReverieAbilities.GRIT.get(), gritToRefund);
        }
    }
}
