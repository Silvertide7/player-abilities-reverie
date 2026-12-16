package net.silvertide.pa_reverie.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResourceAmount;
import net.silvertide.player_abilities.api.AbilityResourceCost;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class MomentumBountyAbility extends PassiveAbility {
    private static final int MAX_LEVEL = 2;

    private final TagKey<Item> toolTag;
    private final TagKey<Block> bountifulBlockTag;
    private final Supplier<? extends Ability> meterHolder;
    private final BooleanSupplier isAnotherAbilityBreakingBlocks;

    public MomentumBountyAbility(TagKey<Item> toolTag, TagKey<Block> bountifulBlockTag,
                                 Supplier<? extends Ability> meterHolder, BooleanSupplier isAnotherAbilityBreakingBlocks) {
        this.toolTag = toolTag;
        this.bountifulBlockTag = bountifulBlockTag;
        this.meterHolder = meterHolder;
        this.isAnotherAbilityBreakingBlocks = isAnotherAbilityBreakingBlocks;
    }

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    public void addExtraDropsIfRolled(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)
                || player instanceof FakePlayer
                || !event.getTool().is(toolTag)
                || !event.getState().is(bountifulBlockTag)
                || PlacedBlocks.isPlaced(event.getLevel(), event.getPos())) {
            return;
        }
        int level = AbilityAPI.getPassiveLevel(player, this);
        if (level <= 0 || player.getRandom().nextDouble() >= extraDropChance(player, level)) {
            return;
        }
        List<ItemEntity> extraDrops = event.getDrops().stream().map(ItemEntity::copy).toList();
        event.getDrops().addAll(extraDrops);
    }

    private double extraDropChance(ServerPlayer player, int level) {
        if (level >= MAX_LEVEL) {
            return Math.min(1.0, ServerConfigs.BOUNTIFUL_CUT_CHANCE_PER_STACK_LEVEL_2.get()
                    * AbilityAPI.getResourceValue(player, meterHolder.get()));
        }
        boolean choppedByHandAtFullMeter = !isAnotherAbilityBreakingBlocks.getAsBoolean()
                && AbilityAPI.meetsResourceCost(player,
                new AbilityResourceCost(meterHolder.get(), AbilityResourceAmount.FULL, AbilityResourceAmount.NONE));
        return choppedByHandAtFullMeter ? ServerConfigs.BOUNTIFUL_CUT_CHANCE_AT_FULL_LEVEL_1.get() : 0.0;
    }
}
