package net.silvertide.pa_reverie.aura;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.silvertide.pa_reverie.support.AbilityPower;
import net.silvertide.player_abilities.api.aura.Aura;
import net.silvertide.player_abilities.api.aura.AuraInstance;

import java.util.List;

public final class ShepherdsAura extends Aura {
    private static final int[] AURA_RADIUS_BY_TIER = {10, 15, 20};
    private static final float[] HEAL_AMOUNT_BY_TIER = {1.0f, 1.0f, 2.0f};
    private static final int BOON_DURATION_TICKS = 40;
    private static final int MAX_FLOCK_SIZE = 64;
    private static final int TOP_TIER = 2;
    private static final int RESISTANCE_I = 0;
    private static final int RESISTANCE_II = 1;
    private static final int SPEED_I = 0;
    private static final double FOLLOW_START_DISTANCE = 4.0;
    private static final double FOLLOW_SPEED = 1.1;
    private static final int DISPLAY_COLOR = 0x9CCC65;

    @Override
    public double getRadius(int level) {
        return AURA_RADIUS_BY_TIER[tierOf(level)];
    }

    @Override
    public int getColorRgb() {
        return DISPLAY_COLOR;
    }

    @Override
    public boolean canAffect(ServerPlayer shepherd, AuraInstance instance, LivingEntity entity) {
        return entity instanceof Animal;
    }

    @Override
    public void onPulse(ServerPlayer shepherd, AuraInstance instance, List<LivingEntity> entitiesInRange) {
        int tier = tierOf(instance.getLevel());
        float healAmount = (float) AbilityPower.scaled(shepherd, HEAL_AMOUNT_BY_TIER[tier]);
        entitiesInRange.stream().limit(MAX_FLOCK_SIZE).forEach(entity -> {
            Animal animal = (Animal) entity;
            healAnimal(animal, healAmount);
            applyBoons(animal, tier);
            leadToShepherd(animal, shepherd);
            calmTowardShepherd(animal, shepherd);
        });
    }

    private static int tierOf(int level) {
        return Math.clamp(level - 1, 0, AURA_RADIUS_BY_TIER.length - 1);
    }

    private static void healAnimal(Animal animal, float healAmount) {
        if (animal.getHealth() < animal.getMaxHealth()) {
            animal.heal(healAmount);
        }
    }

    private static void applyBoons(Animal animal, int tier) {
        int resistanceLevel = tier >= TOP_TIER ? RESISTANCE_II : RESISTANCE_I;
        animal.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, BOON_DURATION_TICKS, resistanceLevel,
                true, true, false));
        if (tier >= TOP_TIER) {
            animal.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BOON_DURATION_TICKS, SPEED_I, true,
                    true, false));
        }
    }

    private static void leadToShepherd(Animal animal, ServerPlayer shepherd) {
        if (animal instanceof TamableAnimal tamable && tamable.isTame()) {
            return;
        }
        if (animal.distanceToSqr(shepherd) <= FOLLOW_START_DISTANCE * FOLLOW_START_DISTANCE) {
            return;
        }
        animal.getNavigation().moveTo(shepherd.getX(), shepherd.getY(), shepherd.getZ(), FOLLOW_SPEED);
    }

    private static void calmTowardShepherd(Animal animal, ServerPlayer shepherd) {
        if (animal.getTarget() == shepherd) {
            animal.setTarget(null);
        }
    }
}
