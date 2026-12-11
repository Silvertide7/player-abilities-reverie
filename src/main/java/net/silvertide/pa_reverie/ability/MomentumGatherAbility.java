package net.silvertide.pa_reverie.ability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class MomentumGatherAbility extends PassiveAbility {
    private static final int MAX_LEVEL = 2;

    private final TagKey<Item> toolTag;
    private final TagKey<Block> gatheredBlockTag;
    private final TagKey<Item> pulledItemTag;
    private final Supplier<? extends Ability> meterHolder;
    private final BooleanSupplier isAnotherAbilityBreakingBlocks;

    public MomentumGatherAbility(TagKey<Item> toolTag, TagKey<Block> gatheredBlockTag, TagKey<Item> pulledItemTag,
                                 Supplier<? extends Ability> meterHolder, BooleanSupplier isAnotherAbilityBreakingBlocks) {
        this.toolTag = toolTag;
        this.gatheredBlockTag = gatheredBlockTag;
        this.pulledItemTag = pulledItemTag;
        this.meterHolder = meterHolder;
        this.isAnotherAbilityBreakingBlocks = isAnotherAbilityBreakingBlocks;
    }

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    public void gatherDropsIfChoppedByHandAtThreshold(BlockDropsEvent event) {
        if (event.getBreaker() instanceof ServerPlayer player
                && !(player instanceof FakePlayer)
                && event.getTool().is(toolTag)
                && event.getState().is(gatheredBlockTag)
                && !isAnotherAbilityBreakingBlocks.getAsBoolean()
                && AbilityAPI.getPassiveLevel(player, this) > 0
                && isMeterAtThreshold(player)) {
            PlayerBlockBreaker.deliverDropsToPlayer(event.getDrops(), player);
        }
    }

    public void pullNearbyItemsIfDue(ServerPlayer player) {
        if (player.tickCount % ServerConfigs.WOODPILE_PICKUP_INTERVAL_TICKS.get() != 0
                || player instanceof FakePlayer
                || player.isSpectator()
                || !player.getMainHandItem().is(toolTag)
                || AbilityAPI.getPassiveLevel(player, this) < MAX_LEVEL
                || !isMeterAtThreshold(player)) {
            return;
        }
        double radius = ServerConfigs.WOODPILE_PICKUP_RADIUS.get();
        player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(radius),
                        item -> item.getItem().is(pulledItemTag)
                                && !item.hasPickUpDelay()
                                && item.distanceToSqr(player) <= radius * radius)
                .forEach(item -> item.playerTouch(player));
    }

    private boolean isMeterAtThreshold(ServerPlayer player) {
        return AbilityAPI.getResourceValue(player, meterHolder.get()) >= ServerConfigs.WOODPILE_MIN_STACKS.get();
    }
}
