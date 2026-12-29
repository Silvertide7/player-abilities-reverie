package net.silvertide.pa_reverie.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pa_reverie.network.GroundsensePacket;

public final class ClientGroundsenseHandler {

    private ClientGroundsenseHandler() {}

    public static void handle(GroundsensePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> GroundsenseRenderer.show(packet));
    }
}
