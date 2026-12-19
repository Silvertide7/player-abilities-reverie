package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;

public final class CaissonCastData {
    private final BlockPos center;
    private int nextOffsetIndex;

    public CaissonCastData(BlockPos center) {
        this.center = center;
    }

    public BlockPos getCenter() {
        return center;
    }

    public int getNextOffsetIndex() {
        return nextOffsetIndex;
    }

    public void advanceTo(int index) {
        this.nextOffsetIndex = index;
    }
}
