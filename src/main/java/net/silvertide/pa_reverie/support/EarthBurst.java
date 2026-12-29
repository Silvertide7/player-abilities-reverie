package net.silvertide.pa_reverie.support;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class EarthBurst {
    private static final int CLODS = 6;
    private static final int CRUMBS = 60;
    private static final double CRUMB_SPREAD = 0.8;
    private static final double CLOD_SIDEWAYS_SPEED = 0.25;
    private static final double SLOWEST_CLOD_RISE = 0.3;
    private static final double FASTEST_CLOD_RISE = 0.6;

    private EarthBurst() {
    }

    public static void eruptAt(ServerLevel level, Vec3 feet, BlockState earth) {
        kickUpEarth(level, feet, earth);
        for (int i = 0; i < CLODS; i++) {
            throwClod(level, feet, earth);
        }
    }

    public static void kickUpEarth(ServerLevel level, Vec3 feet, BlockState earth) {
        level.playSound(null, feet.x, feet.y, feet.z, earth.getSoundType().getBreakSound(),
                SoundSource.PLAYERS, 1.5f, 0.5f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, earth), feet.x, feet.y + 0.2, feet.z,
                CRUMBS, CRUMB_SPREAD, 0.1, CRUMB_SPREAD, 0.15);
    }

    private static void throwClod(ServerLevel level, Vec3 feet, BlockState earth) {
        FallingBlockEntity clod = new FallingBlockEntity(EntityType.FALLING_BLOCK, level);
        CompoundTag vanishesOnLanding = new CompoundTag();
        vanishesOnLanding.put("BlockState", NbtUtils.writeBlockState(earth));
        vanishesOnLanding.putBoolean("CancelDrop", true);
        vanishesOnLanding.putBoolean("DropItem", false);
        clod.load(vanishesOnLanding);
        clod.setPos(feet.add(0, 0.5, 0));
        clod.setStartPos(clod.blockPosition());
        RandomSource random = level.random;
        clod.setDeltaMovement(
                (random.nextDouble() * 2 - 1) * CLOD_SIDEWAYS_SPEED,
                SLOWEST_CLOD_RISE + random.nextDouble() * (FASTEST_CLOD_RISE - SLOWEST_CLOD_RISE),
                (random.nextDouble() * 2 - 1) * CLOD_SIDEWAYS_SPEED);
        level.addFreshEntity(clod);
    }
}
