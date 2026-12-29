package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.silvertide.pa_reverie.ability.BackfillAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class BackfillJob {
    private static final int BLOCKS_PER_SECOND = 30;
    private static final int TICKS_WITHOUT_PLACING_BEFORE_IT_COUNTS_AS_OVER = 4;
    public static final int TICKS_TO_TAKE_IT_BACK = 600;
    private static final int TICKS_PER_SECOND = 20;
    private static final double SLOWEST_WALK_SQR = 0.0001;
    private static final Set<Block> EARTH_THAT_GRASS_SPREADS_BETWEEN =
            Set.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.MYCELIUM);
    private static boolean placingABlock;

    private record PlacedEarth(BlockPos pos, Block earth, BlockState replaced, ItemStack spent) {
    }

    private final ServerLevel level;
    private final BackfillPlan plan;
    private final boolean isPillar;
    private final List<BlockPos> blocks;
    private final GritPayment payment = new GritPayment();
    private final int serverTickStarted;
    private final List<PlacedEarth> placed = new ArrayList<>();
    private Item earth;
    private int nextIndex;
    private int ticksSpentPlacing;
    private int serverTickOfLastTry;
    private boolean takenBack;
    private boolean ranOut;
    private final List<BlockPos> skippedForAnEntity = new ArrayList<>();
    private boolean hasRetriedSkippedBlocks;

    public BackfillJob(ServerPlayer player, BackfillPlan plan) {
        this.level = player.serverLevel();
        this.plan = plan;
        this.isPillar = plan.shape() == BackfillPlan.Shape.PILLAR;
        this.blocks = new ArrayList<>(plan.blocks());
        this.serverTickStarted = player.server.getTickCount();
    }

    public static boolean isPlacingABlock() {
        return placingABlock;
    }

    public boolean placeNextBlocks(ServerPlayer player) {
        if (takenBack || !hasBlocksLeftToPlace() || !player.isAlive() || !player.mayBuild()
                || player.serverLevel() != level || hasLeftTheSurveyBehind(player)) {
            return false;
        }
        int blocksPlacedBefore = placed.size();
        int blocksToPlaceNow = plan.shape() == BackfillPlan.Shape.LANDING ? blocks.size()
                : blocksPlacedAfter(ticksSpentPlacing + 1) - blocksPlacedAfter(ticksSpentPlacing);
        ticksSpentPlacing++;
        while (hasBlocksLeftToPlace() && placed.size() < blocksPlacedBefore + blocksToPlaceNow) {
            tryNextBlock(player);
        }
        if (placed.size() > blocksPlacedBefore) {
            playPlaceSound();
            if (isPillar) {
                player.teleportTo(player.getX(), placed.getLast().pos().getY() + 1, player.getZ());
            }
        }
        if (isFill() && !hasBlocksLeftToPlace() && hasPlacedSomething()) {
            if (!skippedForAnEntity.isEmpty() && !hasRetriedSkippedBlocks) {
                hasRetriedSkippedBlocks = true;
                blocks.addAll(skippedForAnEntity);
                skippedForAnEntity.clear();
            } else if (!ranOut) {
                restoreTheGround(player);
            }
        }
        return hasBlocksLeftToPlace();
    }

    private boolean isFill() {
        return plan.shape() == BackfillPlan.Shape.FILL;
    }

    private boolean hasLeftTheSurveyBehind(ServerPlayer player) {
        return isFill() && !ReverieAbilities.GRIT.get().surveys().surveyToBackfill(player).equals(plan.surveyToFill());
    }

    private static int blocksPlacedAfter(int ticks) {
        return ticks * BLOCKS_PER_SECOND / TICKS_PER_SECOND;
    }

    private void tryNextBlock(ServerPlayer player) {
        serverTickOfLastTry = player.server.getTickCount();
        if (isPillar && hasSteppedOffThePillar(player)) {
            stopPlacing();
            return;
        }
        ItemStack stack = nextEarth(player);
        if (stack.isEmpty() || !payment.canPay(player, BackfillAbility.gritPerBlock(player))) {
            ranOut = Stream.concat(blocks.stream().skip(nextIndex), skippedForAnEntity.stream())
                    .anyMatch(pos -> !mustBeSpared(player, pos));
            stopPlacing();
            return;
        }
        BlockPos pos = blocks.get(nextIndex++);
        if (placeIfAllowed(player, pos, stack)) {
            return;
        }
        if (isPillar) {
            stopPlacing();
        } else if (wouldBuryAnEntity(player, pos)) {
            skippedForAnEntity.add(pos);
        }
    }

    private boolean hasSteppedOffThePillar(ServerPlayer player) {
        BlockPos next = blocks.get(nextIndex);
        return !player.blockPosition().atY(next.getY()).equals(next);
    }

    private void restoreTheGround(ServerPlayer player) {
        double shareRefunded = player.getAttributeValue(ReverieAttributes.BACKFILL_RESTORATION);
        if (shareRefunded <= 0) {
            return;
        }
        placed.stream()
                .filter(block -> block.earth() == Blocks.DIRT && level.getBlockState(block.pos()).is(Blocks.DIRT)
                        && isUnderOpenSky(block.pos()))
                .forEach(block -> level.setBlockAndUpdate(block.pos(), Blocks.GRASS_BLOCK.defaultBlockState()));
        int gritRefunded = payment.refund(player, shareRefunded);
        if (gritRefunded > 0) {
            AbilityAPI.showMessage(player,
                    Component.translatable("message.pa_reverie.backfill_restored", gritRefunded));
        }
    }

    private boolean isUnderOpenSky(BlockPos pos) {
        return level.canSeeSky(pos.above()) && !level.getBlockState(pos.above()).canOcclude();
    }

    public boolean canBecomeACauseway(ServerPlayer player) {
        return plan.shape() == BackfillPlan.Shape.BRIDGE && causewayTicks(player) > 0;
    }

    private static int causewayTicks(ServerPlayer player) {
        return (int) (player.getAttributeValue(ReverieAttributes.BACKFILL_CAUSEWAY) * TICKS_PER_SECOND);
    }

    public boolean canCausewayGrow(ServerPlayer player) {
        return !takenBack && !ranOut && player.isAlive() && player.serverLevel() == level
                && !player.isShiftKeyDown() && player.server.getTickCount() - serverTickStarted <= causewayTicks(player);
    }

    public List<BlockPos> growCauseway(ServerPlayer player) {
        if (!player.onGround()
                || player.getKnownMovement().horizontalDistanceSqr() < SLOWEST_WALK_SQR || !isHoldingUp(player)) {
            return List.of();
        }
        int blocksPlacedBefore = placed.size();
        List<BlockPos> stepsNotTriedYet = BackfillPlan.nextStepsOfACauseway(player).stream()
                .filter(pos -> !blocks.subList(0, nextIndex).contains(pos)).toList();
        if (stepsNotTriedYet.isEmpty()) {
            return List.of();
        }
        blocks.addAll(nextIndex, stepsNotTriedYet);
        int indexAfterTheseSteps = nextIndex + stepsNotTriedYet.size();
        while (nextIndex < indexAfterTheseSteps) {
            tryNextBlock(player);
        }
        if (placed.size() > blocksPlacedBefore) {
            playPlaceSound();
        }
        return placed.stream().skip(blocksPlacedBefore).map(PlacedEarth::pos).toList();
    }

    public boolean isHoldingUp(ServerPlayer player) {
        BlockPos ground = player.getOnPos();
        return !takenBack && player.serverLevel() == level
                && placed.stream().anyMatch(block -> block.pos().equals(ground) && isStillThere(block));
    }

    private boolean hasBlocksLeftToPlace() {
        return nextIndex < blocks.size();
    }

    private void stopPlacing() {
        nextIndex = blocks.size();
        skippedForAnEntity.clear();
    }

    public boolean hasPlacedSomething() {
        return !placed.isEmpty();
    }

    public boolean isStillPlacing(ServerPlayer player) {
        return !takenBack && hasBlocksLeftToPlace()
                && player.server.getTickCount() - serverTickOfLastTry <= TICKS_WITHOUT_PLACING_BEFORE_IT_COUNTS_AS_OVER;
    }

    private ItemStack nextEarth(ServerPlayer player) {
        if (earth == null || CarriedEarth.stackOf(player, earth).isEmpty()) {
            earth = CarriedEarth.offhandOrMostCarried(player, plan.mayUseFallingEarth()).orElse(null);
        }
        return earth == null ? ItemStack.EMPTY : CarriedEarth.stackOf(player, earth).orElse(ItemStack.EMPTY);
    }

    private boolean placeIfAllowed(ServerPlayer player, BlockPos pos, ItemStack stack) {
        Block block = ((BlockItem) stack.getItem()).getBlock();
        if (mustBeSpared(player, pos) || wouldFall(block, pos)) {
            return false;
        }
        BlockSnapshot replaced = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
        if (isPlacementRefused(player, replaced)) {
            replaced.restore();
            return false;
        }
        ItemStack spent = player.isCreative() ? ItemStack.EMPTY : stack.split(1);
        payment.pay(player, BackfillAbility.gritPerBlock(player));
        placed.add(new PlacedEarth(pos, block, replaced.getState(), spent));
        return true;
    }

    private boolean mustBeSpared(ServerPlayer player, BlockPos pos) {
        return !BackfillPlan.canBeFilled(player, pos) || wouldBuryAnEntity(player, pos)
                || AbilityAPI.isKeptOutByAStructureAt(player, ReverieAbilities.BACKFILL.get(), pos);
    }

    private boolean wouldBuryAnEntity(ServerPlayer player, BlockPos pos) {
        Entity mayStandInTheWay = isPillar ? player : null;
        int bottom = plan.surveyToFill().map(BoundingBox::minY).orElse(pos.getY());
        return !level.isUnobstructed(mayStandInTheWay, Shapes.create(AABB.encapsulatingFullBlocks(pos.atY(bottom), pos)));
    }

    private boolean wouldFall(Block block, BlockPos pos) {
        return block instanceof Fallable && FallingBlock.isFree(level.getBlockState(pos.below()));
    }

    private boolean isPlacementRefused(ServerPlayer player, BlockSnapshot replaced) {
        placingABlock = true;
        try {
            return EventHooks.onBlockPlace(player, replaced, Direction.UP);
        } finally {
            placingABlock = false;
        }
    }

    private void playPlaceSound() {
        PlacedEarth last = placed.getLast();
        SoundType sound = last.earth().defaultBlockState().getSoundType(level, last.pos(), null);
        level.playSound(null, last.pos(), sound.getPlaceSound(), SoundSource.BLOCKS,
                sound.getVolume(), sound.getPitch());
    }

    public boolean canBeTakenBackByAimingAt(ServerPlayer player, @Nullable BlockPos aimedAt) {
        return !takenBack && player.serverLevel() == level
                && player.server.getTickCount() - serverTickOfLastTry <= TICKS_TO_TAKE_IT_BACK
                && placed.stream().anyMatch(block -> block.pos().equals(aimedAt) && isStillThere(block));
    }

    public void takeBack(ServerPlayer player) {
        takenBack = true;
        playPlaceSound();
        int blocksTakenBack = 0;
        for (PlacedEarth block : placed.reversed()) {
            if (isStillThere(block) && level.mayInteract(player, block.pos())) {
                PlacedBlocks.forget(level, block.pos());
                level.setBlock(block.pos(), block.replaced().getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
                player.getInventory().placeItemBackInInventory(block.spent());
                blocksTakenBack++;
            }
        }
        payment.refund(player, (double) blocksTakenBack / placed.size());
    }

    private boolean isStillThere(PlacedEarth block) {
        return level.isLoaded(block.pos()) && PlacedBlocks.isPlaced(level, block.pos())
                && isSameEarth(block.earth(), level.getBlockState(block.pos()).getBlock());
    }

    private static boolean isSameEarth(Block placedEarth, Block earthNow) {
        return placedEarth == earthNow || EARTH_THAT_GRASS_SPREADS_BETWEEN.contains(placedEarth)
                && EARTH_THAT_GRASS_SPREADS_BETWEEN.contains(earthNow);
    }
}
