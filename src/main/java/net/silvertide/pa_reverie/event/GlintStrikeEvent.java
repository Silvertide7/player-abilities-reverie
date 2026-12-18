package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

public final class GlintStrikeEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final int glintLevel;
    private final ResourceLocation source;
    private final boolean struckByHand;
    private final int sameKindOresBrokenWhileLit;
    private int extraCopiesOfDrops;
    private float experienceMultiplier = 1.0f;

    public GlintStrikeEvent(ServerPlayer player, BlockPos pos, BlockState state, int glintLevel,
                            ResourceLocation source, boolean struckByHand, int sameKindOresBrokenWhileLit,
                            int extraCopiesOfDrops) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.glintLevel = glintLevel;
        this.source = source;
        this.struckByHand = struckByHand;
        this.sameKindOresBrokenWhileLit = sameKindOresBrokenWhileLit;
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

    public ResourceLocation getSource() {
        return source;
    }

    public boolean isStruckByHand() {
        return struckByHand;
    }

    public int getSameKindOresBrokenWhileLit() {
        return sameKindOresBrokenWhileLit;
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
