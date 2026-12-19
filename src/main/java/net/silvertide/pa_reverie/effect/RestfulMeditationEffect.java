package net.silvertide.pa_reverie.effect;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public final class RestfulMeditationEffect extends MobEffect {

    private static final MovementLock MOVEMENT_LOCK = new MovementLock();

    private static final int[] HEAL_INTERVAL_TICKS_BY_AMPLIFIER = { 40, 30, 20 };
    private static final int[] FOOD_INTERVAL_TICKS_BY_AMPLIFIER = { 60, 45, 30 };

    private static final float HEAL_PER_PULSE = 1.0f;
    private static final int FOOD_PER_PULSE = 1;
    private static final float SATURATION_PER_PULSE = 1.0f;
    private static final int MAX_FOOD_LEVEL = 20;

    private static final float ENDED_SOUND_VOLUME = 0.5f;
    private static final float ENDED_SOUND_PITCH = 1.2f;

    public RestfulMeditationEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    public static void lockPositionFor(LivingEntity entity) {
        MOVEMENT_LOCK.lockWhereItStands(entity);
    }

    public static void cleanupOnLogout(UUID playerId) {
        MOVEMENT_LOCK.release(playerId);
    }

    public static void clearLockFor(LivingEntity entity) {
        MOVEMENT_LOCK.release(entity.getUUID());
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) {
            return true;
        }
        if (MOVEMENT_LOCK.hasMovedAway(entity)) {
            return false;
        }

        int healInterval = intervalForAmplifier(HEAL_INTERVAL_TICKS_BY_AMPLIFIER, amplifier);
        if (entity.tickCount % healInterval == 0 && entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(HEAL_PER_PULSE);
        }
        if (entity instanceof Player player) {
            int foodInterval = intervalForAmplifier(FOOD_INTERVAL_TICKS_BY_AMPLIFIER, amplifier);
            if (entity.tickCount % foodInterval == 0 && player.getFoodData().getFoodLevel() < MAX_FOOD_LEVEL) {
                player.getFoodData().eat(FOOD_PER_PULSE, SATURATION_PER_PULSE);
            }
        }
        return true;
    }

    private static int intervalForAmplifier(int[] intervalsByAmplifier, int amplifier) {
        return intervalsByAmplifier[Math.clamp(amplifier, 0, intervalsByAmplifier.length - 1)];
    }

    public static void onMeditationEnded(LivingEntity entity) {
        MOVEMENT_LOCK.release(entity.getUUID());
        entity.level().playSound(
                null,
                entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                ENDED_SOUND_VOLUME,
                ENDED_SOUND_PITCH
        );
    }
}
