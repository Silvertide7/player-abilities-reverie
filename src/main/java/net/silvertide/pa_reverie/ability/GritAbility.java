package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.FinishedSurvey;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.pa_reverie.support.PlayerSurveys;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResource;
import net.silvertide.player_abilities.api.AbilityResourceColors;
import net.silvertide.player_abilities.api.AbilityResourcePersistence;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public final class GritAbility extends PassiveAbility {
    public static final TagKey<Block> GRIT_BLOCKS = TagKey.create(Registries.BLOCK, PAReverie.id("grit_blocks"));
    private static final int MAX_LEVEL = 3;
    private static final int CAPACITY_LEVEL_1 = 64;
    private static final int CAPACITY_LEVEL_2 = 128;
    private static final int CAPACITY_LEVEL_3 = 192;
    private static final AbilityResourceColors EARTH_BROWN = new AbilityResourceColors(
            0xFF3F2E1E, 0xFF8A6642, 0xFFC8965A);
    private static final int SURVEY_BONUS_MESSAGE_COLOR_RGB = 0xC8965A;
    private static final float SURVEY_COMPLETE_VOLUME = 0.7f;
    private static final float SURVEY_COMPLETE_PITCH = 0.8f;

    private final PlayerSurveys surveys = new PlayerSurveys();
    private final Map<ServerPlayer, Double> partOfAPointEarnedByPlayer = new WeakHashMap<>();

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public Optional<AbilityResource> getResource(int level) {
        return Optional.of(AbilityResource.keptWithoutDecay(
                byLevel(level, CAPACITY_LEVEL_1, CAPACITY_LEVEL_2, CAPACITY_LEVEL_3),
                EARTH_BROWN, AbilityResourcePersistence.LOGOUT_AND_DEATH));
    }

    @Override
    public int adjustResourceMaxValue(ServerPlayer player, int level, int resolvedMaxValue) {
        return resolvedMaxValue + (int) player.getAttributeValue(ReverieAttributes.GRIT_CAPACITY);
    }

    public static int mostBlocksInASurvey(int level) {
        return byLevel(level, ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_LEVEL_1.get(),
                ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_LEVEL_2.get(),
                ServerConfigs.GRIT_SURVEY_MOST_BLOCKS_LEVEL_3.get());
    }

    public static int ticksBetweenBlocksInASurvey(int level) {
        return byLevel(level, ServerConfigs.GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_1.get(),
                ServerConfigs.GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_2.get(),
                ServerConfigs.GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_3.get());
    }

    @Override
    public void onLevelChanged(ServerPlayer player, int oldLevel, int newLevel) {
        surveys.syncIfStaked(player);
    }

    public PlayerSurveys surveys() {
        return surveys;
    }

    public void earnGritIfDugByHand(ServerPlayer player, BlockPos dugPos, BlockState dugBlock) {
        if (player.isCreative()
                || !player.getMainHandItem().is(ItemTags.SHOVELS)
                || !dugBlock.is(GRIT_BLOCKS)
                || PlacedBlocks.isPlaced(player.serverLevel(), dugPos)
                || PlayerBlockBreaker.isAbilityBreakInProgress()
                || AbilityAPI.getPassiveLevel(player, this) <= 0) {
            return;
        }
        addGrit(player, ServerConfigs.GRIT_PER_BLOCK_DUG.get() * (1 + surveys.extraShareOfGritFrom(player, dugPos)));
        surveys.onBlockDugByHand(player, dugPos);
    }

    public void updateSurvey(ServerPlayer player) {
        if (!player.isAlive()) {
            surveys.end(player);
            return;
        }
        surveys.endIfLeftBehindOrGritIsLost(player);
        surveys.updateAndFinishIfCleared(player).ifPresent(survey -> celebrateFinishedSurvey(player, survey));
    }

    private void celebrateFinishedSurvey(ServerPlayer player, FinishedSurvey survey) {
        int gritEarned = survey.blocksCleared() >= ServerConfigs.GRIT_SURVEY_FEWEST_BLOCKS_FOR_BONUS.get()
                ? addGrit(player, survey.blocksThatPayABonus() * ServerConfigs.GRIT_SURVEY_BONUS_PER_BLOCK_DUG.get())
                : 0;
        if (gritEarned > 0) {
            AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_complete_bonus", gritEarned),
                    SURVEY_BONUS_MESSAGE_COLOR_RGB);
        } else {
            AbilityAPI.showMessage(player, surveyCompleteWithoutBonusMessage(player, survey));
        }
        player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS,
                SURVEY_COMPLETE_VOLUME, SURVEY_COMPLETE_PITCH);
    }

    private Component surveyCompleteWithoutBonusMessage(ServerPlayer player, FinishedSurvey survey) {
        int blocksCleared = survey.blocksCleared();
        int fewestBlocksForBonus = ServerConfigs.GRIT_SURVEY_FEWEST_BLOCKS_FOR_BONUS.get();
        if (blocksCleared == 0) {
            return Component.translatable("message.pa_reverie.survey_complete");
        }
        if (blocksCleared < fewestBlocksForBonus) {
            return Component.translatable("message.pa_reverie.survey_complete_too_few_dug",
                    blocksCleared, fewestBlocksForBonus);
        }
        if (survey.blocksThatPayABonus() == 0) {
            return Component.translatable("message.pa_reverie.survey_complete_none_dug_by_hand");
        }
        if (AbilityAPI.getResourceValue(player, this) >= AbilityAPI.getResourceMaxValue(player, this)) {
            return Component.translatable("message.pa_reverie.survey_complete_grit_full");
        }
        return Component.translatable("message.pa_reverie.survey_complete");
    }

    private int addGrit(ServerPlayer player, double grit) {
        double earned = partOfAPointEarnedByPlayer.getOrDefault(player, 0.0)
                + grit * (1 + player.getAttributeValue(ReverieAttributes.GRIT_EARN_BONUS));
        int wholePoints = (int) (earned + GritPayment.ROUNDING_ERROR);
        partOfAPointEarnedByPlayer.put(player, earned - wholePoints);
        if (wholePoints == 0) {
            return 0;
        }
        int gritBefore = AbilityAPI.getResourceValue(player, this);
        return AbilityAPI.addResourceValue(player, this, wholePoints) - gritBefore;
    }
}
