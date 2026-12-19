package net.silvertide.pa_reverie.effect;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.silvertide.pa_reverie.registry.ReverieEffects;

import java.util.UUID;

public final class PeacefulReverieEffect extends MobEffect {

    private static final MovementLock MOVEMENT_LOCK = new MovementLock();

    private static final float BROKEN_SOUND_VOLUME = 0.5f;
    private static final float BROKEN_SOUND_PITCH = 1.5f;

    public PeacefulReverieEffect(MobEffectCategory category, int color) {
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
        return !MOVEMENT_LOCK.hasMovedAway(entity);
    }

    public static void onReverieEnded(LivingEntity entity) {
        MOVEMENT_LOCK.release(entity.getUUID());
        removeInvisibilityAfterVanillaFinishesRemovingEffects(entity);
        entity.level().playSound(
                null,
                entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.AMETHYST_BLOCK_BREAK,
                SoundSource.PLAYERS,
                BROKEN_SOUND_VOLUME,
                BROKEN_SOUND_PITCH
        );
    }

    private static void removeInvisibilityAfterVanillaFinishesRemovingEffects(LivingEntity entity) {
        MinecraftServer server = entity.getServer();
        if (server != null) {
            server.tell(new TickTask(server.getTickCount(), () -> entity.removeEffect(MobEffects.INVISIBILITY)));
        }
    }

    public static boolean isActiveOn(LivingEntity entity) {
        return entity.hasEffect(ReverieEffects.PEACEFUL_REVERIE_EFFECT);
    }

    public static int amplifierFor(LivingEntity entity) {
        var instance = entity.getEffect(ReverieEffects.PEACEFUL_REVERIE_EFFECT);
        return instance == null ? 0 : instance.getAmplifier();
    }
}
