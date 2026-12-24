package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.silvertide.pa_reverie.config.ServerConfigs;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class BackfillJob {
    public static final int TICKS_BETWEEN_WAVES = 2;
    private static final int BLOCKS_PER_WAVE = 16;
    private static final int TICKS_TO_TAKE_IT_BACK = 600;
    private static boolean placingABlock;

    private record PlacedEarth(BlockPos pos, Block earth, BlockState replaced, ItemStack spent) {
    }

    private final ServerLevel level;
    private final BackfillPlan plan;
    private final GritPayment payment;
    private final int serverTickStarted;
    private final List<PlacedEarth> placed = new ArrayList<>();
    private Item earth;
    private int nextIndex;
    private boolean takenBack;

    public BackfillJob(ServerPlayer player, BackfillPlan plan) {
        this.level = player.serverLevel();
        this.plan = plan;
        this.payment = new GritPayment(ServerConfigs.BACKFILL_GRIT_PER_BLOCK.get());
        this.serverTickStarted = player.server.getTickCount();
    }

    public static boolean isPlacingABlock() {
        return placingABlock;
    }

    public boolean placeFirstWaveLiftingThePlayer(ServerPlayer player) {
        boolean blocksRemain = placeWave(player, plan.surveyToFill().isPresent() ? null : player);
        liftOutOfTheEarth(player);
        return blocksRemain;
    }

    public boolean placeNextWave(ServerPlayer player) {
        return placeWave(player, null);
    }

    private boolean placeWave(ServerPlayer player, @Nullable Entity mayStandInTheWay) {
        if (takenBack || !player.isAlive() || player.serverLevel() != level) {
            return false;
        }
        int blocksPlacedBefore = placed.size();
        for (int i = 0; i < BLOCKS_PER_WAVE && nextIndex < plan.blocks().size(); i++) {
            ItemStack stack = nextEarth(player);
            if (stack.isEmpty() || !payment.canPayForABlock(player)) {
                nextIndex = plan.blocks().size();
                break;
            }
            placeIfAllowed(player, plan.blocks().get(nextIndex++), stack, mayStandInTheWay);
        }
        if (placed.size() > blocksPlacedBefore) {
            playPlaceSound();
        }
        return nextIndex < plan.blocks().size();
    }

    private ItemStack nextEarth(ServerPlayer player) {
        if (earth == null || CarriedEarth.stackOf(player, earth).isEmpty()) {
            earth = CarriedEarth.offhandOrMostCarried(player, plan.mayUseFallingEarth()).orElse(null);
        }
        return earth == null ? ItemStack.EMPTY : CarriedEarth.stackOf(player, earth).orElse(ItemStack.EMPTY);
    }

    private void placeIfAllowed(ServerPlayer player, BlockPos pos, ItemStack stack,
                                @Nullable Entity mayStandInTheWay) {
        if (!BackfillPlan.canBeFilled(level, pos) || !player.mayBuild() || !level.mayInteract(player, pos)
                || !level.isUnobstructed(mayStandInTheWay, Shapes.block().move(pos.getX(), pos.getY(), pos.getZ()))) {
            return;
        }
        BlockSnapshot replaced = BlockSnapshot.create(level.dimension(), level, pos);
        Block block = ((BlockItem) stack.getItem()).getBlock();
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
        if (isPlacementRefused(player, replaced)) {
            replaced.restore();
            return;
        }
        ItemStack spent = player.isCreative() ? ItemStack.EMPTY : stack.split(1);
        payment.payForABlock(player);
        placed.add(new PlacedEarth(pos, block, replaced.getState(), spent));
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

    private void liftOutOfTheEarth(ServerPlayer player) {
        for (int blocksUp = 1; blocksUp <= placed.size() && !level.noCollision(player); blocksUp++) {
            if (level.noCollision(player, player.getBoundingBox().move(0, blocksUp, 0))) {
                player.teleportTo(player.getX(), Math.floor(player.getY()) + blocksUp, player.getZ());
            }
        }
    }

    public boolean canBeTakenBackByAimingAt(ServerPlayer player, @Nullable BlockPos aimedAt) {
        return !takenBack && player.serverLevel() == level
                && player.server.getTickCount() - serverTickStarted <= TICKS_TO_TAKE_IT_BACK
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
        return level.isLoaded(block.pos()) && level.getBlockState(block.pos()).is(block.earth())
                && PlacedBlocks.isPlaced(level, block.pos());
    }
}
