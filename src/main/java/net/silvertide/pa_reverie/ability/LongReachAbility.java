package net.silvertide.pa_reverie.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityResourceAmount;
import net.silvertide.player_abilities.api.PassiveAbility;
import net.silvertide.player_abilities.api.ResourceAttributeGrant;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class LongReachAbility extends PassiveAbility {
    private static final int MAX_LEVEL = 2;
    private static final double BLOCK_REACH_BONUS_PER_STACK_LEVEL_1 = 0.1;
    private static final double BLOCK_REACH_BONUS_PER_STACK_LEVEL_2 = 0.2;

    private final Supplier<? extends Ability> meterHolder;

    public LongReachAbility(Supplier<? extends Ability> meterHolder) {
        this.meterHolder = meterHolder;
    }

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public List<ResourceAttributeGrant> getResourceAttributeGrants(int level) {
        double reachBonusPerStack = level >= MAX_LEVEL
                ? BLOCK_REACH_BONUS_PER_STACK_LEVEL_2
                : BLOCK_REACH_BONUS_PER_STACK_LEVEL_1;
        return List.of(new ResourceAttributeGrant(Attributes.BLOCK_INTERACTION_RANGE,
                AttributeModifier.Operation.ADD_VALUE,
                AbilityResourceAmount.flat(1), reachBonusPerStack, reachBonusPerStack * MomentumAbility.MAX_STACKS,
                Optional.of(meterHolder.get())));
    }
}
