package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.ability.GlintAbility;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class BoreDig {
    private static final int[] CUT_DISTANCES_FROM_EYE = {1, 2, 3};
    private static final int[] CRACK_STAGE_OF_NEXT_BLOCKS = {7, 3};
    private static final double STONE_HARDNESS = 1.5;
    private static final double DISC_SAMPLE_SPACING = 0.5;
    private static final int CROUCHING_BLOCKS_PER_TICK = 2;
    private static final int DIGGING_TICKS_PER_DURABILITY = 5;
    private static final float FOOD_EXHAUSTION_PER_BLOCK = 0.005f;
    private static final float DRILL_SOUND_VOLUME = 0.6f;
    private static final double LOOK_DOWN_STEEPNESS_THAT_CUTS_BELOW_THE_FEET = 0.5;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final List<double[]> discOffsets;
    private final int standingBlocksPerTick;
    private final double hardestBlockItCanBreak;
    private final boolean deliversToInventory;
    private final boolean deepslateCostsLikeStone;
    private final BlockPos[] crackedPositions = new BlockPos[CRACK_STAGE_OF_NEXT_BLOCKS.length];
    private double budgetLeft;
    private int ticksSpentDigging;
    private boolean finished;

    public BoreDig(ServerPlayer player, int radius, double budget, double hardestBlockItCanBreak,
                   boolean deliversToInventory, boolean deepslateCostsLikeStone) {
        this.player = player;
        this.level = player.serverLevel();
        this.discOffsets = discOffsets(radius);
        this.standingBlocksPerTick = 2 * radius + 1;
        this.budgetLeft = budget;
        this.deepslateCostsLikeStone = deepslateCostsLikeStone;
        this.hardestBlockItCanBreak = hardestBlockItCanBreak;
        this.deliversToInventory = deliversToInventory;
    }

    public boolean isFinished() {
        return finished;
    }

    public void tick() {
        if (finished) {
            return;
        }
        if (!player.getMainHandItem().is(ItemTags.PICKAXES) || player.level() != level) {
            finish();
            return;
        }
        Iterator<BlockPos> cut = cutInFrontOfPlayer().iterator();
        int blocksPerTick = player.isCrouching() ? CROUCHING_BLOCKS_PER_TICK : standingBlocksPerTick;
        int blocksBroken = 0;
        while (blocksBroken < blocksPerTick && cut.hasNext()) {
            BlockPos pos = cut.next();
            BlockState state = level.getBlockState(pos);
            double cost = budgetCost(state, pos);
            if (cost > budgetLeft) {
                finish();
                return;
            }
            if (PlayerBlockBreaker.breakAndDeliverDrops(player, level, pos, state, deliversToInventory)) {
                budgetLeft -= cost;
                blocksBroken++;
            }
        }
        if (blocksBroken > 0) {
            wearPickaxeTirePlayerAndSound(blocksBroken);
        }
        crackTheNextBlocks(cut);
    }

    private double budgetCost(BlockState state, BlockPos pos) {
        double cost = state.getDestroySpeed(level, pos) / STONE_HARDNESS;
        if (deepslateCostsLikeStone && state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return Math.min(cost, 1.0);
        }
        return cost;
    }

    public void finish() {
        finished = true;
        for (int next = 0; next < crackedPositions.length; next++) {
            if (crackedPositions[next] != null) {
                level.destroyBlockProgress(crackBreakerId(next), crackedPositions[next], -1);
                crackedPositions[next] = null;
            }
        }
    }

    private List<BlockPos> cutInFrontOfPlayer() {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f).normalize();
        BlockPos feet = player.blockPosition();
        boolean lookingDown = look.y < -LOOK_DOWN_STEEPNESS_THAT_CUTS_BELOW_THE_FEET;
        Set<BlockPos> cut = new LinkedHashSet<>();
        for (int distance : CUT_DISTANCES_FROM_EYE) {
            Vec3 centre = eye.add(look.scale(distance));
            if (player.isCrouching()) {
                BlockPos aimed = feet.relative(player.getDirection(), distance)
                        .atY(BlockPos.containing(centre).getY());
                cut.add(aimed);
                cut.add(aimed.below());
            } else {
                cut.addAll(discSpiralingFromTheCentre(centre, look));
            }
        }
        List<BlockPos> breakable = new ArrayList<>();
        for (BlockPos pos : cut) {
            if ((lookingDown || pos.getY() >= feet.getY()) && level.isLoaded(pos)
                    && canBreak(level.getBlockState(pos), pos)) {
                breakable.add(pos);
            }
        }
        return breakable;
    }

    private List<BlockPos> discSpiralingFromTheCentre(Vec3 centre, Vec3 look) {
        Vec3 worldUp = Math.abs(look.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 across = look.cross(worldUp).normalize();
        Vec3 up = across.cross(look).normalize();
        Set<BlockPos> disc = new LinkedHashSet<>();
        for (double[] offset : discOffsets) {
            disc.add(BlockPos.containing(centre.add(across.scale(offset[0])).add(up.scale(offset[1]))));
        }
        List<SpiralPlace> spiral = new ArrayList<>();
        for (BlockPos pos : disc) {
            Vec3 fromCentre = Vec3.atCenterOf(pos).subtract(centre);
            double sideways = fromCentre.dot(across);
            double upward = fromCentre.dot(up);
            double angle = Math.atan2(sideways, upward);
            spiral.add(new SpiralPlace(pos, Math.round(Math.hypot(sideways, upward)),
                    angle < 0 ? angle + 2 * Math.PI : angle));
        }
        spiral.sort(Comparator.comparingLong(SpiralPlace::ring)
                .thenComparingDouble(SpiralPlace::clockwiseAngleFromTop));
        return spiral.stream().map(SpiralPlace::pos).toList();
    }

    private record SpiralPlace(BlockPos pos, long ring, double clockwiseAngleFromTop) {
    }

    private boolean canBreak(BlockState state, BlockPos pos) {
        if (state.isAir() || state.is(GlintAbility.GLINT_ORES) || state.is(Blocks.BUDDING_AMETHYST)
                || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || !(state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL))) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness <= hardestBlockItCanBreak
                && player.hasCorrectToolForDrops(state, level, pos)
                && !holdsBackFluid(pos);
    }

    private boolean holdsBackFluid(BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (!level.getFluidState(pos.relative(direction)).isEmpty()) {
                return true;
            }
        }
        BlockPos above = pos.above();
        while (level.getBlockState(above).getBlock() instanceof FallingBlock) {
            above = above.above();
        }
        return !above.equals(pos.above()) && !level.getFluidState(above).isEmpty();
    }

    private void wearPickaxeTirePlayerAndSound(int blocksBroken) {
        player.causeFoodExhaustion(FOOD_EXHAUSTION_PER_BLOCK * blocksBroken);
        if (ticksSpentDigging++ % DIGGING_TICKS_PER_DURABILITY != 0) {
            return;
        }
        player.getMainHandItem().hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS,
                DRILL_SOUND_VOLUME, 0.8f + level.random.nextFloat() * 0.2f);
    }

    private void crackTheNextBlocks(Iterator<BlockPos> upcoming) {
        for (int next = 0; next < crackedPositions.length; next++) {
            BlockPos pos = upcoming.hasNext() ? upcoming.next() : null;
            if (Objects.equals(pos, crackedPositions[next])) {
                continue;
            }
            if (crackedPositions[next] != null) {
                level.destroyBlockProgress(crackBreakerId(next), crackedPositions[next], -1);
            }
            if (pos != null) {
                level.destroyBlockProgress(crackBreakerId(next), pos, CRACK_STAGE_OF_NEXT_BLOCKS[next]);
            }
            crackedPositions[next] = pos;
        }
    }

    private int crackBreakerId(int next) {
        return -1 - (player.getId() * CRACK_STAGE_OF_NEXT_BLOCKS.length + next);
    }

    private static List<double[]> discOffsets(int radius) {
        List<double[]> offsets = new ArrayList<>();
        int samplesPerSide = (int) Math.round(radius / DISC_SAMPLE_SPACING);
        for (int acrossStep = -samplesPerSide; acrossStep <= samplesPerSide; acrossStep++) {
            for (int upStep = -samplesPerSide; upStep <= samplesPerSide; upStep++) {
                double across = acrossStep * DISC_SAMPLE_SPACING;
                double up = upStep * DISC_SAMPLE_SPACING;
                if (across * across + up * up <= radius * radius + radius) {
                    offsets.add(new double[]{across, up});
                }
            }
        }
        return offsets;
    }
}
