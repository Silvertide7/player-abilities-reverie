package net.silvertide.pa_reverie.support;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.silvertide.pa_reverie.PAReverie;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

enum SurveySoil {
    CLAY,
    GRAVEL,
    SAND,
    DIRT;

    static final double EXTRA_SHARE_OF_GRIT_IN_CLAY = 1.0;
    static final double EXTRA_FIND_CHANCE_IN_GRAVEL = 0.001;
    static final double CHANCE_TO_UNDERMINE_IN_SAND = 0.35;
    static final double EXTRA_LOOSE_EARTH_CHANCE_IN_DIRT = 0.03;

    private final TagKey<Block> blocks = TagKey.create(Registries.BLOCK, PAReverie.id("soil_" + id()));

    static Optional<SurveySoil> of(BlockState state) {
        return Stream.of(values()).filter(soil -> state.is(soil.blocks)).findFirst();
    }

    static Optional<SurveySoil> mostCommonIn(List<BlockState> earth) {
        return earth.stream().flatMap(state -> of(state).stream())
                .collect(Collectors.groupingBy(soil -> soil,
                        () -> new EnumMap<>(SurveySoil.class), Collectors.counting()))
                .entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .map(Map.Entry::getKey);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
