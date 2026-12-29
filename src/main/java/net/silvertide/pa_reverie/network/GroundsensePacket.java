package net.silvertide.pa_reverie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.silvertide.pa_reverie.PAReverie;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public record GroundsensePacket(BlockPos center, int range, int durationTicks, Optional<BoundingBox> areaAroundSurvey,
                                List<BoundingBox> hiddenAreas)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GroundsensePacket> TYPE =
            new CustomPacketPayload.Type<>(PAReverie.id("groundsense"));

    public static final StreamCodec<ByteBuf, GroundsensePacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, GroundsensePacket::center,
            ByteBufCodecs.VAR_INT, GroundsensePacket::range,
            ByteBufCodecs.VAR_INT, GroundsensePacket::durationTicks,
            ByteBufCodecs.optional(SurveyPacket.BOX_STREAM_CODEC), GroundsensePacket::areaAroundSurvey,
            SurveyPacket.BOX_STREAM_CODEC.apply(ByteBufCodecs.list()), GroundsensePacket::hiddenAreas,
            GroundsensePacket::new);

    @Override
    public CustomPacketPayload.@NotNull Type<GroundsensePacket> type() {
        return TYPE;
    }
}
