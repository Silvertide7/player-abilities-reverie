package net.silvertide.pa_reverie.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pa_reverie.network.GlintPackets;

public final class ClientGlintHandler {

    private ClientGlintHandler() {}

    public static void handleLit(GlintPackets.Lit packet, IPayloadContext context) {
        context.enqueueWork(() -> GlintRenderer.light(packet.pos(), packet.lifetimeTicks(), packet.glintLevel(),
                packet.showsThroughWalls()));
    }

    public static void handleEnded(GlintPackets.Ended packet, IPayloadContext context) {
        context.enqueueWork(() -> GlintRenderer.end(packet.pos(), packet.struck()));
    }
}
