package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.network.TremorSenseHighlightPacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.OreVeins;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public final class SoundingAbility extends HarvestAbility {
    private static final int MOST_OUTLINED_ORES = 512;
    private static final double FARTHEST_RING_REACH = 64;
    private static final float PULSE_LIT_SECONDS = 2.0f;

    private record RungGlint(BlockPos pos, BlockState state) {
    }

    private record RevealedOre(BlockPos pos, double distance) {
    }

    @Override
    public AbilityUseType getUseType() {
        return AbilityUseType.INSTANT;
    }

    @Override
    public int getCooldownTicks(int level) {
        return byLevel(level,
                ServerConfigs.SOUNDING_COOLDOWN_SECONDS_LEVEL_1.get(),
                ServerConfigs.SOUNDING_COOLDOWN_SECONDS_LEVEL_2.get(),
                ServerConfigs.SOUNDING_COOLDOWN_SECONDS_LEVEL_3.get()) * TICKS_PER_SECOND;
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        if (!player.getMainHandItem().is(ItemTags.PICKAXES)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.sounding_needs_pickaxe");
            return false;
        }
        BlockPos aimed = raycastBlock(player, player.blockInteractionRange());
        if (aimed == null || !ReverieAbilities.GLINT.get().litOrePositions(player).contains(aimed)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.sounding_no_glint");
            return false;
        }
        AbilityAPI.setUseData(player, new RungGlint(aimed, player.serverLevel().getBlockState(aimed)));
        return true;
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return AbilityAPI.getUseData(player) instanceof String failureKey
                ? Component.translatable(failureKey)
                : Component.translatable("message.pa_reverie.sounding_no_glint");
    }

    @Override
    public void onUse(ServerPlayer player, int level) {
        if (!(AbilityAPI.getUseData(player) instanceof RungGlint glint)
                || !ReverieAbilities.GLINT.get().end(player, glint.pos())) {
            return;
        }
        ServerLevel serverLevel = player.serverLevel();
        player.swing(InteractionHand.MAIN_HAND, true);
        serverLevel.playSound(null, glint.pos(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8f, 1.6f);
        serverLevel.playSound(null, glint.pos(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.6f, 1.4f);
        double certainRange = Math.min(FARTHEST_RING_REACH, byLevel(level,
                ServerConfigs.SOUNDING_CERTAIN_RANGE_LEVEL_1.get(),
                ServerConfigs.SOUNDING_CERTAIN_RANGE_LEVEL_2.get(),
                ServerConfigs.SOUNDING_CERTAIN_RANGE_LEVEL_3.get())
                + player.getAttributeValue(ReverieAttributes.SOUNDING_CERTAIN_RANGE));
        double outerRange = Math.min(FARTHEST_RING_REACH, byLevel(level,
                ServerConfigs.SOUNDING_OUTER_RANGE_LEVEL_1.get(),
                ServerConfigs.SOUNDING_OUTER_RANGE_LEVEL_2.get(),
                ServerConfigs.SOUNDING_OUTER_RANGE_LEVEL_3.get())
                + player.getAttributeValue(ReverieAttributes.SOUNDING_OUTER_RANGE));
        List<BlockPos> revealed = oresTheRingReveals(serverLevel, glint.pos(), glint.state(), certainRange,
                Math.max(certainRange, outerRange), player.getAttributeValue(ReverieAttributes.SOUNDING_OUTER_CHANCE),
                player.getRandom());
        if (!revealed.isEmpty()) {
            int pulses = byLevel(level,
                    ServerConfigs.SOUNDING_PULSES_LEVEL_1.get(),
                    ServerConfigs.SOUNDING_PULSES_LEVEL_2.get(),
                    ServerConfigs.SOUNDING_PULSES_LEVEL_3.get());
            PacketDistributor.sendToPlayer(player, new TremorSenseHighlightPacket(glint.pos(), revealed,
                    0, false, pulses, PULSE_LIT_SECONDS));
        }
    }

    public static List<BlockPos> oresTheRingReveals(ServerLevel level, BlockPos origin, BlockState kind,
                                                    double certainRange, double outerRange,
                                                    double outerChanceBonus, RandomSource random) {
        Predicate<BlockState> isSameKind = OreVeins.sameKindAs(kind);
        int reach = (int) Math.ceil(outerRange);
        List<RevealedOre> revealed = new ArrayList<>();
        for (int sectionX = SectionPos.blockToSectionCoord(origin.getX() - reach);
             sectionX <= SectionPos.blockToSectionCoord(origin.getX() + reach); sectionX++) {
            for (int sectionZ = SectionPos.blockToSectionCoord(origin.getZ() - reach);
                 sectionZ <= SectionPos.blockToSectionCoord(origin.getZ() + reach); sectionZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(sectionX, sectionZ);
                if (chunk == null) {
                    continue;
                }
                for (int sectionY = SectionPos.blockToSectionCoord(origin.getY() - reach);
                     sectionY <= SectionPos.blockToSectionCoord(origin.getY() + reach); sectionY++) {
                    int sectionIndex = chunk.getSectionIndexFromSectionY(sectionY);
                    if (sectionIndex < 0 || sectionIndex >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(sectionIndex);
                    if (section.hasOnlyAir() || !section.maybeHas(isSameKind)) {
                        continue;
                    }
                    revealOresInSection(level, section, SectionPos.of(sectionX, sectionY, sectionZ), origin, reach,
                            isSameKind, certainRange, outerRange, outerChanceBonus, random, revealed);
                }
            }
        }
        return revealed.stream()
                .sorted(Comparator.comparingDouble(RevealedOre::distance))
                .limit(MOST_OUTLINED_ORES)
                .map(RevealedOre::pos)
                .toList();
    }

    private static void revealOresInSection(ServerLevel level, LevelChunkSection section, SectionPos sectionPos,
                                            BlockPos origin, int reach, Predicate<BlockState> isSameKind,
                                            double certainRange, double outerRange, double outerChanceBonus,
                                            RandomSource random, List<RevealedOre> revealed) {
        BlockPos sectionOrigin = sectionPos.origin();
        int fromX = Math.max(0, origin.getX() - reach - sectionOrigin.getX());
        int toX = Math.min(SectionPos.SECTION_MAX_INDEX, origin.getX() + reach - sectionOrigin.getX());
        int fromY = Math.max(0, origin.getY() - reach - sectionOrigin.getY());
        int toY = Math.min(SectionPos.SECTION_MAX_INDEX, origin.getY() + reach - sectionOrigin.getY());
        int fromZ = Math.max(0, origin.getZ() - reach - sectionOrigin.getZ());
        int toZ = Math.min(SectionPos.SECTION_MAX_INDEX, origin.getZ() + reach - sectionOrigin.getZ());
        for (int localX = fromX; localX <= toX; localX++) {
            for (int localY = fromY; localY <= toY; localY++) {
                for (int localZ = fromZ; localZ <= toZ; localZ++) {
                    if (!isSameKind.test(section.getBlockState(localX, localY, localZ))) {
                        continue;
                    }
                    BlockPos pos = sectionOrigin.offset(localX, localY, localZ);
                    double distance = Math.sqrt(pos.distSqr(origin));
                    if (pos.equals(origin) || distance > outerRange || PlacedBlocks.isPlaced(level, pos)) {
                        continue;
                    }
                    if (distance <= certainRange
                            || random.nextDouble() < chanceInTheOuterBand(distance, certainRange, outerRange)
                            + outerChanceBonus) {
                        revealed.add(new RevealedOre(pos, distance));
                    }
                }
            }
        }
    }

    private static double chanceInTheOuterBand(double distance, double certainRange, double outerRange) {
        return outerRange <= certainRange ? 0 : (outerRange - distance) / (outerRange - certainRange);
    }
}
