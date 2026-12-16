package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.pa_reverie.support.TreeScanner;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResourceAmount;
import net.silvertide.player_abilities.api.AbilityResourceCost;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class MomentumEchoAbility extends PassiveAbility {
    private static final List<Vec3i> NEIGHBORS_HIGHEST_FIRST_STRAIGHT_UP_LEADING =
            TreeScanner.FACE_EDGE_AND_CORNER_NEIGHBORS.stream()
                    .sorted(Comparator.<Vec3i>comparingInt(Vec3i::getY).reversed()
                            .thenComparingInt(offset -> Math.abs(offset.getX()) + Math.abs(offset.getZ())))
                    .toList();
    private static final int DURABILITY_KEPT_FOR_THE_CHOP_IN_PROGRESS_AND_TO_SPARE_THE_AXE = 2;
    private static final float ECHO_SOUND_VOLUME = 0.5f;
    private static final float ECHO_SOUND_PITCH = 0.6f;

    private final TagKey<Item> toolTag;
    private final TagKey<Block> echoingBlockTag;
    private final Supplier<? extends Ability> meterHolder;
    private final BooleanSupplier isAnotherAbilityBreakingBlocks;
    private final Holder<Attribute> extraBonusLogChanceAttribute;
    private boolean echoInProgress = false;

    public MomentumEchoAbility(TagKey<Item> toolTag, TagKey<Block> echoingBlockTag,
                                Supplier<? extends Ability> meterHolder, BooleanSupplier isAnotherAbilityBreakingBlocks,
                                Holder<Attribute> extraBonusLogChanceAttribute) {
        this.toolTag = toolTag;
        this.echoingBlockTag = echoingBlockTag;
        this.meterHolder = meterHolder;
        this.isAnotherAbilityBreakingBlocks = isAnotherAbilityBreakingBlocks;
        this.extraBonusLogChanceAttribute = extraBonusLogChanceAttribute;
    }

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    public boolean isEchoing() {
        return echoInProgress;
    }

    public void echoIfMeterFull(ServerPlayer player, BlockPos brokenPos, BlockState brokenState) {
        int level = AbilityAPI.getPassiveLevel(player, this);
        if (echoInProgress
                || level <= 0
                || player.isCreative()
                || !player.getMainHandItem().is(toolTag)
                || !brokenState.is(echoingBlockTag)
                || PlacedBlocks.isPlaced(player.serverLevel(), brokenPos)
                || isAnotherAbilityBreakingBlocks.getAsBoolean()
                || !AbilityAPI.meetsResourceCost(player, requiredMeter())) {
            return;
        }
        int echoCount = rollEchoCount(player, level);
        if (echoCount <= 0) {
            return;
        }
        echoInProgress = true;
        try {
            boolean deliverLogsToPlayer = level >= ServerConfigs.SPLIT_THE_GRAIN_DELIVER_LOGS_MIN_LEVEL.get();
            echoUpward(player, brokenPos, brokenState.getBlock(), echoCount, deliverLogsToPlayer);
        } finally {
            echoInProgress = false;
        }
    }

    private AbilityResourceCost requiredMeter() {
        return new AbilityResourceCost(meterHolder.get(), AbilityResourceAmount.FULL, AbilityResourceAmount.NONE);
    }

    private int rollEchoCount(ServerPlayer player, int level) {
        int guaranteedLogs = byLevel(level,
                ServerConfigs.SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_1.get(),
                ServerConfigs.SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_2.get(),
                ServerConfigs.SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_3.get());
        double bonusLogChance = switch (Math.min(level, 3)) {
            case 1 -> ServerConfigs.SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_1.get();
            case 2 -> ServerConfigs.SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_2.get();
            default -> ServerConfigs.SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_3.get();
        };
        double bonusLogChanceWithAttribute = Math.min(1.0,
                bonusLogChance + player.getAttributeValue(extraBonusLogChanceAttribute));
        return guaranteedLogs + (player.getRandom().nextDouble() < bonusLogChanceWithAttribute ? 1 : 0);
    }

    private static void echoUpward(ServerPlayer player, BlockPos brokenPos, Block logBlock, int echoCount,
                                   boolean deliverLogsToPlayer) {
        ServerLevel level = player.serverLevel();
        ItemStack axe = player.getMainHandItem();
        Set<BlockPos> visited = new HashSet<>(Set.of(brokenPos));
        BlockPos from = brokenPos;
        for (int echo = 0; echo < echoCount; echo++) {
            Optional<BlockPos> next = nextLog(level, from, logBlock, visited);
            if (next.isEmpty() || player.getMainHandItem() != axe || isAxeTooWornToEcho(axe)
                    || !PlayerBlockBreaker.destroyAsPlayer(player, next.get(), deliverLogsToPlayer)) {
                return;
            }
            player.playNotifySound(SoundEvents.WOOD_HIT, SoundSource.PLAYERS, ECHO_SOUND_VOLUME, ECHO_SOUND_PITCH);
            from = next.get();
            visited.add(from);
        }
    }

    private static Optional<BlockPos> nextLog(ServerLevel level, BlockPos from, Block logBlock, Set<BlockPos> visited) {
        return NEIGHBORS_HIGHEST_FIRST_STRAIGHT_UP_LEADING.stream()
                .map(from::offset)
                .filter(candidate -> !visited.contains(candidate) && level.getBlockState(candidate).is(logBlock))
                .findFirst();
    }

    private static boolean isAxeTooWornToEcho(ItemStack axe) {
        return axe.isDamageableItem()
                && axe.getMaxDamage() - axe.getDamageValue() <= DURABILITY_KEPT_FOR_THE_CHOP_IN_PROGRESS_AND_TO_SPARE_THE_AXE;
    }
}
