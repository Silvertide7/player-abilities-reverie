package net.silvertide.pa_reverie.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class RiderControlEntity extends Entity {

    protected boolean finished;

    protected RiderControlEntity(EntityType<? extends RiderControlEntity> type, Level level) {
        super(type, level);
    }

    protected abstract void controlRiderTick();

    protected void onControlEnded(ServerLevel level) {
    }

    public void handleRiderDisconnect(ServerPlayer rider) {
        finished = true;
        rider.stopRiding();
        discard();
    }

    public boolean mayRiderLeave() {
        return finished;
    }

    public boolean isFinished() {
        return finished;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || finished) {
            return;
        }
        if (getPassengers().isEmpty()) {
            finishAndDiscard();
            return;
        }
        controlRiderTick();
    }

    protected void finishAndDiscard() {
        finished = true;
        if (level() instanceof ServerLevel serverLevel) {
            onControlEnded(serverLevel);
        }
        ejectPassengers();
        discard();
    }

    @Override
    public void onRemovedFromLevel() {
        if (!finished) {
            finished = true;
            if (level() instanceof ServerLevel serverLevel) {
                onControlEnded(serverLevel);
            }
            ejectPassengers();
        }
        super.onRemovedFromLevel();
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {}

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {}
}
