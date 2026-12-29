package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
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

import java.util.List;

final class SurveyFinds {
    private static final ResourceKey<LootTable> FIND_LOOT_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, PAReverie.id("gameplay/survey_find"));
    private static final ResourceKey<LootTable> JACKPOT_LOOT_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, PAReverie.id("gameplay/survey_jackpot"));
    private static final int FIND_MESSAGE_COLOR_RGB = 0xF2C14E;
    private static final int JACKPOT_MESSAGE_COLOR_RGB = 0xFF8C1A;
    private static final float SOUND_VOLUME = 1.0f;
    private static final float SOUND_PITCH = 1.0f;

    private SurveyFinds() {
    }

    static double chancePerBlock(ServerPlayer player) {
        return ServerConfigs.GRIT_SURVEY_FIND_CHANCE.get()
                + player.getAttributeValue(ReverieAttributes.GRIT_FIND_CHANCE);
    }

    static void maybeUnearthSomething(ServerPlayer player, StakedSurvey survey, BlockPos dugPos, double findChance) {
        if (!survey.hasEnoughEarthForFinds || player.getRandom().nextDouble() >= findChance) {
            return;
        }
        boolean hadFindsAlready = survey.hasFinds();
        List<ItemStack> newFinds = rollLoot(player, dugPos, FIND_LOOT_TABLE);
        newFinds.forEach(find -> {
            survey.finds.add(find);
            AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_find_unearthed",
                    find.getCount(), find.getHoverName()), FIND_MESSAGE_COLOR_RGB);
            player.playNotifySound(SoundEvents.BRUSH_SAND_COMPLETED, SoundSource.PLAYERS, SOUND_VOLUME, SOUND_PITCH);
        });
        if (hadFindsAlready && !newFinds.isEmpty()) {
            maybeHitAJackpot(player, survey);
        }
    }

    private static void maybeHitAJackpot(ServerPlayer player, StakedSurvey survey) {
        if (player.getRandom().nextDouble() >= ServerConfigs.GRIT_SURVEY_JACKPOT_CHANCE.get()) {
            return;
        }
        survey.jackpots++;
        AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_jackpot"),
                JACKPOT_MESSAGE_COLOR_RGB);
        player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, SOUND_VOLUME, SOUND_PITCH);
    }

    private static List<ItemStack> rollLoot(ServerPlayer player, BlockPos pos, ResourceKey<LootTable> lootTable) {
        ServerLevel level = player.serverLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck() + (float) player.getAttributeValue(ReverieAttributes.GRIT_FIND_RARITY))
                .create(LootContextParamSets.CHEST);
        return level.getServer().reloadableRegistries().getLootTable(lootTable).getRandomItems(params).stream()
                .filter(item -> !item.isEmpty()).toList();
    }

    static void giveAll(ServerPlayer player, StakedSurvey survey) {
        for (ItemStack find : survey.finds) {
            AbilityAPI.showMessage(player, countAndName(find), FIND_MESSAGE_COLOR_RGB);
            player.getInventory().placeItemBackInInventory(find);
        }
        for (int jackpot = 0; jackpot < survey.jackpots; jackpot++) {
            giveJackpot(player);
        }
    }

    private static void giveJackpot(ServerPlayer player) {
        List<ItemStack> prizes = mergeMatching(rollLoot(player, player.blockPosition(), JACKPOT_LOOT_TABLE));
        if (prizes.isEmpty()) {
            return;
        }
        player.sendSystemMessage(Component.translatable("message.pa_reverie.survey_jackpot_claimed",
                ComponentUtils.formatList(prizes, SurveyFinds::countAndName)).withColor(JACKPOT_MESSAGE_COLOR_RGB));
        prizes.forEach(player.getInventory()::placeItemBackInInventory);
    }

    private static List<ItemStack> mergeMatching(List<ItemStack> items) {
        SimpleContainer merged = new SimpleContainer(items.size());
        items.forEach(merged::addItem);
        return merged.removeAllItems();
    }

    private static Component countAndName(ItemStack item) {
        return Component.translatable("message.pa_reverie.survey_find_kept", item.getCount(), item.getHoverName());
    }

    static void tellIfLost(ServerPlayer player, StakedSurvey survey) {
        if (survey.hasFinds()) {
            AbilityAPI.showMessage(player, Component.translatable("message.pa_reverie.survey_finds_lost"));
        }
    }
}
