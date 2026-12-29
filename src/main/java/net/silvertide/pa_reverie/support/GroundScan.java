package net.silvertide.pa_reverie.support;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.PAReverie;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public final class GroundScan {
    public static final TagKey<Block> ARCHAEOLOGY_FINDS =
            TagKey.create(Registries.BLOCK, PAReverie.id("archaeology_finds"));
    static final int FEWEST_BLOCKS_IN_A_ROOM = 8;
    private static final int BRIGHTEST_SKY_LIGHT_UNDERGROUND = 3;
    private static final int MOST_EDGES = 10_000;
    private static final byte UNKNOWN = 0;
    private static final byte SOLID = 1;
    private static final byte UNCHECKED_HOLLOW = 2;
    private static final byte PLAYERS_ROOM = 3;
    private static final byte OTHER_ROOM = 4;
    private static final byte LAVA = 5;

    public enum Feature {
        PLAYERS_ROOM(GroundScan.PLAYERS_ROOM),
        OTHER_ROOM(GroundScan.OTHER_ROOM),
        LAVA(GroundScan.LAVA);

        private final byte cell;

        Feature(byte cell) {
            this.cell = cell;
        }
    }

    public record Edge(Feature feature, Direction.Axis axis, BlockPos start, int length, double distanceFromCenter) {
    }

    public record Result(List<Edge> edges, List<BlockPos> finds, int otherRooms, BlockPos nearestInOtherRooms,
                         Predicate<BlockPos> isInAnotherRoom) {
    }

    private final Vec3 center;
    private final BlockPos lowestCorner;
    private final int size;
    private final byte[] cells;
    private final List<BlockPos> finds = new ArrayList<>();
    private int otherRooms;
    private BlockPos nearestInOtherRooms;

    private GroundScan(BlockPos center, int range) {
        this.center = center.getCenter();
        int rangeWithUnknownRim = range + 1;
        lowestCorner = center.offset(-rangeWithUnknownRim, -rangeWithUnknownRim, -rangeWithUnknownRim);
        size = 2 * rangeWithUnknownRim + 1;
        cells = new byte[size * size * size];
    }

    public static Result around(Level level, BlockPos center, int range, boolean sensesLava,
                                Optional<BoundingBox> onlyArea, List<BoundingBox> hiddenAreas) {
        GroundScan scan = new GroundScan(center, range);
        scan.readBlocks(level, center, range, sensesLava, onlyArea);
        hiddenAreas.forEach(scan::forgetBlocksIn);
        scan.keepOnlyRooms(scan.indexOf(center), scan.indexOf(center.above()));
        List<Edge> edges = new ArrayList<>();
        for (Feature feature : Feature.values()) {
            for (Direction.Axis axis : Direction.Axis.VALUES) {
                scan.addEdgesAlong(axis, feature, edges);
            }
        }
        List<Edge> edgesInDrawingOrder = edges.stream()
                .sorted(Comparator.comparing((Edge edge) -> edge.feature() == Feature.PLAYERS_ROOM)
                        .thenComparingDouble(Edge::distanceFromCenter))
                .limit(MOST_EDGES)
                .sorted(Comparator.comparing(Edge::feature))
                .toList();
        return new Result(edgesInDrawingOrder, scan.finds, scan.otherRooms, scan.nearestInOtherRooms,
                scan::isInAnotherRoom);
    }

    private void readBlocks(Level level, BlockPos center, int range, boolean sensesLava,
                            Optional<BoundingBox> onlyArea) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -range, -range),
                center.offset(range, range, range))) {
            if (pos.distSqr(center) > range * range || !level.isLoaded(pos)
                    || onlyArea.isPresent() && !onlyArea.get().isInside(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(ARCHAEOLOGY_FINDS)) {
                finds.add(pos.immutable());
            }
            cells[indexOf(pos)] = sensesLava && state.getFluidState().is(FluidTags.LAVA) ? LAVA
                    : kindOf(level, pos, state);
        }
    }

    private void forgetBlocksIn(BoundingBox area) {
        finds.removeIf(area::isInside);
        for (int x = firstCellIn(area.minX(), lowestCorner.getX()); x <= lastCellIn(area.maxX(), lowestCorner.getX()); x++) {
            for (int y = firstCellIn(area.minY(), lowestCorner.getY()); y <= lastCellIn(area.maxY(), lowestCorner.getY()); y++) {
                for (int z = firstCellIn(area.minZ(), lowestCorner.getZ()); z <= lastCellIn(area.maxZ(), lowestCorner.getZ()); z++) {
                    cells[indexOf(lowestCorner.offset(x, y, z))] = UNKNOWN;
                }
            }
        }
    }

    private static int firstCellIn(int lowest, int lowestInScan) {
        return Math.max(0, lowest - lowestInScan);
    }

    private int lastCellIn(int highest, int lowestInScan) {
        return Math.min(size - 1, highest - lowestInScan);
    }

    private boolean isInAnotherRoom(BlockPos pos) {
        BlockPos cell = pos.subtract(lowestCorner);
        return Math.min(cell.getX(), Math.min(cell.getY(), cell.getZ())) >= 0
                && Math.max(cell.getX(), Math.max(cell.getY(), cell.getZ())) < size
                && cells[indexOf(pos)] == OTHER_ROOM;
    }

    static boolean isHollow(Level level, BlockPos pos) {
        return isOpen(level, pos) && isUnderground(level, pos);
    }

    static boolean isOpen(Level level, BlockPos pos) {
        return level.isLoaded(pos) && isOpen(level, pos, level.getBlockState(pos));
    }

    private static boolean isOpen(Level level, BlockPos pos, BlockState state) {
        return state.getFluidState().isEmpty() && !isWall(level, pos, state);
    }

    private static byte kindOf(Level level, BlockPos pos, BlockState state) {
        if (!isOpen(level, pos, state)) {
            return SOLID;
        }
        return isUnderground(level, pos) ? UNCHECKED_HOLLOW : UNKNOWN;
    }

    private static boolean isWall(Level level, BlockPos pos, BlockState state) {
        return !state.getCollisionShape(level, pos).isEmpty()
                && (state.blocksMotion() || state.getBlock().hasDynamicShape());
    }

    private static boolean isUnderground(Level level, BlockPos pos) {
        return !hasVoidAllAround(level.dimensionType())
                && pos.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())
                && level.getBrightness(LightLayer.SKY, pos) <= BRIGHTEST_SKY_LIGHT_UNDERGROUND;
    }

    private static boolean hasVoidAllAround(DimensionType dimension) {
        return !dimension.hasSkyLight() && !dimension.hasCeiling();
    }

    private void keepOnlyRooms(int cellAtPlayersFeet, int cellAtPlayersHead) {
        for (int cell = 0; cell < cells.length; cell++) {
            if (cells[cell] == UNCHECKED_HOLLOW) {
                IntArrayList connected = markConnectedAsOtherRoom(cell);
                if (connected.size() < FEWEST_BLOCKS_IN_A_ROOM) {
                    connected.forEach(tooSmall -> cells[tooSmall] = UNKNOWN);
                } else if (connected.contains(cellAtPlayersFeet) || connected.contains(cellAtPlayersHead)) {
                    connected.forEach(inPlayersRoom -> cells[inPlayersRoom] = PLAYERS_ROOM);
                } else {
                    otherRooms++;
                    connected.forEach(this::rememberIfNearest);
                }
            }
        }
    }

    private void rememberIfNearest(int cell) {
        BlockPos pos = lowestCorner.offset(cell / strideAlong(Direction.Axis.X), cell / size % size, cell % size);
        if (nearestInOtherRooms == null
                || pos.distToCenterSqr(center) < nearestInOtherRooms.distToCenterSqr(center)) {
            nearestInOtherRooms = pos;
        }
    }

    private IntArrayList markConnectedAsOtherRoom(int firstCell) {
        IntArrayList connected = IntArrayList.of(firstCell);
        cells[firstCell] = OTHER_ROOM;
        for (int next = 0; next < connected.size(); next++) {
            for (Direction.Axis axis : Direction.Axis.VALUES) {
                addIfHollow(connected.getInt(next) - strideAlong(axis), connected);
                addIfHollow(connected.getInt(next) + strideAlong(axis), connected);
            }
        }
        return connected;
    }

    private void addIfHollow(int cell, IntArrayList connected) {
        if (cells[cell] == UNCHECKED_HOLLOW) {
            cells[cell] = OTHER_ROOM;
            connected.add(cell);
        }
    }

    private void addEdgesAlong(Direction.Axis axis, Feature feature, List<Edge> edges) {
        BlockPos.MutableBlockPos start = new BlockPos.MutableBlockPos();
        for (int first = 1; first < size; first++) {
            for (int second = 1; second < size; second++) {
                int runLength = 0;
                for (int along = 0; along < size; along++) {
                    switch (axis) {
                        case X -> start.set(along, first, second);
                        case Y -> start.set(first, along, second);
                        case Z -> start.set(first, second, along);
                    }
                    if (isWhereWallsMeet(axis, feature.cell, start.getX() * strideAlong(Direction.Axis.X)
                            + start.getY() * strideAlong(Direction.Axis.Y) + start.getZ())) {
                        runLength++;
                    } else if (runLength > 0) {
                        edges.add(edgeEndingAt(feature, lowestCorner.offset(start), axis, runLength));
                        runLength = 0;
                    }
                }
            }
        }
    }

    private Edge edgeEndingAt(Feature feature, BlockPos end, Direction.Axis axis, int length) {
        BlockPos start = end.relative(axis, -length);
        Vec3 middle = Vec3.atLowerCornerOf(start).add(Vec3.atLowerCornerOf(end)).scale(0.5);
        return new Edge(feature, axis, start, length, middle.distanceTo(center));
    }

    private boolean isWhereWallsMeet(Direction.Axis axis, byte inside, int cell) {
        int firstStride = strideAlong(axis == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X);
        int secondStride = strideAlong(axis == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z);
        int beforeInFirst = cell - firstStride;
        int beforeInSecond = cell - secondStride;
        int beforeInBoth = beforeInFirst - secondStride;
        return (isWallBetween(beforeInFirst, cell, inside) || isWallBetween(beforeInBoth, beforeInSecond, inside))
                && (isWallBetween(beforeInSecond, cell, inside) || isWallBetween(beforeInBoth, beforeInFirst, inside));
    }

    private boolean isWallBetween(int cell, int otherCell, byte inside) {
        return cells[cell] != UNKNOWN && cells[otherCell] != UNKNOWN
                && (cells[cell] == inside) != (cells[otherCell] == inside);
    }

    private int indexOf(BlockPos pos) {
        BlockPos cell = pos.subtract(lowestCorner);
        return cell.getX() * strideAlong(Direction.Axis.X) + cell.getY() * strideAlong(Direction.Axis.Y) + cell.getZ();
    }

    private int strideAlong(Direction.Axis axis) {
        return switch (axis) {
            case X -> size * size;
            case Y -> size;
            case Z -> 1;
        };
    }
}
