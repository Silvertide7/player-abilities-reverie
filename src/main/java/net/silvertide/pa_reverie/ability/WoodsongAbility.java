package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.silvertide.pa_reverie.compat.PmmoCompat;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.AbilityPower;
import net.silvertide.pa_reverie.support.TreeScanner;
import net.silvertide.pa_reverie.support.TreeYields;
import net.silvertide.pa_reverie.support.WoodsongCastData;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityUseType;
import net.silvertide.player_abilities.api.UseMovement;
import net.silvertide.player_abilities.config.AbilityConfigs;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class WoodsongAbility extends HarvestAbility {
    private static final int MIN_RADIUS = 4;
    private static final int MAX_RADIUS_CAP = 40;
    private static final int PARTICLE_RING_POINTS = 24;
    private static final int PARTICLES_PER_RING_POINT = 2;
    private static final int PARTICLE_RING_TICK_INTERVAL = 3;

    @Override
    public AbilityUseType getUseType() {
        return AbilityUseType.CHARGED;
    }

    @Override
    public int getUseTicks(int level) {
        return 200;
    }

    @Override
    public boolean requiresStationary() {
        return true;
    }

    @Override
    public boolean requiresOnGround() {
        return true;
    }

    @Override
    public UseMovement getUseMovement(int level) {
        return UseMovement.FROZEN;
    }

    @Override
    public int getCooldownTicks(int level) {
        return byLevel(level,
                ServerConfigs.WOODSONG_COOLDOWN_SECONDS_LEVEL_1.get(),
                ServerConfigs.WOODSONG_COOLDOWN_SECONDS_LEVEL_2.get(),
                ServerConfigs.WOODSONG_COOLDOWN_SECONDS_LEVEL_3.get()) * TICKS_PER_SECOND;
    }

    @Override
    public void onUseStart(ServerPlayer player, int level) {
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void onUseTick(ServerPlayer player, int level, int elapsedTicks, int totalTicks) {
        ServerLevel serverLevel = player.serverLevel();
        WoodsongCastData castData;
        if (AbilityAPI.getUseData(player) instanceof WoodsongCastData existing) {
            castData = existing;
        } else {
            castData = new WoodsongCastData(byLevel(level,
                    ServerConfigs.WOODSONG_MAX_TREES_LEVEL_1.get(),
                    ServerConfigs.WOODSONG_MAX_TREES_LEVEL_2.get(),
                    ServerConfigs.WOODSONG_MAX_TREES_LEVEL_3.get())
                    + (int) player.getAttributeValue(ReverieAttributes.WOODSONG_TREE_CAPACITY));
            AbilityAPI.setUseData(player, castData);
        }
        float chargeFraction = Math.min(1.0f, elapsedTicks / (float) totalTicks);
        int maxRadius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS_CAP,
                AbilityPower.scaled(player, byLevel(level,
                        ServerConfigs.WOODSONG_BASE_RADIUS_LEVEL_1.get(),
                        ServerConfigs.WOODSONG_BASE_RADIUS_LEVEL_2.get(),
                        ServerConfigs.WOODSONG_BASE_RADIUS_LEVEL_3.get()))
                        + (int) player.getAttributeValue(ReverieAttributes.WOODSONG_RADIUS)));
        int targetRadius = MIN_RADIUS + Math.round(chargeFraction * (maxRadius - MIN_RADIUS));
        int lastScanned = castData.getLastScannedRadius();
        if (targetRadius > lastScanned && !castData.hasFoundMaxTrees()) {
            BlockPos center = player.blockPosition();
            int startRadius = Math.max(lastScanned + 1, MIN_RADIUS);
            for (int radius = startRadius; radius <= targetRadius; radius++) {
                TreeScanner.scanShell(serverLevel, center, radius, castData);
            }
            castData.setLastScannedRadius(targetRadius);
        }
        if (player.tickCount % PARTICLE_RING_TICK_INTERVAL == 0) {
            spawnScanRingParticles(serverLevel, player, Math.max(targetRadius, MIN_RADIUS));
        }
    }

    @Override
    public void onUseComplete(ServerPlayer player, int level, boolean cancelled) {
        if (!cancelled) {
            AbilityAPI.addResourceValue(player, ReverieAbilities.FELLERS_MOMENTUM.get(),
                    (int) player.getAttributeValue(ReverieAttributes.WOODSONG_MOMENTUM));
        }
        if (AbilityAPI.getUseData(player) instanceof WoodsongCastData castData
                && castData.hasFoundAnyTrees()) {
            awardYield(player, level, castData);
            if (cancelled) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.0f);
                if (!player.isCreative()) {
                    AbilityAPI.setCooldown(player, this, AbilityConfigs.cooldownTicks(player, this, level));
                }
            }
        }
    }

    private static void awardYield(ServerPlayer player, int abilityLevel, WoodsongCastData castData) {
        ServerLevel level = player.serverLevel();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        BlockPos dropPos = player.blockPosition();
        double yieldBonus = player.getAttributeValue(ReverieAttributes.WOODSONG_YIELD);
        int minLogsPerTree = byLevel(abilityLevel,
                ServerConfigs.WOODSONG_MIN_LOGS_PER_TREE_LEVEL_1.get(),
                ServerConfigs.WOODSONG_MIN_LOGS_PER_TREE_LEVEL_2.get(),
                ServerConfigs.WOODSONG_MIN_LOGS_PER_TREE_LEVEL_3.get());
        int maxLogsPerTree = byLevel(abilityLevel,
                ServerConfigs.WOODSONG_MAX_LOGS_PER_TREE_LEVEL_1.get(),
                ServerConfigs.WOODSONG_MAX_LOGS_PER_TREE_LEVEL_2.get(),
                ServerConfigs.WOODSONG_MAX_LOGS_PER_TREE_LEVEL_3.get());
        Map<Block, Integer> logsGivenByBlock = new HashMap<>();
        castData.forEachFoundTree((logBlock, treeCount) -> {
            TreeYields.TreeYield yield = TreeYields.lookup(logBlock);
            if (yield == null) {
                return;
            }
            int totalLogs = withYieldBonus(yieldBonus,
                    rollPerTreeInclusive(random, minLogsPerTree, maxLogsPerTree, treeCount));
            int totalLeaves = withYieldBonus(yieldBonus,
                    rollPerTreeInclusive(random, ServerConfigs.WOODSONG_MIN_LEAVES_PER_TREE.get(),
                            ServerConfigs.WOODSONG_MAX_LEAVES_PER_TREE.get(), treeCount));
            int totalSticks = withYieldBonus(yieldBonus,
                    rollBonus(random, ServerConfigs.WOODSONG_MAX_BONUS_STICKS_PER_TREE.get(), treeCount));
            int totalSaplings = withYieldBonus(yieldBonus,
                    rollBonus(random, ServerConfigs.WOODSONG_MAX_BONUS_SAPLINGS_PER_TREE.get(), treeCount));
            logsGivenByBlock.merge(logBlock, totalLogs, Integer::sum);
            dropToPlayer(level, dropPos, player, new ItemStack(logBlock, totalLogs));
            dropToPlayer(level, dropPos, player, new ItemStack(yield.leaves(), totalLeaves));
            dropToPlayer(level, dropPos, player, new ItemStack(Items.STICK, totalSticks));
            dropToPlayer(level, dropPos, player, new ItemStack(yield.sapling(), totalSaplings));
        });
        PmmoCompat.awardBlockBreakXp(player, logsGivenByBlock, byLevel(abilityLevel,
                ServerConfigs.WOODSONG_XP_FRACTION_LEVEL_1.get().floatValue(),
                ServerConfigs.WOODSONG_XP_FRACTION_LEVEL_2.get().floatValue(),
                ServerConfigs.WOODSONG_XP_FRACTION_LEVEL_3.get().floatValue()));
        level.sendParticles(ParticleTypes.COMPOSTER,
                dropPos.getX() + 0.5, dropPos.getY() + 1.0, dropPos.getZ() + 0.5,
                32, 0.5, 0.5, 0.5, 0.0);
    }

    private static int withYieldBonus(double yieldBonus, int amount) {
        return (int) (amount * (1.0 + yieldBonus));
    }

    private static int rollBonus(ThreadLocalRandom random, int maxPerTree, int treeCount) {
        int max = maxPerTree * treeCount;
        return max <= 0 ? 0 : random.nextInt(max + 1);
    }

    private static int rollPerTreeInclusive(ThreadLocalRandom random, int minPerTree, int maxPerTree, int treeCount) {
        int maxPerTreeNotBelowMin = Math.max(minPerTree, maxPerTree);
        int total = 0;
        for (int i = 0; i < treeCount; i++) {
            total += random.nextInt(minPerTree, maxPerTreeNotBelowMin + 1);
        }
        return total;
    }

    private static void dropToPlayer(Level level, BlockPos pos, Player player, ItemStack stack) {
        while (!stack.isEmpty()) {
            ItemStack fullStackOrLess = stack.split(stack.getMaxStackSize());
            if (!player.getInventory().add(fullStackOrLess)) {
                Block.popResource(level, pos, fullStackOrLess);
            }
        }
    }

    private static void spawnScanRingParticles(ServerLevel level, LivingEntity entity, int radius) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double cx = entity.getX();
        double cy = entity.getY() + 0.1;
        double cz = entity.getZ();
        double angleJitter = (Math.PI * 2.0) / (PARTICLE_RING_POINTS * 2);
        for (int i = 0; i < PARTICLE_RING_POINTS; i++) {
            double theta = (Math.PI * 2.0 * i) / PARTICLE_RING_POINTS
                    + (random.nextDouble() * 2.0 - 1.0) * angleJitter;
            double r = radius + (random.nextDouble() * 0.8 - 0.4);
            double x = cx + Math.cos(theta) * r;
            double z = cz + Math.sin(theta) * r;
            double y = cy + 0.2 + random.nextDouble() * 0.8;
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                    x, y, z, PARTICLES_PER_RING_POINT, 0.15, 0.1, 0.15, 0.02);
        }
    }
}
