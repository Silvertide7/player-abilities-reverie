package net.silvertide.pa_reverie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import org.jetbrains.annotations.NotNull;

public record SurveyDepthPacket(int blocksBelowTheCorners) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SurveyDepthPacket> TYPE =
            new CustomPacketPayload.Type<>(PAReverie.id("survey_depth"));

    public static final StreamCodec<ByteBuf, SurveyDepthPacket> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(SurveyDepthPacket::new, SurveyDepthPacket::blocksBelowTheCorners);

    public static void handle(SurveyDepthPacket packet, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ReverieAbilities.GRIT.get().surveys().setDepth(player, packet.blocksBelowTheCorners());
        }
    }

    @Override
    public CustomPacketPayload.@NotNull Type<SurveyDepthPacket> type() {
        return TYPE;
    }
}
