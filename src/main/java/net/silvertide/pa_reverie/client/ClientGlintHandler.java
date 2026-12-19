package net.silvertide.pa_reverie.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pa_reverie.network.GlintPackets;

public final class ClientGlintHandler {

    private ClientGlintHandler() {}

    public static void handleLit(GlintPackets.Lit packet, IPayloadContext context) {
        context.enqueueWork(() -> GlintRenderer.light(packet.pos(), packet.lifetimeTicks(), packet.tier(),
                packet.showsThroughWalls(), packet.flareTicks(), packet.flareTierBonus()));
    }

    public static void handleCharged(GlintPackets.Charged packet, IPayloadContext context) {
        context.enqueueWork(() -> GlintRenderer.charge(packet.pos(), packet.tier(), packet.chargedWhileFlaring()));
    }

    public static void handleExtended(GlintPackets.Extended packet, IPayloadContext context) {
        context.enqueueWork(() -> GlintRenderer.extend(packet.pos(), packet.ticksLeft()));
    }

    public static void handleEnded(GlintPackets.Ended packet, IPayloadContext context) {
        context.enqueueWork(() -> GlintRenderer.end(packet.pos(), packet.struck()));
    }
}
