package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.network.SurveyPacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.WeakHashMap;

public final class PlayerSurveys {
    private static final int MOST_TICKS_BETWEEN_CLICKS_OF_A_HELD_BUTTON = 6;
    private static final float STAKE_VOLUME = 0.7f;
    private static final float FIRST_CORNER_PITCH = 0.9f;
    private static final float STAKED_PITCH = 1.2f;

    private static final class Plan {
        private final ResourceKey<Level> dimension;
        private BlockPos firstCorner;
        private int blocksBelowTheCorners;
        private BoundingBox survey;
        private BlockPos posThatClearsTheSurveyIfTappedAgain;
        private boolean hasHadSomethingToDig;
        private BlockPos lastBlockFoundToDig;
        private int blocksDugByHand;
        private int serverTickOfLastClick = -MOST_TICKS_BETWEEN_CLICKS_OF_A_HELD_BUTTON - 1;

        private Plan(ResourceKey<Level> dimension) {
            this.dimension = dimension;
        }
    }

    private final Map<ServerPlayer, Plan> planByPlayer = new WeakHashMap<>();

    public static int mostBlocksInASurvey(int gritLevel) {
        return switch (gritLevel) {
            case 1 -> ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_LEVEL_1.get();
            case 2 -> ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_LEVEL_2.get();
            default -> ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_LEVEL_3.get();
        };
    }

    public static int blocksIn(BoundingBox box) {
        long blocks = (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
        return (int) Math.min(Integer.MAX_VALUE, blocks);
    }

    public static BoundingBox boxBetween(BlockPos corner, BlockPos oppositeCorner, int blocksBelowTheCorners) {
        BoundingBox box = BoundingBox.fromCorners(corner, oppositeCorner);
        return new BoundingBox(box.minX(), box.minY() - blocksBelowTheCorners, box.minZ(),
                box.maxX(), box.maxY(), box.maxZ());
    }

    public static int clampDepth(int blocksBelowTheCorners, int mostBlocks) {
        return Mth.clamp(blocksBelowTheCorners, 0, Math.max(0, mostBlocks - 1));
    }

    public Optional<BoundingBox> surveyOf(ServerPlayer player) {
        return Optional.ofNullable(planByPlayer.get(player))
                .filter(plan -> plan.dimension == player.level().dimension())
                .map(plan -> plan.survey);
    }

    public void tap(ServerPlayer player, BlockPos tappedPos) {
        int serverTick = player.server.getTickCount();
        Plan plan = planByPlayer.get(player);
        if (plan == null || plan.dimension != player.level().dimension()) {
            plan = new Plan(player.level().dimension());
            planByPlayer.put(player, plan);
        }
        boolean held = serverTick - plan.serverTickOfLastClick <= MOST_TICKS_BETWEEN_CLICKS_OF_A_HELD_BUTTON;
        plan.serverTickOfLastClick = serverTick;
        if (held) {
            return;
        }
        if (plan.survey != null) {
            if (tappedPos.equals(plan.posThatClearsTheSurveyIfTappedAgain)) {
                clear(player);
            } else {
                plan.posThatClearsTheSurveyIfTappedAgain = tappedPos.immutable();
                tell(player, "survey_already_staked");
            }
        } else if (plan.firstCorner == null) {
            plan.firstCorner = tappedPos.immutable();
            plan.blocksBelowTheCorners = 0;
            tell(player, "survey_first_corner");
            playStakeSound(player, FIRST_CORNER_PITCH);
            sync(player);
        } else if (plan.firstCorner.equals(tappedPos) && plan.blocksBelowTheCorners == 0) {
            clear(player);
        } else {
            stakeIfAllowed(player, plan, boxBetween(plan.firstCorner, tappedPos, plan.blocksBelowTheCorners));
        }
    }

    public void setDepth(ServerPlayer player, int blocksBelowTheCorners) {
        Plan plan = planByPlayer.get(player);
        if (plan != null && plan.firstCorner != null) {
            plan.blocksBelowTheCorners = clampDepth(blocksBelowTheCorners, mostBlocksInASurvey(gritLevel(player)));
        }
    }

    private void clear(ServerPlayer player) {
        Plan plan = planByPlayer.get(player);
        plan.firstCorner = null;
        plan.survey = null;
        plan.posThatClearsTheSurveyIfTappedAgain = null;
        sync(player);
        tell(player, "survey_cleared");
    }

    public void countBlockDugByHand(ServerPlayer player, BlockPos dugPos) {
        surveyOf(player).filter(survey -> survey.isInside(dugPos)).ifPresent(survey -> {
            Plan plan = planByPlayer.get(player);
            plan.blocksDugByHand++;
            plan.hasHadSomethingToDig = true;
        });
    }

    public OptionalInt finishOrEndIfLeftBehind(ServerPlayer player) {
        Plan plan = planByPlayer.get(player);
        if (plan == null) {
            return OptionalInt.empty();
        }
        boolean hasGrit = gritLevel(player) > 0;
        if (!hasGrit || isLeftBehind(player, plan)) {
            end(player);
            if (plan.survey != null || plan.firstCorner != null) {
                tell(player, hasGrit ? "survey_left_behind" : "survey_ended");
            }
            return OptionalInt.empty();
        }
        if (plan.survey == null || !plan.hasHadSomethingToDig
                || hasSomethingToDig(player.serverLevel(), plan, plan.survey)
                || hasBlocksFallingThrough(player.serverLevel(), plan.survey)) {
            return OptionalInt.empty();
        }
        plan.survey = null;
        plan.posThatClearsTheSurveyIfTappedAgain = null;
        sync(player);
        return OptionalInt.of(plan.blocksDugByHand);
    }

    private static boolean isLeftBehind(ServerPlayer player, Plan plan) {
        if (plan.dimension != player.level().dimension()) {
            return true;
        }
        if (plan.survey == null && plan.firstCorner == null) {
            return false;
        }
        BoundingBox staked = plan.survey != null ? plan.survey : new BoundingBox(plan.firstCorner);
        return AABB.of(staked).distanceToSqr(player.position())
                > Mth.square(ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_AWAY.get());
    }

    public void end(ServerPlayer player) {
        planByPlayer.remove(player);
        sync(player);
    }

    public void syncIfStaked(ServerPlayer player) {
        if (planByPlayer.containsKey(player)) {
            sync(player);
        }
    }

    private void sync(ServerPlayer player) {
        Plan plan = planByPlayer.get(player);
        PacketDistributor.sendToPlayer(player, plan == null ? SurveyPacket.NOTHING_STAKED : new SurveyPacket(
                Optional.ofNullable(plan.firstCorner),
                Optional.ofNullable(plan.survey),
                mostBlocksInASurvey(gritLevel(player))));
    }

    private void stakeIfAllowed(ServerPlayer player, Plan plan, BoundingBox survey) {
        int mostBlocks = mostBlocksInASurvey(gritLevel(player));
        if (blocksIn(survey) > mostBlocks) {
            tell(player, "survey_too_large", blocksIn(survey), mostBlocks);
            return;
        }
        plan.blocksDugByHand = 0;
        plan.lastBlockFoundToDig = null;
        plan.hasHadSomethingToDig = hasSomethingToDig(player.serverLevel(), plan, survey);
        plan.survey = survey;
        plan.firstCorner = null;
        tell(player, "survey_staked", survey.getXSpan(), survey.getYSpan(), survey.getZSpan());
        playStakeSound(player, STAKED_PITCH);
        sync(player);
    }

    private static boolean hasSomethingToDig(ServerLevel level, Plan plan, BoundingBox survey) {
        if (plan.lastBlockFoundToDig != null && isStillToDig(level, plan.lastBlockFoundToDig)) {
            return true;
        }
        for (BlockPos pos : BlockPos.betweenClosed(survey.minX(), survey.minY(), survey.minZ(),
                survey.maxX(), survey.maxY(), survey.maxZ())) {
            if (isStillToDig(level, pos)) {
                plan.lastBlockFoundToDig = pos.immutable();
                return true;
            }
        }
        return false;
    }

    private static boolean isStillToDig(ServerLevel level, BlockPos pos) {
        return !isInALoadedChunk(level, pos) || level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS);
    }

    private static boolean hasBlocksFallingThrough(ServerLevel level, BoundingBox survey) {
        return !level.getEntitiesOfClass(FallingBlockEntity.class, AABB.of(survey)).isEmpty();
    }

    private static boolean isInALoadedChunk(ServerLevel level, BlockPos pos) {
        return level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
    }

    private static int gritLevel(ServerPlayer player) {
        return AbilityAPI.getPassiveLevel(player, ReverieAbilities.GRIT.get());
    }

    private static void tell(ServerPlayer player, String messageKey, Object... details) {
        player.displayClientMessage(Component.translatable("message.pa_reverie." + messageKey, details), true);
    }

    private static void playStakeSound(ServerPlayer player, float pitch) {
        player.playNotifySound(SoundEvents.SHOVEL_FLATTEN, SoundSource.PLAYERS, STAKE_VOLUME, pitch);
    }
}
