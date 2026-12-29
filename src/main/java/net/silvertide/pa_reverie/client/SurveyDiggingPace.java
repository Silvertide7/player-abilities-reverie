package net.silvertide.pa_reverie.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

public final class SurveyDiggingPace {

    private static final int TICKS_BETWEEN_BLOCKS_IN_A_LOOSE_SURVEY = 1;

    private SurveyDiggingPace() {}

    public static int shortenPauseInSurvey(int pauseTicks, BlockPos nextPos) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isCreative() || !SurveyRenderer.isInTheStakedSurvey(nextPos)
                || !player.getMainHandItem().is(ItemTags.SHOVELS)
                || !player.level().getBlockState(nextPos).is(GritAbility.GRIT_BLOCKS)) {
            return pauseTicks;
        }
        if (SurveyRenderer.isTheStakedSurveyLoose()) {
            return Math.min(pauseTicks, TICKS_BETWEEN_BLOCKS_IN_A_LOOSE_SURVEY);
        }
        int gritLevel = AbilityAPI.getPassiveLevel(player, ReverieAbilities.GRIT.get());
        return Math.min(pauseTicks, GritAbility.ticksBetweenBlocksInASurvey(gritLevel));
    }
}
