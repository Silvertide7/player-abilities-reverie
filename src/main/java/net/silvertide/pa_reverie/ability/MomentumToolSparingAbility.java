package net.silvertide.pa_reverie.ability;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResourceAmount;
import net.silvertide.player_abilities.api.AbilityResourceCost;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class MomentumToolSparingAbility extends PassiveAbility {
    private final TagKey<Item> toolTag;
    private final TagKey<Block> sparingBlockTag;
    private final Supplier<? extends Ability> meterHolder;
    private final BooleanSupplier isAnotherAbilityBreakingBlocks;
    private final Holder<Attribute> bonusSpareChanceAttribute;

    public MomentumToolSparingAbility(TagKey<Item> toolTag, TagKey<Block> sparingBlockTag,
                                      Supplier<? extends Ability> meterHolder, BooleanSupplier isAnotherAbilityBreakingBlocks,
                                      Holder<Attribute> bonusSpareChanceAttribute) {
        this.toolTag = toolTag;
        this.sparingBlockTag = sparingBlockTag;
        this.meterHolder = meterHolder;
        this.isAnotherAbilityBreakingBlocks = isAnotherAbilityBreakingBlocks;
        this.bonusSpareChanceAttribute = bonusSpareChanceAttribute;
    }

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    public boolean rollToSpareTool(ServerPlayer player, ItemStack tool, BlockState minedState) {
        int level = AbilityAPI.getPassiveLevel(player, this);
        return level > 0
                && !(player instanceof FakePlayer)
                && tool.is(toolTag)
                && minedState.is(sparingBlockTag)
                && !isAnotherAbilityBreakingBlocks.getAsBoolean()
                && AbilityAPI.meetsResourceCost(player, requiredMeter())
                && player.getRandom().nextDouble() < spareChance(player, level);
    }

    private AbilityResourceCost requiredMeter() {
        return new AbilityResourceCost(meterHolder.get(), AbilityResourceAmount.FULL, AbilityResourceAmount.NONE);
    }

    private double spareChance(ServerPlayer player, int level) {
        double levelSpareChance = level >= 2
                ? ServerConfigs.KEEN_EDGE_SPARE_CHANCE_LEVEL_2.get()
                : ServerConfigs.KEEN_EDGE_SPARE_CHANCE_LEVEL_1.get();
        return Math.min(1.0, levelSpareChance + player.getAttributeValue(bonusSpareChanceAttribute));
    }
}
