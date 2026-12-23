package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.compat.PmmoCompat;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

import java.util.ArrayList;
import java.util.List;

public final class GlintStrikeBonuses {
    public static final TagKey<Block> ORE_BLOOM_REPLACEABLE =
            TagKey.create(Registries.BLOCK, PAReverie.id("ore_bloom_replaceable"));
    public static final ResourceKey<LootTable> GEM_POCKET_LOOT_TABLE =
            ResourceKey.create(Registries.LOOT_TABLE, PAReverie.id("gameplay/glint_gem_pocket"));
    public static final ResourceLocation SOURCE_OF_ECHO_GLINTS = PAReverie.id("echo_glint");
    private static final int TICKS_PER_SECOND = 20;
    private static final float ORE_BLOOM_SOUND_VOLUME = 0.8f;
    private static final float ORE_BLOOM_SOUND_PITCH = 1.4f;
    private static final float GEM_POCKET_SOUND_VOLUME = 0.9f;
    private static final float GEM_POCKET_SOUND_PITCH = 1.2f;

    private enum Bonus {
        EXPERIENCE_BOTTLES(ServerConfigs.GLINT_BONUS_EXPERIENCE_BOTTLES_WEIGHT,
                ServerConfigs.GLINT_BONUS_EXPERIENCE_BOTTLES_LOWEST_TIER),
        WHETSTONE(ServerConfigs.GLINT_BONUS_WHETSTONE_WEIGHT, ServerConfigs.GLINT_BONUS_WHETSTONE_LOWEST_TIER),
        PMMO_SURGE(ServerConfigs.GLINT_BONUS_PMMO_SURGE_WEIGHT, ServerConfigs.GLINT_BONUS_PMMO_SURGE_LOWEST_TIER),
        MINERS_RUSH(ServerConfigs.GLINT_BONUS_MINERS_RUSH_WEIGHT, ServerConfigs.GLINT_BONUS_MINERS_RUSH_LOWEST_TIER),
        ORE_BLOOM(ServerConfigs.GLINT_BONUS_ORE_BLOOM_WEIGHT, ServerConfigs.GLINT_BONUS_ORE_BLOOM_LOWEST_TIER),
        ECHO_GLINT(ServerConfigs.GLINT_BONUS_ECHO_GLINT_WEIGHT, ServerConfigs.GLINT_BONUS_ECHO_GLINT_LOWEST_TIER),
        GEM_POCKET(ServerConfigs.GLINT_BONUS_GEM_POCKET_WEIGHT, ServerConfigs.GLINT_BONUS_GEM_POCKET_LOWEST_TIER);

        private final ModConfigSpec.IntValue weight;
        private final ModConfigSpec.IntValue lowestTier;

        Bonus(ModConfigSpec.IntValue weight, ModConfigSpec.IntValue lowestTier) {
            this.weight = weight;
            this.lowestTier = lowestTier;
        }

        private int weightAtTier(int tier) {
            if (tier < lowestTier.get() || (this == PMMO_SURGE && !PmmoCompat.isLoaded())) {
                return 0;
            }
            return weight.get();
        }
    }

    private GlintStrikeBonuses() {
    }

    public static void roll(BlockDropsEvent event, ServerPlayer player, GlintStrikeEvent strike) {
        RandomSource random = player.getRandom();
        List<BlockPos> bloomableBlocks = null;
        for (int roll = 0; roll < strike.getBonusRolls(); roll++) {
            Bonus bonus = pickByWeight(strike.getTier(), random);
            if (bonus == null) {
                return;
            }
            switch (bonus) {
                case EXPERIENCE_BOTTLES -> dropAtTheOre(event, new ItemStack(Items.EXPERIENCE_BOTTLE,
                        1 + random.nextInt(ServerConfigs.GLINT_BONUS_MOST_EXPERIENCE_BOTTLES.get())));
                case WHETSTONE -> repairThePickaxe(player);
                case PMMO_SURGE -> strike.setExtraPmmoXpFraction(strike.getExtraPmmoXpFraction()
                        + ServerConfigs.GLINT_BONUS_PMMO_SURGE_FRACTION.get());
                case MINERS_RUSH -> player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED,
                        ServerConfigs.GLINT_BONUS_MINERS_RUSH_SECONDS.get() * TICKS_PER_SECOND,
                        ServerConfigs.GLINT_BONUS_MINERS_RUSH_HASTE_LEVEL.get() - 1));
                case ORE_BLOOM -> {
                    if (bloomableBlocks == null) {
                        bloomableBlocks = bloomableBlocksAround(event.getLevel(), player, event.getPos());
                    }
                    bloomOre(event.getLevel(), player, event.getState(), bloomableBlocks, random);
                }
                case ECHO_GLINT -> echoAGlintUnlessAnAbilityIsBreakingTheVein(player, strike);
                case GEM_POCKET -> openAGemPocket(event, player);
            }
        }
    }

    private static Bonus pickByWeight(int tier, RandomSource random) {
        int totalWeight = 0;
        for (Bonus bonus : Bonus.values()) {
            totalWeight += bonus.weightAtTier(tier);
        }
        if (totalWeight <= 0) {
            return null;
        }
        int pick = random.nextInt(totalWeight);
        for (Bonus bonus : Bonus.values()) {
            pick -= bonus.weightAtTier(tier);
            if (pick < 0) {
                return bonus;
            }
        }
        return null;
    }

    private static void dropAtTheOre(BlockDropsEvent event, ItemStack stack) {
        BlockPos pos = event.getPos();
        ItemEntity drop = new ItemEntity(event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    private static void repairThePickaxe(ServerPlayer player) {
        ItemStack pickaxe = player.getMainHandItem();
        if (pickaxe.isDamageableItem()) {
            int repair = (int) Math.ceil(pickaxe.getMaxDamage()
                    * ServerConfigs.GLINT_BONUS_WHETSTONE_REPAIR_FRACTION.get());
            pickaxe.setDamageValue(Math.max(0, pickaxe.getDamageValue() - repair));
        }
    }

    private static void echoAGlintUnlessAnAbilityIsBreakingTheVein(ServerPlayer player, GlintStrikeEvent strike) {
        if (PlayerBlockBreaker.isAbilityBreakInProgress()) {
            return;
        }
        ReverieAbilities.GLINT.get().tryLightNearestInVein(player, strike.getPos(), strike.getState(),
                ReverieAbilities.GLINT.get().lifetimeTicksOfRolledGlint(player), SOURCE_OF_ECHO_GLINTS,
                strike.getTier() - 1);
    }

    private static void openAGemPocket(BlockDropsEvent event, ServerPlayer player) {
        ServerLevel level = event.getLevel();
        LootTable gemPocket = level.getServer().reloadableRegistries().getLootTable(GEM_POCKET_LOOT_TABLE);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(event.getPos()))
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);
        gemPocket.getRandomItems(params).forEach(stack -> dropAtTheOre(event, stack));
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                GEM_POCKET_SOUND_VOLUME, GEM_POCKET_SOUND_PITCH);
    }

    private static List<BlockPos> bloomableBlocksAround(ServerLevel level, ServerPlayer player, BlockPos struckPos) {
        int radius = ServerConfigs.GLINT_BONUS_ORE_BLOOM_RADIUS.get();
        List<BlockPos> bloomable = new ArrayList<>();
        for (BlockPos candidate : BlockPos.betweenClosed(struckPos.offset(-radius, -radius, -radius),
                struckPos.offset(radius, radius, radius))) {
            if (level.getBlockState(candidate).is(ORE_BLOOM_REPLACEABLE) && level.mayInteract(player, candidate)) {
                bloomable.add(candidate.immutable());
            }
        }
        return bloomable;
    }

    private static void bloomOre(ServerLevel level, ServerPlayer player, BlockState ore, List<BlockPos> bloomable,
                                 RandomSource random) {
        int blooms = Math.min(ServerConfigs.GLINT_BONUS_ORE_BLOOM_BLOCKS.get(), bloomable.size());
        for (int bloom = 0; bloom < blooms; bloom++) {
            BlockPos pos = bloomable.remove(random.nextInt(bloomable.size()));
            level.setBlockAndUpdate(pos, ore);
            level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    8, 0.4, 0.4, 0.4, 0.0);
        }
        if (blooms > 0) {
            player.playNotifySound(SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS,
                    ORE_BLOOM_SOUND_VOLUME, ORE_BLOOM_SOUND_PITCH);
        }
    }
}
