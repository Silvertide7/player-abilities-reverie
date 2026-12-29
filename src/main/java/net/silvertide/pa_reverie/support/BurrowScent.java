package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.registry.ReverieAttributes;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class BurrowScent {
    private static final int FEWEST_TICKS_BETWEEN_NOTES = 5;
    private static final int MOST_TICKS_BETWEEN_NOTES = 20;
    private static final double MOST_BLOCKS_AWAY_A_NOTE_PLAYS = 4.0;
    private static final float HIGHEST_PITCH = 1.6f;
    private static final float LOWEST_PITCH = 0.8f;

    private int ticksUntilNextNote;

    public void sniff(ServerPlayer player) {
        double range = player.getAttributeValue(ReverieAttributes.BURROW_NOSE_FOR_FINDS);
        if (range < 1 || --ticksUntilNextNote > 0) {
            return;
        }
        ticksUntilNextNote = MOST_TICKS_BETWEEN_NOTES;
        findNearest(player, range).ifPresent(find -> {
            Vec3 towardsFind = find.getCenter().subtract(player.getEyePosition());
            double shareOfRange = Math.min(1.0, towardsFind.length() / range);
            ticksUntilNextNote = (int) Mth.lerp(shareOfRange, FEWEST_TICKS_BETWEEN_NOTES, MOST_TICKS_BETWEEN_NOTES);
            playNote(player, towardsFind, (float) Mth.lerp(shareOfRange, HIGHEST_PITCH, LOWEST_PITCH));
        });
    }

    public static Optional<BlockPos> findNearest(ServerPlayer player, double range) {
        Vec3 nose = player.getEyePosition();
        return scentsInNearbySections(player.serverLevel(), nose, range)
                .filter(pos -> pos.closerToCenterThan(nose, range))
                .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(nose)));
    }

    private static Stream<BlockPos> scentsInNearbySections(ServerLevel level, Vec3 nose, double range) {
        SectionPos lowest = SectionPos.of(BlockPos.containing(nose.subtract(range, range, range)));
        SectionPos highest = SectionPos.of(BlockPos.containing(nose.add(range, range, range)));
        return SectionPos.betweenClosedStream(lowest.x(), Math.max(lowest.y(), level.getMinSection()), lowest.z(),
                        highest.x(), Math.min(highest.y(), level.getMaxSection() - 1), highest.z())
                .filter(section -> mayHoldAScent(level, section))
                .flatMap(SectionPos::blocksInside)
                .filter(pos -> level.getBlockState(pos).is(GroundScan.ARCHAEOLOGY_FINDS))
                .map(BlockPos::immutable);
    }

    private static boolean mayHoldAScent(ServerLevel level, SectionPos section) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(section.x(), section.z());
        return chunk != null && chunk.getSection(level.getSectionIndexFromSectionY(section.y()))
                .maybeHas(state -> state.is(GroundScan.ARCHAEOLOGY_FINDS));
    }

    private static void playNote(ServerPlayer player, Vec3 towardsFind, float pitch) {
        Vec3 source = player.getEyePosition().add(towardsFind.normalize()
                .scale(Math.min(towardsFind.length(), MOST_BLOCKS_AWAY_A_NOTE_PLAYS)));
        player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_XYLOPHONE, SoundSource.PLAYERS,
                source.x, source.y, source.z, 1.0f, pitch, player.getRandom().nextLong()));
    }
}
