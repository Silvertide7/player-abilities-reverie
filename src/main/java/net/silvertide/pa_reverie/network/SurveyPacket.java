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

public record SurveyPacket(Optional<BlockPos> firstCorner, Optional<BoundingBox> survey,
                           Optional<BoundingBox> finishedSurvey, int mostBlocks, List<BlockPos> fragileBlocks)
        implements CustomPacketPayload {
    public static final SurveyPacket NOTHING_STAKED = new SurveyPacket(
            Optional.empty(), Optional.empty(), Optional.empty(), 0, List.of());

    public static final CustomPacketPayload.Type<SurveyPacket> TYPE =
            new CustomPacketPayload.Type<>(PAReverie.id("survey"));

    private static final StreamCodec<ByteBuf, BoundingBox> BOX_STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, box -> new BlockPos(box.minX(), box.minY(), box.minZ()),
            BlockPos.STREAM_CODEC, box -> new BlockPos(box.maxX(), box.maxY(), box.maxZ()),
            BoundingBox::fromCorners);

    public static final StreamCodec<ByteBuf, SurveyPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SurveyPacket::firstCorner,
            ByteBufCodecs.optional(BOX_STREAM_CODEC), SurveyPacket::survey,
            ByteBufCodecs.optional(BOX_STREAM_CODEC), SurveyPacket::finishedSurvey,
            ByteBufCodecs.VAR_INT, SurveyPacket::mostBlocks,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), SurveyPacket::fragileBlocks,
            SurveyPacket::new);

    @Override
    public CustomPacketPayload.@NotNull Type<SurveyPacket> type() {
        return TYPE;
    }
}
