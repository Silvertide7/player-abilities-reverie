package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResource;
import net.silvertide.player_abilities.api.AbilityResourceAmount;
import net.silvertide.player_abilities.api.AbilityResourceColors;
import net.silvertide.player_abilities.api.AbilityResourceCost;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

public final class MomentumAbility extends PassiveAbility {
    public static final int MAX_STACKS = 10;
    private static final int HOLD_TICKS_LEVEL_1 = 60;
    private static final int HOLD_TICKS_LEVEL_2 = 120;
    private static final int DECAY_INTERVAL_TICKS = 40;
    private static final int STACKS_PER_SURGING_GAIN = 2;
    private static final float STACK_GAINED_VOLUME = 0.4f;
    private static final float STACK_GAINED_PITCH_AT_FIRST_STACK = 0.8f;
    private static final float STACK_GAINED_PITCH_JUST_BELOW_MAX = 1.6f;
    private static final float HIGHEST_PLAYABLE_PITCH = 2.0f;
    private static final float MAX_REACHED_VOLUME = 0.7f;
    private static final float MAX_REACHED_PITCH = 1.0f;

    private final TagKey<Item> toolTag;
    private final TagKey<Block> stackGrantingBlockTag;
    private final ResourceLocation boostedAttributeId;
    private final AbilityResourceColors colors;
    private final DoubleSupplier attributeBonusPerStack;
    private final BooleanSupplier isAnotherAbilityBreakingBlocks;
    private final Holder<Attribute> extraHoldSecondsAttribute;
    private final Holder<Attribute> surgeChanceAttribute;
    private final AbilityResourceCost fullMeter;
    private final Map<ServerPlayer, Integer> serverTickOfLastGainByPlayer = new WeakHashMap<>();

    public MomentumAbility(TagKey<Item> toolTag, TagKey<Block> stackGrantingBlockTag,
                           ResourceLocation boostedAttributeId, AbilityResourceColors colors,
                           DoubleSupplier attributeBonusPerStack, BooleanSupplier isAnotherAbilityBreakingBlocks,
                           Holder<Attribute> extraHoldSecondsAttribute, Holder<Attribute> surgeChanceAttribute) {
        this.toolTag = toolTag;
        this.stackGrantingBlockTag = stackGrantingBlockTag;
        this.boostedAttributeId = boostedAttributeId;
        this.colors = colors;
        this.attributeBonusPerStack = attributeBonusPerStack;
        this.isAnotherAbilityBreakingBlocks = isAnotherAbilityBreakingBlocks;
        this.extraHoldSecondsAttribute = extraHoldSecondsAttribute;
        this.surgeChanceAttribute = surgeChanceAttribute;
        this.fullMeter = new AbilityResourceCost(this, AbilityResourceAmount.FULL, AbilityResourceAmount.NONE);
    }

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    @Override
    public Optional<AbilityResource> getResource(int level) {
        return Optional.of(new AbilityResource(MAX_STACKS,
                byLevel(level, HOLD_TICKS_LEVEL_1, HOLD_TICKS_LEVEL_2), DECAY_INTERVAL_TICKS, colors));
    }

    @Override
    public int adjustResourceHoldTicks(ServerPlayer player, int level, int resolvedTicks) {
        return resolvedTicks + (int) Math.round(
                player.getAttributeValue(extraHoldSecondsAttribute) * HarvestAbility.TICKS_PER_SECOND);
    }

    @Override
    public void onResourceChanged(ServerPlayer player, int level, int oldValue, int newValue) {
        AttributeInstance boostedAttribute = BuiltInRegistries.ATTRIBUTE.getHolder(boostedAttributeId)
                .map(player::getAttribute)
                .orElse(null);
        if (boostedAttribute == null) {
            return;
        }
        boostedAttribute.removeModifier(getId());
        if (newValue > 0) {
            boostedAttribute.addTransientModifier(new AttributeModifier(getId(),
                    newValue * attributeBonusPerStack.getAsDouble(), AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public void gainStackIfPlayerBrokeBlockWithTool(ServerPlayer player, BlockPos brokenPos, BlockState brokenBlock) {
        if (!player.getMainHandItem().is(toolTag)
                || !brokenBlock.is(stackGrantingBlockTag)
                || PlacedBlocks.isPlaced(player.serverLevel(), brokenPos)
                || isAnotherAbilityBreakingBlocks.getAsBoolean()
                || !AbilityAPI.canHoldResource(player, this)) {
            return;
        }
        int serverTick = player.server.getTickCount();
        Integer serverTickOfLastGain = serverTickOfLastGainByPlayer.put(player, serverTick);
        if (serverTickOfLastGain != null && serverTickOfLastGain == serverTick) {
            return;
        }
        int stacksBefore = AbilityAPI.getResourceValue(player, this);
        int stacksAfter = AbilityAPI.addResourceValue(player, this, rollStacksGained(player));
        if (stacksAfter > stacksBefore) {
            playStackGainedSound(player, stacksAfter);
        }
    }

    private int rollStacksGained(ServerPlayer player) {
        double surgeChance = player.getAttributeValue(surgeChanceAttribute);
        return surgeChance > 0 && player.getRandom().nextDouble() < surgeChance ? STACKS_PER_SURGING_GAIN : 1;
    }

    private void playStackGainedSound(ServerPlayer player, int stacks) {
        if (AbilityAPI.meetsResourceCost(player, fullMeter)) {
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS,
                    MAX_REACHED_VOLUME, MAX_REACHED_PITCH);
            return;
        }
        float progressTowardJustBelowMax = (stacks - 1) / (float) Math.max(1, MAX_STACKS - 2);
        float pitch = Math.min(HIGHEST_PLAYABLE_PITCH, Mth.lerp(progressTowardJustBelowMax,
                STACK_GAINED_PITCH_AT_FIRST_STACK, STACK_GAINED_PITCH_JUST_BELOW_MAX));
        player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS,
                STACK_GAINED_VOLUME, pitch);
    }
}
