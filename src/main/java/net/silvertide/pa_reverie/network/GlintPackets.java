package net.silvertide.pa_reverie.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.silvertide.pa_reverie.PAReverie;
import org.jetbrains.annotations.NotNull;

public final class GlintPackets {
    private GlintPackets() {
    }

    public record Lit(BlockPos pos, int lifetimeTicks, int tier, boolean showsThroughWalls, int flareTicks,
                      int flareTierBonus) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Lit> TYPE =
                new CustomPacketPayload.Type<>(PAReverie.id("glint_lit"));

        public static final StreamCodec<ByteBuf, Lit> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Lit::pos,
                ByteBufCodecs.VAR_INT, Lit::lifetimeTicks,
                ByteBufCodecs.VAR_INT, Lit::tier,
                ByteBufCodecs.BOOL, Lit::showsThroughWalls,
                ByteBufCodecs.VAR_INT, Lit::flareTicks,
                ByteBufCodecs.VAR_INT, Lit::flareTierBonus,
                Lit::new);

        @Override
        public CustomPacketPayload.@NotNull Type<Lit> type() {
            return TYPE;
        }
    }

    public record Charged(BlockPos pos, int tier, boolean chargedWhileFlaring) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Charged> TYPE =
                new CustomPacketPayload.Type<>(PAReverie.id("glint_charged"));

        public static final StreamCodec<ByteBuf, Charged> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Charged::pos,
                ByteBufCodecs.VAR_INT, Charged::tier,
                ByteBufCodecs.BOOL, Charged::chargedWhileFlaring,
                Charged::new);

        @Override
        public CustomPacketPayload.@NotNull Type<Charged> type() {
            return TYPE;
        }
    }

    public record Extended(BlockPos pos, int ticksLeft) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Extended> TYPE =
                new CustomPacketPayload.Type<>(PAReverie.id("glint_extended"));

        public static final StreamCodec<ByteBuf, Extended> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Extended::pos,
                ByteBufCodecs.VAR_INT, Extended::ticksLeft,
                Extended::new);

        @Override
        public CustomPacketPayload.@NotNull Type<Extended> type() {
            return TYPE;
        }
    }

    public record Ended(BlockPos pos, boolean struck) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Ended> TYPE =
                new CustomPacketPayload.Type<>(PAReverie.id("glint_ended"));

        public static final StreamCodec<ByteBuf, Ended> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Ended::pos,
                ByteBufCodecs.BOOL, Ended::struck,
                Ended::new);

        @Override
        public CustomPacketPayload.@NotNull Type<Ended> type() {
            return TYPE;
        }
    }
}
