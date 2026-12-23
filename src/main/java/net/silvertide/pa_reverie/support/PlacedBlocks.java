package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAttachments;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PlacedBlocks {
    public static final TagKey<Block> TRACKS_PLACEMENT =
            TagKey.create(Registries.BLOCK, PAReverie.id("tracks_placement"));

    private static final String FELL_FROM_A_PLACED_POSITION = PAReverie.MOD_ID + ":fell_from_a_placed_position";
    private static final Set<GlobalPos> positionsToForgetAtEndOfTickIfBlockIsGone = new HashSet<>();
    private static final int MOST_BLOCKS_AWAY_A_STICKY_PISTON_CAN_PULL_A_BLOCK = 14;
    private static final int CHUNKS_AROUND_A_PISTON_HOLDING_BLOCKS_IT_CAN_PULL = 1;
    private static List<BlockPos> placedBlocksThePistonMayMove = List.of();

    private PlacedBlocks() {
    }

    public static void remember(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get()).add(pos.asLong());
        chunk.setUnsaved(true);
    }

    public static void forget(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getExistingData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get()).ifPresent(positions -> {
            if (positions.remove(pos.asLong())) {
                if (positions.isEmpty()) {
                    chunk.removeData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get());
                }
                chunk.setUnsaved(true);
            }
        });
    }

    public static boolean isPlaced(ServerLevel level, BlockPos pos) {
        return level.getChunkAt(pos).getExistingData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get())
                .map(positions -> positions.contains(pos.asLong()))
                .orElse(false);
    }

    public static void forgetAtEndOfTickIfBlockIsGone(ServerLevel level, BlockPos pos) {
        positionsToForgetAtEndOfTickIfBlockIsGone.add(GlobalPos.of(level.dimension(), pos.immutable()));
    }

    public static void forgetPositionsWhoseBlockIsGone(MinecraftServer server) {
        for (GlobalPos position : positionsToForgetAtEndOfTickIfBlockIsGone) {
            ServerLevel level = server.getLevel(position.dimension());
            if (level != null && level.isLoaded(position.pos())) {
                BlockState state = level.getBlockState(position.pos());
                if (!state.is(TRACKS_PLACEMENT) && !state.is(Blocks.MOVING_PISTON)) {
                    forget(level, position.pos());
                }
            }
        }
        positionsToForgetAtEndOfTickIfBlockIsGone.clear();
    }

    public static void carryPlacedRecordIntoFall(ServerLevel level, FallingBlockEntity fallingBlock) {
        BlockPos startPos = fallingBlock.blockPosition();
        if (fallingBlock.getBlockState().is(TRACKS_PLACEMENT) && isPlaced(level, startPos)) {
            forget(level, startPos);
            fallingBlock.getPersistentData().putBoolean(FELL_FROM_A_PLACED_POSITION, true);
        }
    }

    public static void restorePlacedRecordWhereItLanded(ServerLevel level, FallingBlockEntity fallingBlock) {
        BlockPos landingPos = fallingBlock.blockPosition();
        if (fallingBlock.getRemovalReason() == Entity.RemovalReason.DISCARDED
                && fallingBlock.getPersistentData().getBoolean(FELL_FROM_A_PLACED_POSITION)
                && level.getBlockState(landingPos).is(fallingBlock.getBlockState().getBlock())) {
            remember(level, landingPos);
        }
    }

    public static void notePlacedBlocksAStickyPistonMayPull(ServerLevel level, BlockPos pistonPos,
                                                            Direction pistonFacing) {
        BlockPos firstPulledPos = pistonPos.relative(pistonFacing, 2);
        if (!level.getBlockState(firstPulledPos).isStickyBlock()) {
            notePlacedBlocksAPistonWillMove(level, List.of(firstPulledPos));
            return;
        }
        List<BlockPos> placedBlocksNearby = new ArrayList<>();
        ChunkPos.rangeClosed(new ChunkPos(pistonPos), CHUNKS_AROUND_A_PISTON_HOLDING_BLOCKS_IT_CAN_PULL)
                .filter(chunkPos -> level.hasChunk(chunkPos.x, chunkPos.z))
                .forEach(chunkPos -> level.getChunk(chunkPos.x, chunkPos.z)
                        .getExistingData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get())
                        .ifPresent(positions -> positions.forEach(packedPos -> {
                            BlockPos pos = BlockPos.of(packedPos);
                            if (pos.distManhattan(pistonPos) <= MOST_BLOCKS_AWAY_A_STICKY_PISTON_CAN_PULL_A_BLOCK
                                    && level.getBlockState(pos).is(TRACKS_PLACEMENT)) {
                                placedBlocksNearby.add(pos);
                            }
                        })));
        placedBlocksThePistonMayMove = placedBlocksNearby;
    }

    public static void notePlacedBlocksAPistonWillMove(ServerLevel level, List<BlockPos> blocksThePistonWillMove) {
        placedBlocksThePistonMayMove = blocksThePistonWillMove.stream()
                .filter(pos -> level.getBlockState(pos).is(TRACKS_PLACEMENT) && isPlaced(level, pos))
                .map(BlockPos::immutable)
                .toList();
    }

    public static void followPlacedBlocksThePistonMoved(ServerLevel level, Direction directionOfMovement) {
        List<BlockPos> positionsWhoseBlockMoved = placedBlocksThePistonMayMove.stream()
                .filter(pos -> wasMovedByPiston(level, pos, directionOfMovement))
                .toList();
        placedBlocksThePistonMayMove = List.of();
        positionsWhoseBlockMoved.forEach(pos -> forget(level, pos));
        positionsWhoseBlockMoved.forEach(pos -> remember(level, pos.relative(directionOfMovement)));
    }

    private static boolean wasMovedByPiston(ServerLevel level, BlockPos from, Direction directionOfMovement) {
        return !level.getBlockState(from).is(TRACKS_PLACEMENT)
                && level.getBlockEntity(from.relative(directionOfMovement)) instanceof PistonMovingBlockEntity moving
                && !moving.isSourcePiston()
                && moving.getMovementDirection() == directionOfMovement
                && moving.getMovedState().is(TRACKS_PLACEMENT);
    }
}
