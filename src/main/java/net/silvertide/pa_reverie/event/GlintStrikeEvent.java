package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

import java.util.List;

public final class GlintStrikeEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final int glintLevel;
    private final boolean struckByHand;
    private final int sameKindOresBrokenWhileLit;
    private final List<BlockPos> otherLitOres;
    private int extraCopiesOfDrops;
    private float experienceMultiplier = 1.0f;

    public GlintStrikeEvent(ServerPlayer player, BlockPos pos, BlockState state, int glintLevel,
                            boolean struckByHand, int sameKindOresBrokenWhileLit, List<BlockPos> otherLitOres,
                            int extraCopiesOfDrops) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.glintLevel = glintLevel;
        this.struckByHand = struckByHand;
        this.sameKindOresBrokenWhileLit = sameKindOresBrokenWhileLit;
        this.otherLitOres = List.copyOf(otherLitOres);
        this.extraCopiesOfDrops = extraCopiesOfDrops;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    public int getGlintLevel() {
        return glintLevel;
    }

    public boolean isStruckByHand() {
        return struckByHand;
    }

    public int getSameKindOresBrokenWhileLit() {
        return sameKindOresBrokenWhileLit;
    }

    public List<BlockPos> getOtherLitOres() {
        return otherLitOres;
    }

    public int getExtraCopiesOfDrops() {
        return extraCopiesOfDrops;
    }

    public void setExtraCopiesOfDrops(int extraCopiesOfDrops) {
        this.extraCopiesOfDrops = Math.max(0, extraCopiesOfDrops);
    }

    public float getExperienceMultiplier() {
        return experienceMultiplier;
    }

    public void setExperienceMultiplier(float experienceMultiplier) {
        this.experienceMultiplier = Math.max(0.0f, experienceMultiplier);
    }
}
