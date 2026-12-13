package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.silvertide.pa_reverie.registry.ReverieAttachments;

public final class PlacedOres {
    private PlacedOres() {
    }

    public static void remember(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(ReverieAttachments.PLACED_GLINT_ORE_POSITIONS.get()).add(pos.asLong());
        chunk.setUnsaved(true);
    }

    public static void forget(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getExistingData(ReverieAttachments.PLACED_GLINT_ORE_POSITIONS.get()).ifPresent(positions -> {
            if (positions.remove(pos.asLong())) {
                if (positions.isEmpty()) {
                    chunk.removeData(ReverieAttachments.PLACED_GLINT_ORE_POSITIONS.get());
                }
                chunk.setUnsaved(true);
            }
        });
    }

    public static boolean isPlaced(ServerLevel level, BlockPos pos) {
        return level.getChunkAt(pos).getExistingData(ReverieAttachments.PLACED_GLINT_ORE_POSITIONS.get())
                .map(positions -> positions.contains(pos.asLong()))
                .orElse(false);
    }
}
