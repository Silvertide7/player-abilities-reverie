package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

public final class GlintEndedEvent extends Event {
    public enum Reason {
        EXPIRED,
        ORE_LOST,
        ENDED_BY_ABILITY,
        PLAYER_DIED,
        LEFT_THE_DIMENSION,
        PLAYER_LEFT,
        GLINT_DEACTIVATED
    }

    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final ResourceLocation source;
    private final int tier;
    private final int sameKindOresBrokenWhileLit;
    private final Reason reason;

    public GlintEndedEvent(ServerPlayer player, BlockPos pos, BlockState state, ResourceLocation source, int tier,
                           int sameKindOresBrokenWhileLit, Reason reason) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.source = source;
        this.tier = tier;
        this.sameKindOresBrokenWhileLit = sameKindOresBrokenWhileLit;
        this.reason = reason;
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

    public ResourceLocation getSource() {
        return source;
    }

    public int getTier() {
        return tier;
    }

    public int getSameKindOresBrokenWhileLit() {
        return sameKindOresBrokenWhileLit;
    }

    public Reason getReason() {
        return reason;
    }
}
