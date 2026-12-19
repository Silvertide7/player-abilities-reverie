package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

public final class OreVeins {
    private static final String COMMON_TAG_NAMESPACE = "c";
    private static final String ORE_MATERIAL_TAG_PATH_PREFIX = "ores/";

    private OreVeins() {
    }

    public static Predicate<BlockState> sameKindAs(BlockState kind) {
        Block kindBlock = kind.getBlock();
        List<TagKey<Block>> kindMaterialTags = oreMaterialTagsOf(kind);
        return state -> isOfKind(state, kindBlock, kindMaterialTags);
    }

    public static boolean areSameKind(BlockState first, BlockState second) {
        return first.is(second.getBlock()) || isOfKind(first, second.getBlock(), oreMaterialTagsOf(second));
    }

    public static List<BlockPos> oresOfSameKindConnectedTo(ServerLevel level, BlockPos origin, BlockState kind,
                                                           int maxOres) {
        return oresOfSameKindWithin(level, origin, kind, maxOres, 1);
    }

    public static List<BlockPos> oresOfSameKindWithin(ServerLevel level, BlockPos origin, BlockState kind,
                                                      int maxOres, int stepReach) {
        Block kindBlock = kind.getBlock();
        List<TagKey<Block>> kindMaterialTags = oreMaterialTagsOf(kind);
        List<BlockPos> connectedOres = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> frontier = new ArrayDeque<>();
        visited.add(origin);
        frontier.add(origin);
        while (!frontier.isEmpty() && connectedOres.size() < maxOres) {
            BlockPos current = frontier.remove();
            for (BlockPos touching : BlockPos.betweenClosed(current.offset(-stepReach, -stepReach, -stepReach),
                    current.offset(stepReach, stepReach, stepReach))) {
                if (connectedOres.size() >= maxOres) {
                    break;
                }
                BlockPos neighbor = touching.immutable();
                if (visited.add(neighbor) && level.isLoaded(neighbor)
                        && isOfKind(level.getBlockState(neighbor), kindBlock, kindMaterialTags)
                        && !PlacedBlocks.isPlaced(level, neighbor)) {
                    connectedOres.add(neighbor);
                    frontier.add(neighbor);
                }
            }
        }
        return connectedOres;
    }

    private static boolean isOfKind(BlockState state, Block kindBlock, List<TagKey<Block>> kindMaterialTags) {
        if (state.is(kindBlock)) {
            return true;
        }
        for (TagKey<Block> materialTag : kindMaterialTags) {
            if (state.is(materialTag)) {
                return true;
            }
        }
        return false;
    }

    private static List<TagKey<Block>> oreMaterialTagsOf(BlockState state) {
        return state.getTags().filter(OreVeins::isOreMaterialTag).toList();
    }

    private static boolean isOreMaterialTag(TagKey<Block> tag) {
        return tag.location().getNamespace().equals(COMMON_TAG_NAMESPACE)
                && tag.location().getPath().startsWith(ORE_MATERIAL_TAG_PATH_PREFIX);
    }
}
