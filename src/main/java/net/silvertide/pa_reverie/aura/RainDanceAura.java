package net.silvertide.pa_reverie.aura;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.AbilityPower;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.aura.Aura;
import net.silvertide.player_abilities.api.aura.AuraInstance;
import net.silvertide.player_abilities.api.aura.AuraVisibility;

import java.util.List;
import java.util.function.Consumer;

public final class RainDanceAura extends Aura {
    private static final int[] RADIUS_BY_TIER = {3, 4, 5};
    private static final int PULSE_INTERVAL_TICKS = 4;
    private static final double CROP_STAGES_PER_SECOND = 0.4;
    private static final double TICKS_PER_SECOND = 20.0;
    private static final double CROP_GROWTH_CHANCE_PER_PULSE =
            CROP_STAGES_PER_SECOND * PULSE_INTERVAL_TICKS / TICKS_PER_SECOND;
    private static final int SCAN_LAYERS_BELOW_FEET = 2;
    private static final int SCAN_LAYERS_ABOVE_FEET = 1;
    private static final int MOISTURE_FULL = 7;
    private static final int RAIN_DROPS_PER_PULSE = 12;
    private static final double RAIN_SPAWN_HEIGHT_ABOVE_HEAD = 3.0;
    private static final double RAIN_HORIZONTAL_JITTER = 0.25;
    private static final int RAIN_SOUND_INTERVAL_TICKS = 36;
    private static final int DISPLAY_COLOR = 0x4A90E2;

    public static int radiusForLevel(int level) {
        return RADIUS_BY_TIER[Math.clamp(level - 1, 0, RADIUS_BY_TIER.length - 1)];
    }

    public static boolean hasFieldAround(Level level, BlockPos center, int radius) {
        boolean[] found = {false};
        forEachFieldBlock(center, radius, (pos) -> {
            BlockState state = level.getBlockState(pos);
            if (isDryFarmland(state) || isUnripeCrop(state)) {
                found[0] = true;
            }
        });
        return found[0];
    }

    @Override
    public double getRadius(int level) {
        return radiusForLevel(level);
    }

    @Override
    public int getPulseIntervalTicks() {
        return PULSE_INTERVAL_TICKS;
    }

    @Override
    public int getColorRgb() {
        return DISPLAY_COLOR;
    }

    @Override
    public AuraVisibility getRingVisibility() {
        return AuraVisibility.OWNER_ONLY;
    }

    @Override
    public boolean canAffect(ServerPlayer owner, AuraInstance instance, LivingEntity entity) {
        return false;
    }

    @Override
    public void onPulse(ServerPlayer owner, AuraInstance instance, List<LivingEntity> entitiesInRange) {
        if (owner.isSpectator() || AbilityAPI.isSwitchedOff(owner, ReverieAbilities.RAIN_DANCE.get())) {
            return;
        }
        ServerLevel level = owner.serverLevel();
        int radius = radiusForLevel(instance.getLevel());
        double growthChance = AbilityPower.scaled(owner, CROP_GROWTH_CHANCE_PER_PULSE);
        forEachFieldBlock(owner.blockPosition(), radius, (pos) -> {
            BlockState state = level.getBlockState(pos);
            if (isDryFarmland(state)) {
                level.setBlock(pos, state.setValue(FarmBlock.MOISTURE, MOISTURE_FULL), Block.UPDATE_CLIENTS);
            } else if (isUnripeCrop(state) && level.random.nextDouble() < growthChance) {
                growOneStageIfAllowed(level, pos.immutable(), state);
            }
        });
        spawnRainEffects(level, owner, radius);
    }

    private static void forEachFieldBlock(BlockPos center, int radius, Consumer<BlockPos> action) {
        int radiusSquared = radius * radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -SCAN_LAYERS_BELOW_FEET; dy <= SCAN_LAYERS_ABOVE_FEET; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dz * dz <= radiusSquared) {
                        action.accept(cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz));
                    }
                }
            }
        }
    }

    private static boolean isDryFarmland(BlockState state) {
        return state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) < MOISTURE_FULL;
    }

    private static boolean isUnripeCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state);
    }

    private static void growOneStageIfAllowed(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof CropBlock crop && CommonHooks.canCropGrow(level, pos, state, true)) {
            level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    private static void spawnRainEffects(ServerLevel level, ServerPlayer owner, int radius) {
        double cloudY = owner.getY() + owner.getBbHeight() + RAIN_SPAWN_HEIGHT_ABOVE_HEAD;
        for (int i = 0; i < RAIN_DROPS_PER_PULSE; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(level.random.nextDouble()) * radius;
            level.sendParticles(ParticleTypes.FALLING_WATER,
                    owner.getX() + Math.cos(angle) * distance, cloudY, owner.getZ() + Math.sin(angle) * distance,
                    1, RAIN_HORIZONTAL_JITTER, 0.0, RAIN_HORIZONTAL_JITTER, 0.0);
        }
        if (owner.tickCount % RAIN_SOUND_INTERVAL_TICKS < PULSE_INTERVAL_TICKS) {
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                    SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 0.6f, 1.0f);
        }
    }
}
