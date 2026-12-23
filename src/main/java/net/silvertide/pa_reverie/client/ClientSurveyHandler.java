package net.silvertide.pa_reverie.client;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pa_reverie.network.SurveyPacket;

public final class ClientSurveyHandler {

    private ClientSurveyHandler() {}

    public static void handle(SurveyPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> SurveyRenderer.show(packet));
    }
}
