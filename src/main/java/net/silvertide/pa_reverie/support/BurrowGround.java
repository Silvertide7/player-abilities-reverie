package net.silvertide.pa_reverie.support;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.Optional;
import java.util.stream.Stream;

public enum BurrowGround {
    DEEPSLATE(blockTag("burrow_deepslate"), 3,
            ServerConfigs.BURROW_GRIT_PER_SECOND_IN_DEEPSLATE, ReverieAttributes.BURROW_STONE_EFFICIENCY),
    STONE(blockTag("burrow_stone"), 2,
            ServerConfigs.BURROW_GRIT_PER_SECOND_IN_STONE, ReverieAttributes.BURROW_STONE_EFFICIENCY),
    EARTH(GritAbility.GRIT_BLOCKS, 1,
            ServerConfigs.BURROW_GRIT_PER_SECOND, ReverieAttributes.BURROW_EARTH_EFFICIENCY);

    private static final double[] SHARE_OF_GRIT_SAVED_BY_LEVEL = {0.0, 0.15, 0.3};

    private final TagKey<Block> blocks;
    private final int levelNeeded;
    private final ModConfigSpec.DoubleValue baseGritPerSecond;
    private final Holder<Attribute> efficiency;

    BurrowGround(TagKey<Block> blocks, int levelNeeded, ModConfigSpec.DoubleValue baseGritPerSecond,
            Holder<Attribute> efficiency) {
        this.blocks = blocks;
        this.levelNeeded = levelNeeded;
        this.baseGritPerSecond = baseGritPerSecond;
        this.efficiency = efficiency;
    }

    public static Optional<BurrowGround> of(BlockState state) {
        return Stream.of(values()).filter(ground -> state.is(ground.blocks)).findFirst();
    }

    public boolean isOpenTo(ServerPlayer player) {
        return burrowLevel(player) >= levelNeeded
                || this == DEEPSLATE && player.getAttributeValue(ReverieAttributes.BURROW_DEEPSLATE) >= 1;
    }

    public double gritPerSecond(ServerPlayer player) {
        return baseGritPerSecond.get()
                * (1 - SHARE_OF_GRIT_SAVED_BY_LEVEL[burrowLevel(player) - 1])
                * (1 - player.getAttributeValue(efficiency));
    }

    private static int burrowLevel(ServerPlayer player) {
        return Math.clamp(AbilityAPI.getLevel(player, ReverieAbilities.BURROW.get()),
                1, SHARE_OF_GRIT_SAVED_BY_LEVEL.length);
    }

    private static TagKey<Block> blockTag(String id) {
        return TagKey.create(Registries.BLOCK, PAReverie.id(id));
    }
}
