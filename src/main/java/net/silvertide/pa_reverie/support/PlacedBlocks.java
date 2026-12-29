package net.silvertide.pa_reverie.support;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlacedBlocks {
    public static final TagKey<Block> TRACKS_PLACEMENT =
            TagKey.create(Registries.BLOCK, PAReverie.id("tracks_placement"));

    private static final String FELL_FROM_A_PLACED_POSITION = PAReverie.MOD_ID + ":fell_from_a_placed_position";
    private static final String PLACER_OF_FALLING_BLOCK = PAReverie.MOD_ID + ":placer_of_falling_block";
    private static final Set<GlobalPos> positionsToForgetAtEndOfTickIfBlockIsGone = new HashSet<>();
    private static final int MOST_BLOCKS_AWAY_A_STICKY_PISTON_CAN_PULL_A_BLOCK = 14;
    private static final int CHUNKS_AROUND_A_PISTON_HOLDING_BLOCKS_IT_CAN_PULL = 1;
    private static List<BlockPos> placedBlocksThePistonMayMove = List.of();

    private PlacedBlocks() {
    }

    public static void remember(ServerLevel level, BlockPos pos, @Nullable UUID placer) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get()).add(pos.asLong());
        forgetPlacer(chunk, pos);
        if (placer != null) {
            chunk.getData(ReverieAttachments.PLACED_BLOCK_POSITIONS_BY_PLACER.get())
                    .computeIfAbsent(placer, newPlacer -> new LongOpenHashSet()).add(pos.asLong());
        }
        chunk.setUnsaved(true);
    }

    public static void forget(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getExistingData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get()).ifPresent(positions -> {
            if (positions.remove(pos.asLong())) {
                if (positions.isEmpty()) {
                    chunk.removeData(ReverieAttachments.PLACED_BLOCK_POSITIONS.get());
                }
                forgetPlacer(chunk, pos);
                chunk.setUnsaved(true);
            }
        });
    }

    private static void forgetPlacer(LevelChunk chunk, BlockPos pos) {
        chunk.getExistingData(ReverieAttachments.PLACED_BLOCK_POSITIONS_BY_PLACER.get()).ifPresent(byPlacer -> {
            byPlacer.values().forEach(positions -> positions.remove(pos.asLong()));
            byPlacer.values().removeIf(LongOpenHashSet::isEmpty);
            if (byPlacer.isEmpty()) {
                chunk.removeData(ReverieAttachments.PLACED_BLOCK_POSITIONS_BY_PLACER.get());
            }
        });
    }

    @Nullable
    private static UUID placerOf(ServerLevel level, BlockPos pos) {
        return level.getChunkAt(pos).getExistingData(ReverieAttachments.PLACED_BLOCK_POSITIONS_BY_PLACER.get())
                .flatMap(byPlacer -> byPlacer.entrySet().stream()
                        .filter(placed -> placed.getValue().contains(pos.asLong()))
                        .map(Map.Entry::getKey).findFirst())
                .orElse(null);
    }

    public static boolean isPlacedBySomeoneElse(ServerPlayer player, BlockPos pos) {
        return isPlaced(player.serverLevel(), pos) && !player.getUUID().equals(placerOf(player.serverLevel(), pos));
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
            UUID placer = placerOf(level, startPos);
            forget(level, startPos);
            fallingBlock.getPersistentData().putBoolean(FELL_FROM_A_PLACED_POSITION, true);
            if (placer != null) {
                fallingBlock.getPersistentData().putUUID(PLACER_OF_FALLING_BLOCK, placer);
            }
        }
    }

    public static void restorePlacedRecordWhereItLanded(ServerLevel level, FallingBlockEntity fallingBlock) {
        BlockPos landingPos = fallingBlock.blockPosition();
        if (fallingBlock.getRemovalReason() == Entity.RemovalReason.DISCARDED
                && fallingBlock.getPersistentData().getBoolean(FELL_FROM_A_PLACED_POSITION)
                && level.getBlockState(landingPos).is(fallingBlock.getBlockState().getBlock())) {
            CompoundTag data = fallingBlock.getPersistentData();
            remember(level, landingPos, data.hasUUID(PLACER_OF_FALLING_BLOCK) ? data.getUUID(PLACER_OF_FALLING_BLOCK) : null);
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
                            if (canAStickyPistonReach(pistonPos, packedPos)
                                    && level.getBlockState(BlockPos.of(packedPos)).is(TRACKS_PLACEMENT)) {
                                placedBlocksNearby.add(BlockPos.of(packedPos));
                            }
                        })));
        placedBlocksThePistonMayMove = placedBlocksNearby;
    }

    private static boolean canAStickyPistonReach(BlockPos pistonPos, long packedPos) {
        return Math.abs(BlockPos.getX(packedPos) - pistonPos.getX())
                + Math.abs(BlockPos.getY(packedPos) - pistonPos.getY())
                + Math.abs(BlockPos.getZ(packedPos) - pistonPos.getZ())
                <= MOST_BLOCKS_AWAY_A_STICKY_PISTON_CAN_PULL_A_BLOCK;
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
        Map<BlockPos, UUID> placerByOldPosition = new HashMap<>();
        positionsWhoseBlockMoved.forEach(pos -> placerByOldPosition.put(pos, placerOf(level, pos)));
        positionsWhoseBlockMoved.forEach(pos -> forget(level, pos));
        placerByOldPosition.forEach((pos, placer) -> remember(level, pos.relative(directionOfMovement), placer));
    }

    private static boolean wasMovedByPiston(ServerLevel level, BlockPos from, Direction directionOfMovement) {
        return !level.getBlockState(from).is(TRACKS_PLACEMENT)
                && level.getBlockEntity(from.relative(directionOfMovement)) instanceof PistonMovingBlockEntity moving
                && !moving.isSourcePiston()
                && moving.getMovementDirection() == directionOfMovement
                && moving.getMovedState().is(TRACKS_PLACEMENT);
    }
}
