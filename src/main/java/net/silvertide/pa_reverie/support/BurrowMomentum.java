package net.silvertide.pa_reverie.support;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.registry.ReverieAttributes;

public final class BurrowMomentum {
    private static final double TICKS_TO_BUILD_FULLY = 60.0;
    private static final double SHARE_OF_A_STEP_THAT_COUNTS_AS_BLOCKED = 0.5;

    private double shareBuilt;

    public double speedMultiplier(ServerPlayer player) {
        return 1 + shareBuilt * player.getAttributeValue(ReverieAttributes.BURROW_MOMENTUM);
    }

    public void update(Vec3 headingBefore, Vec3 heading, double shareOfStepMoved) {
        if (shareOfStepMoved < SHARE_OF_A_STEP_THAT_COUNTS_AS_BLOCKED) {
            shareBuilt = 0;
            return;
        }
        double shareLostByTurning = BurrowPath.angleBetween(headingBefore, heading) / Math.PI;
        shareBuilt = Math.clamp(shareBuilt + 1 / TICKS_TO_BUILD_FULLY - shareLostByTurning, 0.0, 1.0);
    }
}
