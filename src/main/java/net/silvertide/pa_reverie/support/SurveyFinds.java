package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

final class SurveyFinds {
    private static final ResourceKey<LootTable> LOOT_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, PAReverie.id("gameplay/survey_find"));
    private static final int FIND_MESSAGE_COLOR_RGB = 0xF2C14E;
    private static final float FIND_VOLUME = 1.0f;
    private static final float FIND_PITCH = 1.0f;

    private SurveyFinds() {
    }

    static void maybeUnearthSomething(ServerPlayer player, StakedSurvey survey, BlockPos dugPos) {
        double findChance = ServerConfigs.GRIT_SURVEY_FIND_CHANCE.get()
                + player.getAttributeValue(ReverieAttributes.GRIT_FIND_CHANCE);
        if (player.getRandom().nextDouble() >= findChance) {
            return;
        }
        ServerLevel level = player.serverLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(dugPos))
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck() + (float) player.getAttributeValue(ReverieAttributes.GRIT_FIND_RARITY))
                .create(LootContextParamSets.CHEST);
        level.getServer().reloadableRegistries().getLootTable(LOOT_TABLE).getRandomItems(params).forEach(find -> {
            survey.finds.add(find);
            AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_find_unearthed",
                    find.getCount(), find.getHoverName()), FIND_MESSAGE_COLOR_RGB);
            player.playNotifySound(SoundEvents.BRUSH_SAND_COMPLETED, SoundSource.PLAYERS, FIND_VOLUME, FIND_PITCH);
        });
    }

    static void giveAll(ServerPlayer player, StakedSurvey survey) {
        for (ItemStack find : survey.finds) {
            AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_find_kept",
                    find.getCount(), find.getHoverName()), FIND_MESSAGE_COLOR_RGB);
            player.getInventory().placeItemBackInInventory(find);
        }
    }

    static void tellIfLost(ServerPlayer player, StakedSurvey survey) {
        if (!survey.finds.isEmpty()) {
            AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_finds_lost"));
        }
    }
}
