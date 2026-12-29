package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;

public final class ProtectedStructures {

    private ProtectedStructures() {
    }

    public static List<BoundingBox> piecesKeepingOut(ServerPlayer player, Ability ability, BlockPos center, int range) {
        ServerLevel level = player.serverLevel();
        BoundingBox inRange = new BoundingBox(center).inflatedBy(range);
        return inRange.intersectingChunks()
                .filter(chunk -> level.hasChunk(chunk.x, chunk.z))
                .flatMap(chunk -> level.structureManager().startsForStructure(chunk, structure -> true).stream())
                .distinct()
                .flatMap(start -> start.getPieces().stream())
                .map(StructurePiece::getBoundingBox)
                .filter(piece -> piece.intersects(inRange)
                        && AbilityAPI.isKeptOutByAStructureAt(player, ability, nearestPosIn(piece, center)))
                .toList();
    }

    private static BlockPos nearestPosIn(BoundingBox box, BlockPos pos) {
        return new BlockPos(Math.clamp(pos.getX(), box.minX(), box.maxX()),
                Math.clamp(pos.getY(), box.minY(), box.maxY()),
                Math.clamp(pos.getZ(), box.minZ(), box.maxZ()));
    }
}
