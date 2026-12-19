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

public final class WoodsmansStrideAbility extends PassiveAbility {
    private static final int MAX_LEVEL = 2;
    private static final double SPEED_BONUS_PER_STACK_LEVEL_1 = 0.01;
    private static final double SPEED_BONUS_PER_STACK_LEVEL_2 = 0.02;
    private static final double STEP_HEIGHT_BONUS_AT_FULL_MOMENTUM = 0.5;

    private final Supplier<? extends Ability> meterHolder;

    public WoodsmansStrideAbility(Supplier<? extends Ability> meterHolder) {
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
        double speedBonusPerStack = level >= MAX_LEVEL ? SPEED_BONUS_PER_STACK_LEVEL_2 : SPEED_BONUS_PER_STACK_LEVEL_1;
        return List.of(
                new ResourceAttributeGrant(Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
                        AbilityResourceAmount.flat(1), speedBonusPerStack, speedBonusPerStack
                                * MomentumAbility.MAX_STACKS,
                        Optional.of(meterHolder.get())),
                ResourceAttributeGrant.atThreshold(Attributes.STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE,
                        AbilityResourceAmount.FULL, STEP_HEIGHT_BONUS_AT_FULL_MOMENTUM, meterHolder.get()));
    }
}
