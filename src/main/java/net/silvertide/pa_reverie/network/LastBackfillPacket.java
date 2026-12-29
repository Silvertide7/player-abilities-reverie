package net.silvertide.pa_reverie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.silvertide.pa_reverie.PAReverie;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record LastBackfillPacket(List<BlockPos> blocks, boolean extendsTheLastOne) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LastBackfillPacket> TYPE =
            new CustomPacketPayload.Type<>(PAReverie.id("last_backfill"));

    public static final StreamCodec<ByteBuf, LastBackfillPacket> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), LastBackfillPacket::blocks,
            ByteBufCodecs.BOOL, LastBackfillPacket::extendsTheLastOne,
            LastBackfillPacket::new);

    @Override
    public CustomPacketPayload.@NotNull Type<LastBackfillPacket> type() {
        return TYPE;
    }
}
