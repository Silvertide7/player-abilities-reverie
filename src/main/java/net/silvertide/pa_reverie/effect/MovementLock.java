package net.silvertide.pa_reverie.effect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class MovementLock {
    private static final double MOST_DISTANCE_MOVED_SQUARED = 0.5 * 0.5;
    private static final int TICKS_BETWEEN_POSITION_CHECKS = 10;

    private final Map<UUID, Vec3> lockedPositionsByEntityId = new HashMap<>();

    void lockWhereItStands(LivingEntity entity) {
        lockedPositionsByEntityId.put(entity.getUUID(), entity.position());
    }

    void release(UUID entityId) {
        lockedPositionsByEntityId.remove(entityId);
    }

    boolean hasMovedAway(LivingEntity entity) {
        if (entity.tickCount % TICKS_BETWEEN_POSITION_CHECKS != 0) {
            return false;
        }
        Vec3 lockedPosition = lockedPositionsByEntityId.get(entity.getUUID());
        return lockedPosition == null || lockedPosition.distanceToSqr(entity.position()) > MOST_DISTANCE_MOVED_SQUARED;
    }
}
