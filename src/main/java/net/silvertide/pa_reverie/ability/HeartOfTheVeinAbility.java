package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.OreVeins;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HeartOfTheVeinAbility extends PassiveAbility {
    private static final int MAX_LEVEL = 3;
    private static final float TICKS_PER_SECOND = 20f;
    private static final float FEED_CHIME_VOLUME = 0.5f;
    private static final float FEED_CHIME_PITCH_AT_FIRST_ORE = 1.0f;
    private static final float FEED_CHIME_PITCH_PER_ORE = 0.15f;
    private static final float HIGHEST_SOUND_PITCH = 2.0f;

    private record BreakAwaitingItsDrops(BlockPos pos, List<BlockPos> glintsLitBeforeTheBreak) {
    }

    private final Map<UUID, Map<BlockPos, Integer>> fedOresByPlayerId = new HashMap<>();
    private final Map<UUID, BreakAwaitingItsDrops> breakAwaitingDropsByPlayerId = new HashMap<>();

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public void onDeactivated(ServerPlayer player, int level) {
        if (AbilityAPI.getPassiveLevel(player, this) <= 0) {
            forgetPlayer(player);
        }
    }

    public void rememberGlintsLitBeforeAHandBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        breakAwaitingDropsByPlayerId.remove(player.getUUID());
        if (player.isCreative()
                || PlayerBlockBreaker.isAbilityBreakInProgress()
                || !player.getMainHandItem().is(ItemTags.PICKAXES)
                || !event.getState().is(GlintAbility.GLINT_ORES)
                || AbilityAPI.getPassiveLevel(player, this) <= 0) {
            return;
        }
        breakAwaitingDropsByPlayerId.put(player.getUUID(), new BreakAwaitingItsDrops(event.getPos().immutable(),
                ReverieAbilities.GLINT.get().litOrePositions(player)));
    }

    public void feedTheNearestLitGlintOfTheSameKind(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) {
            return;
        }
        BreakAwaitingItsDrops handBreak = breakAwaitingDropsByPlayerId.remove(player.getUUID());
        if (handBreak == null || !handBreak.pos().equals(event.getPos())
                || PlacedBlocks.isPlaced(event.getLevel(), event.getPos())) {
            return;
        }
        int level = AbilityAPI.getPassiveLevel(player, this);
        if (level <= 0) {
            return;
        }
        double feedRadius = byLevel(level,
                ServerConfigs.HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_1.get(),
                ServerConfigs.HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_2.get(),
                ServerConfigs.HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_3.get())
                + player.getAttributeValue(ReverieAttributes.HEART_OF_THE_VEIN_FEED_RADIUS);
        BlockPos minedPos = event.getPos();
        ReverieAbilities.GLINT.get().litGlints(player).stream()
                .filter(glint -> handBreak.glintsLitBeforeTheBreak().contains(glint.pos()))
                .filter(glint -> glint.ticksLeft() > 0)
                .filter(glint -> OreVeins.areSameKind(glint.state(), event.getState()))
                .filter(glint -> glint.pos().distSqr(minedPos) <= feedRadius * feedRadius)
                .min(Comparator.comparingDouble(glint -> glint.pos().distSqr(minedPos)))
                .ifPresent(glint -> feed(player, level, glint));
    }

    public void forgetFedOresOf(ServerPlayer player, BlockPos glintPos) {
        Map<BlockPos, Integer> fedOresByGlintPos = fedOresByPlayerId.get(player.getUUID());
        if (fedOresByGlintPos != null) {
            fedOresByGlintPos.remove(glintPos);
            if (fedOresByGlintPos.isEmpty()) {
                fedOresByPlayerId.remove(player.getUUID());
            }
        }
    }

    public void forgetPlayer(ServerPlayer player) {
        fedOresByPlayerId.remove(player.getUUID());
        breakAwaitingDropsByPlayerId.remove(player.getUUID());
    }

    private void feed(ServerPlayer player, int level, GlintAbility.LitGlint glint) {
        GlintAbility glintAbility = ReverieAbilities.GLINT.get();
        double secondsPerFedOre = byLevel(level,
                ServerConfigs.HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_1.get(),
                ServerConfigs.HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_2.get(),
                ServerConfigs.HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_3.get())
                + player.getAttributeValue(ReverieAttributes.HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE);
        glintAbility.addTicks(player, glint.pos(), Math.round((float) secondsPerFedOre * TICKS_PER_SECOND));
        Map<BlockPos, Integer> fedOresByGlintPos = fedOresByPlayerId.computeIfAbsent(player.getUUID(),
                playerId -> new HashMap<>());
        int fedOres = fedOresByGlintPos.merge(glint.pos(), 1, Integer::sum);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, FEED_CHIME_VOLUME,
                Math.min(HIGHEST_SOUND_PITCH, FEED_CHIME_PITCH_AT_FIRST_ORE + FEED_CHIME_PITCH_PER_ORE
                        * (fedOres - 1)));
        int fedOresPerTier = byLevel(level,
                ServerConfigs.HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_1.get(),
                ServerConfigs.HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_2.get(),
                ServerConfigs.HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_3.get());
        if (fedOres < fedOresPerTier) {
            return;
        }
        fedOresByGlintPos.put(glint.pos(), 0);
        int highestTierItCharges = byLevel(level,
                ServerConfigs.HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_1.get(),
                ServerConfigs.HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_2.get(),
                ServerConfigs.HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_3.get());
        boolean chargesToTheTopAndThroughFlares = highestTierItCharges >= GlintAbility.HIGHEST_TIER;
        boolean chargingStaysUnderItsCapAndOutOfTheFabledTier = glint.tier() < highestTierItCharges
                && glint.tierIfStruckNow() < GlintAbility.HIGHEST_TIER;
        if (chargesToTheTopAndThroughFlares || chargingStaysUnderItsCapAndOutOfTheFabledTier) {
            glintAbility.raiseTier(player, glint.pos());
        }
    }
}
