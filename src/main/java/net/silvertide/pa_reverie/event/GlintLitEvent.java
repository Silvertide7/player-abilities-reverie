package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

public final class GlintLitEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final int glintLevel;
    private final ResourceLocation source;
    private final int tier;
    private final boolean flare;
    private final int lifetimeTicks;

    public GlintLitEvent(ServerPlayer player, BlockPos pos, BlockState state, int glintLevel,
                         ResourceLocation source, int tier, boolean flare, int lifetimeTicks) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.glintLevel = glintLevel;
        this.source = source;
        this.tier = tier;
        this.flare = flare;
        this.lifetimeTicks = lifetimeTicks;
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

    public int getTier() {
        return tier;
    }

    public boolean isFlare() {
        return flare;
    }

    public int getGlintLevel() {
        return glintLevel;
    }

    public ResourceLocation getSource() {
        return source;
    }

    public int getLifetimeTicks() {
        return lifetimeTicks;
    }
}
