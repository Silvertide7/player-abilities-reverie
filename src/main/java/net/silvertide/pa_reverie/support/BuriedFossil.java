package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.FallingBlock;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class BuriedFossil {
    private static final int FRAGILE_BLOCKS = 4;
    private static final int TICKS_WITHOUT_A_HIT_BEFORE_A_BLOCK_CAN_BREAK = 20;
    private static final int FOSSIL_MESSAGE_COLOR_RGB = 0xE8E0C8;
    private static final int SPARKLES_PER_CHECK = 3;
    private static final double SPARKLE_SPREAD = 0.5;
    private static final double SPARKLE_SPEED = 0.01;

    final List<BlockPos> fragileBlocks;
    private final Set<BlockPos> revealedBlocks = new HashSet<>();
    private final Map<BlockPos, Integer> serverTickOfLastHitByBlock = new HashMap<>();

    private BuriedFossil(List<BlockPos> fragileBlocks) {
        this.fragileBlocks = fragileBlocks;
    }

    static boolean maybeBury(ServerPlayer player, StakedSurvey survey, BlockPos dugPos) {
        if (survey.hasHeldAFossil
                || survey.blocksCleared() < ServerConfigs.GRIT_SURVEY_FEWEST_BLOCKS_FOR_BONUS.get()
                || player.getRandom().nextDouble() >= player.getAttributeValue(ReverieAttributes.GRIT_FOSSIL_CHANCE)) {
            return false;
        }
        List<BlockPos> fragileBlocks = pickConnectedBlocks(player, survey, dugPos);
        if (fragileBlocks.size() < FRAGILE_BLOCKS) {
            return false;
        }
        survey.hasHeldAFossil = true;
        survey.fossil = new BuriedFossil(fragileBlocks);
        survey.fossil.revealExposedBlocks(player, dugPos);
        tell(player, "survey_fossil_found", SoundEvents.BRUSH_SAND);
        return true;
    }

    private static List<BlockPos> pickConnectedBlocks(ServerPlayer player, StakedSurvey survey, BlockPos dugPos) {
        ServerLevel level = player.serverLevel();
        Set<BlockPos> candidates = survey.blocksLeft(level)
                .filter(pos -> level.isLoaded(pos) && !pos.equals(dugPos) && !pos.equals(survey.looseBlock)
                        && !survey.crumblingBlocks.contains(pos)
                        && StakedSurvey.isNaturalEarth(level, pos)
                        && !(level.getBlockState(pos).getBlock() instanceof FallingBlock))
                .collect(Collectors.toSet());
        if (candidates.isEmpty()) {
            return List.of();
        }
        BlockPos start = List.copyOf(candidates).get(player.getRandom().nextInt(candidates.size()));
        List<BlockPos> connected = new ArrayList<>();
        BlockPos.breadthFirstTraversal(start, FRAGILE_BLOCKS, FRAGILE_BLOCKS,
                (pos, visit) -> Direction.stream().map(pos::relative).forEach(visit),
                pos -> candidates.contains(pos) && connected.add(pos));
        return connected;
    }

    void revealExposedBlocks(ServerPlayer player, BlockPos brokenPos) {
        for (BlockPos pos : fragileBlocks) {
            if (!revealedBlocks.contains(pos)
                    && StakedSurvey.isExposedOnceDug(player.serverLevel(), pos, brokenPos)) {
                reveal(player, pos);
            }
        }
    }

    private void reveal(ServerPlayer player, BlockPos pos) {
        revealedBlocks.add(pos);
        sparkle(player, pos);
    }

    boolean spareFromHastyHit(ServerPlayer player, BlockPos hitPos) {
        int serverTick = player.server.getTickCount();
        Integer tickOfLastHit = serverTickOfLastHitByBlock.put(hitPos.immutable(), serverTick);
        if (tickOfLastHit != null && serverTick - tickOfLastHit >= TICKS_WITHOUT_A_HIT_BEFORE_A_BLOCK_CAN_BREAK) {
            return false;
        }
        reveal(player, hitPos);
        return true;
    }

    boolean isIntact(ServerLevel level) {
        return fragileBlocks.stream().allMatch(pos -> !level.isLoaded(pos)
                || level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS));
    }

    void sparkleWhereRevealed(ServerPlayer player) {
        revealedBlocks.forEach(pos -> sparkle(player, pos));
    }

    private static void sparkle(ServerPlayer player, BlockPos pos) {
        player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, false,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                SPARKLES_PER_CHECK, SPARKLE_SPREAD, SPARKLE_SPREAD, SPARKLE_SPREAD, SPARKLE_SPEED);
    }

    void tellItBroke(ServerPlayer player) {
        tell(player, "survey_fossil_broke", SoundEvents.DECORATED_POT_SHATTER);
    }

    void free(ServerPlayer player) {
        fragileBlocks.stream()
                .filter(pos -> !PlayerBlockBreaker.holdsBackFluid(player.serverLevel(), pos))
                .forEach(pos -> PlayerBlockBreaker.destroyAsPlayerSparingTheTool(player, pos, false));
        tell(player, "survey_fossil_freed", SoundEvents.BRUSH_SAND_COMPLETED);
    }

    private static void tell(ServerPlayer player, String messageKey, SoundEvent sound) {
        AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie." + messageKey),
                FOSSIL_MESSAGE_COLOR_RGB);
        player.playNotifySound(sound, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
