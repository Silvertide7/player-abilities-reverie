package net.silvertide.pa_reverie.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.client.ClientBackfillHandler;
import net.silvertide.pa_reverie.client.ClientGlintHandler;
import net.silvertide.pa_reverie.client.ClientGroundsenseHandler;
import net.silvertide.pa_reverie.client.ClientHunterHandler;
import net.silvertide.pa_reverie.client.ClientSurveyHandler;
import net.silvertide.pa_reverie.client.ClientTremorSenseHandler;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class ReverieNetworking {

    private static final String NETWORK_VERSION = "2";

    private ReverieNetworking() {}

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(NETWORK_VERSION);
        registrar.playToClient(
                TremorSenseHighlightPacket.TYPE,
                TremorSenseHighlightPacket.STREAM_CODEC,
                ClientTremorSenseHandler::handle
        );
        registrar.playToClient(
                HunterHighlightPacket.TYPE,
                HunterHighlightPacket.STREAM_CODEC,
                ClientHunterHandler::handle
        );
        registrar.playToClient(
                GlintPackets.Lit.TYPE,
                GlintPackets.Lit.STREAM_CODEC,
                ClientGlintHandler::handleLit
        );
        registrar.playToClient(
                GlintPackets.Charged.TYPE,
                GlintPackets.Charged.STREAM_CODEC,
                ClientGlintHandler::handleCharged
        );
        registrar.playToClient(
                GlintPackets.Extended.TYPE,
                GlintPackets.Extended.STREAM_CODEC,
                ClientGlintHandler::handleExtended
        );
        registrar.playToClient(
                GlintPackets.Ended.TYPE,
                GlintPackets.Ended.STREAM_CODEC,
                ClientGlintHandler::handleEnded
        );
        registrar.playToClient(
                SurveyPacket.TYPE,
                SurveyPacket.STREAM_CODEC,
                ClientSurveyHandler::handle
        );
        registrar.playToClient(
                LastBackfillPacket.TYPE,
                LastBackfillPacket.STREAM_CODEC,
                ClientBackfillHandler::handle
        );
        registrar.playToClient(
                GroundsensePacket.TYPE,
                GroundsensePacket.STREAM_CODEC,
                ClientGroundsenseHandler::handle
        );
        registrar.playToServer(
                SurveyDepthPacket.TYPE,
                SurveyDepthPacket.STREAM_CODEC,
                SurveyDepthPacket::handle
        );
    }
}
