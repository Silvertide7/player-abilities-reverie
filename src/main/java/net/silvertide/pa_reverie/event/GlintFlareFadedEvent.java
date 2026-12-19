package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

public final class GlintFlareFadedEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final ResourceLocation source;
    private final int tier;

    public GlintFlareFadedEvent(ServerPlayer player, BlockPos pos, BlockState state, ResourceLocation source,
                                int tier) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.source = source;
        this.tier = tier;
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
}
