package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

import java.util.List;
import java.util.Optional;

public final class BurrowPocket {
    static final TagKey<Block> SPARED_BLOCKS =
            TagKey.create(Registries.BLOCK, PAReverie.id("burrow_pocket_spares"));

    private BurrowPocket() {
    }

    public static Optional<Vec3> digDryPocket(ServerPlayer player, Vec3 feet) {
        boolean wouldFlood = blocksOfPocketAt(feet).stream()
                .anyMatch(pos -> PlayerBlockBreaker.holdsBackFluid(player.serverLevel(), pos));
        return wouldFlood ? Optional.empty() : digPocketThatMayFlood(player, feet);
    }

    public static Optional<Vec3> digPocketThatMayFlood(ServerPlayer player, Vec3 feet) {
        ServerLevel level = player.serverLevel();
        BlockPos feetBlock = BlockPos.containing(feet);
        List<BlockPos> pocket = blocksOfPocketAt(feet);
        if (!fitsInAPocket(player) || canFall(level, feetBlock.above(2)) || !hasFirmFloor(level, feetBlock.below())
                || !pocket.stream().allMatch(pos -> isOpen(level, pos) || mayDig(player, pos))) {
            return Optional.empty();
        }
        boolean isDugOut = pocket.stream().allMatch(pos -> isOpen(level, pos) || digOut(player, pos));
        return isDugOut ? Optional.of(feetBlock.getBottomCenter()) : Optional.empty();
    }

    public static List<BlockPos> blocksOfPocketAt(Vec3 feet) {
        BlockPos feetBlock = BlockPos.containing(feet);
        return List.of(feetBlock, feetBlock.above());
    }

    private static boolean fitsInAPocket(ServerPlayer player) {
        EntityDimensions body = player.getDimensions(Pose.STANDING);
        return body.height() <= 2 && body.width() <= 1;
    }

    private static boolean digOut(ServerPlayer player, BlockPos pos) {
        if (PlayerBlockBreaker.destroyAsPlayerSparingTheTool(player, pos, false)) {
            ReverieAbilities.GRIT.get().surveys().countBlockThatPaysNoBonus(player, pos);
        }
        return isOpen(player.serverLevel(), pos);
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean hasFirmFloor(ServerLevel level, BlockPos floor) {
        return !isOpen(level, floor) && !(canFall(level, floor) && isOpen(level, floor.below()));
    }

    private static boolean canFall(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof Fallable;
    }

    private static boolean mayDig(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        return BurrowPath.canBurrowThrough(player, pos)
                && !PlacedBlocks.isPlaced(level, pos)
                && !state.hasBlockEntity()
                && !state.is(SPARED_BLOCKS)
                && Direction.stream().map(pos::relative)
                        .noneMatch(beside -> isLava(level, beside) || mayBreakWithoutSupport(level, beside));
    }

    private static boolean isLava(ServerLevel level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.LAVA);
    }

    private static boolean mayBreakWithoutSupport(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.canBeReplaced() && (isOpen(level, pos) || state.getPistonPushReaction() == PushReaction.DESTROY);
    }
}
