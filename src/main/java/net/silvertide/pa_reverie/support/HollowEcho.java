package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record HollowEcho(Level level, BlockPos stampedAt, int range, Optional<BoundingBox> onlyArea, int gritReturned) {
    private static final int MOST_BLOCKS_CHECKED_WHEN_DIGGING = 2048;
    private static final int MOST_BLOCKS_CHECKED_ON_ARRIVAL = 16384;

    public boolean isAnsweredByDigging(ServerPlayer player, BlockPos dugPos) {
        if (player.level() != level || !dugPos.closerThan(stampedAt, range) || GroundScan.isOpen(level, dugPos)) {
            return false;
        }
        return Direction.stream().map(dugPos::relative)
                .anyMatch(beside -> wasSensed(beside) && isRoomWithout(bodyOf(player), beside,
                        new HashSet<>(Set.of(dugPos)), MOST_BLOCKS_CHECKED_WHEN_DIGGING));
    }

    public boolean isAnsweredByArriving(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        return player.level() == level && feet.closerThan(stampedAt, range) && wasSensed(feet)
                && isRoomWithout(Set.of(stampedAt, stampedAt.above()), feet, new HashSet<>(),
                        MOST_BLOCKS_CHECKED_ON_ARRIVAL);
    }

    private boolean wasSensed(BlockPos hollow) {
        return onlyArea.map(area -> area.isInside(hollow)).orElse(true) && GroundScan.isHollow(level, hollow);
    }

    private static Set<BlockPos> bodyOf(ServerPlayer player) {
        return Set.copyOf(List.of(player.blockPosition(), BlockPos.containing(player.getEyePosition())));
    }

    private boolean isRoomWithout(Set<BlockPos> unwantedBlocks, BlockPos hollow, Set<BlockPos> visited,
                                  int mostBlocksChecked) {
        List<BlockPos> room = new ArrayList<>(List.of(hollow));
        visited.add(hollow);
        for (int next = 0; next < room.size() && room.size() < mostBlocksChecked; next++) {
            if (unwantedBlocks.contains(room.get(next))) {
                return false;
            }
            Direction.stream().map(room.get(next)::relative)
                    .filter(beside -> GroundScan.isOpen(level, beside) && visited.add(beside))
                    .forEach(room::add);
        }
        return room.size() >= GroundScan.FEWEST_BLOCKS_IN_A_ROOM;
    }
}
