package net.silvertide.pa_reverie.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pa_reverie.network.LastBackfillPacket;

public final class ClientBackfillHandler {

    private ClientBackfillHandler() {}

    public static void handle(LastBackfillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> BackfillPreviewRenderer.rememberLastBackfill(packet));
    }
}
