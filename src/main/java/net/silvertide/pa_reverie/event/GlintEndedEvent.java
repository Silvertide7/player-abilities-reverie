package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

public final class GlintEndedEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final ResourceLocation source;
    private final int sameKindOresBrokenWhileLit;

    public GlintEndedEvent(ServerPlayer player, BlockPos pos, BlockState state, ResourceLocation source,
                           int sameKindOresBrokenWhileLit) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.source = source;
        this.sameKindOresBrokenWhileLit = sameKindOresBrokenWhileLit;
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

    public int getSameKindOresBrokenWhileLit() {
        return sameKindOresBrokenWhileLit;
    }
}
