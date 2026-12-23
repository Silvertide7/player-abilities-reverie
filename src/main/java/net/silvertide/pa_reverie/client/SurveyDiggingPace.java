package net.silvertide.pa_reverie.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;

public final class SurveyDiggingPace {

    private SurveyDiggingPace() {}

    public static int shortenPauseInSurvey(int pauseTicks, BlockPos nextPos) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isCreative() || !SurveyRenderer.isInTheStakedSurvey(nextPos)
                || !player.getMainHandItem().is(ItemTags.SHOVELS)
                || !player.level().getBlockState(nextPos).is(GritAbility.GRIT_BLOCKS)) {
            return pauseTicks;
        }
        int gritLevel = AbilityAPI.getPassiveLevel(player, ReverieAbilities.GRIT.get());
        return Math.min(pauseTicks, GritAbility.ticksBetweenBlocksInASurvey(gritLevel));
    }
}
