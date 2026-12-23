package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.compat.PmmoCompat;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.event.GlintChargedEvent;
import net.silvertide.pa_reverie.event.GlintEndedEvent;
import net.silvertide.pa_reverie.event.GlintFlareFadedEvent;
import net.silvertide.pa_reverie.event.GlintLitEvent;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.network.GlintPackets;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.GlintStrikeBonuses;
import net.silvertide.pa_reverie.support.OreVeins;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class GlintAbility extends PassiveAbility {
    public static final TagKey<Block> GLINT_ORES = TagKey.create(Registries.BLOCK, PAReverie.id("glint_ores"));
    public static final ResourceLocation SOURCE_OF_ROLLED_GLINTS = PAReverie.id("glint");
    public static final int FIRST_TIER = 1;
    public static final int HIGHEST_TIER_A_GLINT_SPAWNS_AT = 3;
    public static final int HIGHEST_TIER = 5;
    public static final int FABLED_TIER = 6;
    private static final int MAX_LEVEL = 3;
    private static final int GLINTS_WITHOUT_EXTRA_CAPACITY = 1;
    private static final int TICKS_A_FLARE_STAYS_PAID_AFTER_IT_LOOKS_SETTLED = 4;

    public record LitGlint(BlockPos pos, BlockState state, ResourceLocation source, int tier, int tierIfStruckNow,
                           int ticksLeft, int flareTicksLeft, int sameKindOresBrokenWhileLit) {
    }

    private static final class LitOre {
        private final ResourceKey<Level> dimension;
        private final BlockPos pos;
        private final BlockState state;
        private long endGameTime;
        private final ResourceLocation source;
        private int tier;
        private long flareEndGameTime;
        private boolean chargedWhileFlaring;
        private int sameKindOresBrokenWhileLit;

        private LitOre(ResourceKey<Level> dimension, BlockPos pos, BlockState state, long endGameTime,
                       ResourceLocation source, int tier) {
            this.dimension = dimension;
            this.pos = pos;
            this.state = state;
            this.endGameTime = endGameTime;
            this.source = source;
            this.tier = tier;
        }

        private boolean isFlaringAt(long gameTime) {
            return gameTime < flareEndGameTime;
        }

        private int tierPaidAt(long gameTime) {
            if (!isFlaringAt(gameTime)) {
                return tier;
            }
            int highestTierThisFlareCanReach = chargedWhileFlaring ? FABLED_TIER : HIGHEST_TIER;
            return Math.min(highestTierThisFlareCanReach, tier + ServerConfigs.GLINT_FLARE_TIER_BONUS.get());
        }
    }

    private final Map<UUID, List<LitOre>> litOresByPlayerId = new HashMap<>();
    private final Map<UUID, Double> pityByPlayerId = new HashMap<>();

    @Override
    public ResourceLocation getCategory() {
        return HarvestAbility.HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public void onDeactivated(ServerPlayer player, int level) {
        if (AbilityAPI.getPassiveLevel(player, this) > 0) {
            return;
        }
        pityByPlayerId.remove(player.getUUID());
        List<LitOre> litOres = litOresByPlayerId.remove(player.getUUID());
        if (litOres != null) {
            litOres.forEach(litOre -> endUnstruck(player, litOre, GlintEndedEvent.Reason.GLINT_DEACTIVATED));
        }
    }

    public void forgetGlintsOfPlayerWhoLeftOrRespawned(ServerPlayer player) {
        pityByPlayerId.remove(player.getUUID());
        List<LitOre> litOres = litOresByPlayerId.remove(player.getUUID());
        if (litOres != null) {
            litOres.forEach(litOre -> postEnded(player, litOre, GlintEndedEvent.Reason.PLAYER_LEFT));
        }
    }

    public List<BlockPos> litOrePositions(ServerPlayer player) {
        return litOresByPlayerId.getOrDefault(player.getUUID(), List.of()).stream().map(litOre -> litOre.pos).toList();
    }

    public List<LitGlint> litGlints(ServerPlayer player) {
        long gameTime = player.serverLevel().getGameTime();
        return litOresByPlayerId.getOrDefault(player.getUUID(), List.of()).stream()
                .map(litOre -> new LitGlint(litOre.pos, litOre.state, litOre.source, litOre.tier,
                        litOre.tierPaidAt(gameTime),
                        (int) Math.max(0, litOre.endGameTime - gameTime),
                        (int) Math.max(0, litOre.flareEndGameTime - gameTime),
                        litOre.sameKindOresBrokenWhileLit))
                .toList();
    }

    public int lifetimeTicksOfRolledGlint(ServerPlayer player) {
        int level = AbilityAPI.getPassiveLevel(player, this);
        return level <= 0 ? 0 : lifetimeTicksOfRolledGlint(player, level);
    }

    public boolean end(ServerPlayer player, BlockPos pos) {
        LitOre litOre = litOreOf(player, pos);
        if (litOre == null) {
            return false;
        }
        litOresByPlayerId.get(player.getUUID()).remove(litOre);
        endUnstruck(player, litOre, GlintEndedEvent.Reason.ENDED_BY_ABILITY);
        return true;
    }

    public boolean addTicks(ServerPlayer player, BlockPos pos, int ticks) {
        LitOre litOre = litOreOf(player, pos);
        if (litOre == null || ticks <= 0 || litOre.endGameTime <= player.serverLevel().getGameTime()) {
            return false;
        }
        litOre.endGameTime += ticks;
        int ticksLeft = (int) (litOre.endGameTime - player.serverLevel().getGameTime());
        PacketDistributor.sendToPlayer(player, new GlintPackets.Extended(litOre.pos, ticksLeft));
        return true;
    }

    public boolean raiseTier(ServerPlayer player, BlockPos pos) {
        LitOre litOre = litOreOf(player, pos);
        if (litOre == null || litOre.endGameTime <= player.serverLevel().getGameTime()) {
            return false;
        }
        boolean flaring = litOre.isFlaringAt(player.serverLevel().getGameTime());
        boolean canStillClimbIntoTheFabledTier = flaring && !litOre.chargedWhileFlaring;
        if (litOre.tier >= HIGHEST_TIER && !canStillClimbIntoTheFabledTier) {
            return false;
        }
        litOre.tier = Math.min(litOre.tier + 1, HIGHEST_TIER);
        if (flaring) {
            litOre.chargedWhileFlaring = true;
        }
        PacketDistributor.sendToPlayer(player, new GlintPackets.Charged(litOre.pos, litOre.tier,
                litOre.chargedWhileFlaring));
        NeoForge.EVENT_BUS.post(new GlintChargedEvent(player, litOre.pos, litOre.state, litOre.source, litOre.tier,
                litOre.tierPaidAt(player.serverLevel().getGameTime())));
        return true;
    }

    public boolean tryCreate(ServerPlayer player, BlockPos pos, int lifetimeTicks, ResourceLocation source) {
        return tryCreateAtTier(player, pos, lifetimeTicks, source, FIRST_TIER, false);
    }

    public boolean tryCreateFlare(ServerPlayer player, BlockPos pos, int lifetimeTicks, ResourceLocation source) {
        return tryCreateAtTier(player, pos, lifetimeTicks, source, FIRST_TIER, true);
    }

    public Optional<BlockPos> tryLightNearestInVein(ServerPlayer player, BlockPos fromPos, BlockState oreKind,
                                                    int lifetimeTicks, ResourceLocation source, int tier) {
        Objects.requireNonNull(source, "source");
        int level = AbilityAPI.getPassiveLevel(player, this);
        ServerLevel serverLevel = player.serverLevel();
        if (level <= 0 || lifetimeTicks <= 0 || !player.isAlive() || !serverLevel.isLoaded(fromPos)) {
            return Optional.empty();
        }
        List<LitOre> litOres = litOresOf(player);
        if (litOres.size() >= capacity(player)) {
            return Optional.empty();
        }
        List<BlockPos> candidates = lightableOresInVein(serverLevel, litOres, fromPos, oreKind);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        BlockPos litPos = randomNearest(candidates, fromPos, player.getRandom());
        light(player, litOres, litPos, level, lifetimeTicks, source, Mth.clamp(tier, FIRST_TIER, HIGHEST_TIER), false);
        return Optional.of(litPos);
    }

    public boolean tryCreateAtTier(ServerPlayer player, BlockPos pos, int lifetimeTicks, ResourceLocation source,
                                   int tier, boolean asFlare) {
        Objects.requireNonNull(source, "source");
        pos = pos.immutable();
        int level = AbilityAPI.getPassiveLevel(player, this);
        ServerLevel serverLevel = player.serverLevel();
        if (level <= 0 || lifetimeTicks <= 0 || !player.isAlive() || !serverLevel.isLoaded(pos)) {
            return false;
        }
        List<LitOre> litOres = litOresOf(player);
        if (litOres.size() >= capacity(player) || !canLight(serverLevel, litOres, pos)) {
            return false;
        }
        light(player, litOres, pos, level, lifetimeTicks, source, Mth.clamp(tier, FIRST_TIER, HIGHEST_TIER), asFlare);
        return true;
    }

    public void resolveGlintOreHarvest(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)
                || player instanceof FakePlayer
                || !event.getTool().is(ItemTags.PICKAXES)
                || !event.getState().is(GLINT_ORES)
                || PlacedBlocks.isPlaced(event.getLevel(), event.getPos())) {
            return;
        }
        boolean minedByHand = !PlayerBlockBreaker.isAbilityBreakInProgress();
        List<LitOre> litOres = litOresByPlayerId.get(player.getUUID());
        LitOre litOreMined = litOres == null ? null : litOreAt(litOres, event.getLevel().dimension(), event.getPos());
        if (minedByHand && litOres != null) {
            countBreakTowardOtherLitOresOfSameKind(litOres, litOreMined, event.getState());
        }
        if (litOreMined != null && isStillStrikeable(event, litOreMined)) {
            strike(event, player, litOres, litOreMined, minedByHand);
        } else if (litOreMined == null && minedByHand) {
            int level = AbilityAPI.getPassiveLevel(player, this);
            if (level > 0) {
                rollForGlintInVeinOf(player, level, litOresOf(player), event.getPos(), event.getState());
            }
        }
    }

    private static boolean isStillStrikeable(BlockDropsEvent event, LitOre litOre) {
        return event.getLevel().getGameTime() < litOre.endGameTime
                && OreVeins.areSameKind(event.getState(), litOre.state);
    }

    private void rollForGlintInVeinOf(ServerPlayer player, int level, List<LitOre> litOres,
                                      BlockPos minedPos, BlockState minedState) {
        if (litOres.size() >= capacity(player)) {
            return;
        }
        ServerLevel serverLevel = player.serverLevel();
        double pity = pityByPlayerId.getOrDefault(player.getUUID(), 0.0);
        if (player.getRandom().nextDouble() >= chance(player, level) + pity) {
            addPityIfTheVeinHadAnOreToLight(player, serverLevel, litOres, minedPos, minedState);
            return;
        }
        List<BlockPos> candidates = lightableOresInVein(serverLevel, litOres, minedPos, minedState);
        if (!candidates.isEmpty()) {
            pityByPlayerId.remove(player.getUUID());
            light(player, litOres, randomNearest(candidates, minedPos, player.getRandom()), level,
                    lifetimeTicksOfRolledGlint(player, level), SOURCE_OF_ROLLED_GLINTS, rolledSpawnTier(player, level),
                    false);
        }
    }

    private void addPityIfTheVeinHadAnOreToLight(ServerPlayer player, ServerLevel serverLevel, List<LitOre> litOres,
                                                 BlockPos minedPos, BlockState minedState) {
        double pityPerMiss = player.getAttributeValue(ReverieAttributes.GLINT_PITY_PER_MISS);
        if (pityPerMiss > 0 && !lightableOresInVein(serverLevel, litOres, minedPos, minedState).isEmpty()) {
            pityByPlayerId.merge(player.getUUID(), pityPerMiss, Double::sum);
        }
    }

    private static List<BlockPos> lightableOresInVein(ServerLevel serverLevel, List<LitOre> litOres,
                                                      BlockPos fromPos, BlockState oreKind) {
        return OreVeins.oresOfSameKindConnectedTo(serverLevel, fromPos, oreKind,
                        ServerConfigs.GLINT_MAX_VEIN_SCAN_BLOCKS.get()).stream()
                .filter(candidate -> canLight(serverLevel, litOres, candidate))
                .toList();
    }

    private void strike(BlockDropsEvent event, ServerPlayer player, List<LitOre> litOres, LitOre struck,
                        boolean struckByHand) {
        BlockPos pos = event.getPos();
        litOres.remove(struck);
        long gameTime = event.getLevel().getGameTime();
        boolean struckWhileFlaring = struck.isFlaringAt(gameTime);
        int tierPaid = struck.tierPaidAt(gameTime);
        Item oreBlockItem = event.getState().getBlock().asItem();
        List<ItemEntity> dropsOtherThanTheOreBlockItself = event.getDrops().stream()
                .filter(drop -> !drop.getItem().is(oreBlockItem))
                .toList();
        boolean breakDroppedStrikeableItems = !dropsOtherThanTheOreBlockItself.isEmpty();
        List<ItemStack> strikeDrops = breakDroppedStrikeableItems
                ? strikeDropsFor(event, player, tierPaid, oreBlockItem, dropsOtherThanTheOreBlockItself)
                : new ArrayList<>();
        GlintStrikeEvent strike = new GlintStrikeEvent(player, pos, event.getState(),
                AbilityAPI.getPassiveLevel(player, this),
                struck.source,
                tierPaid,
                struckWhileFlaring,
                struckByHand,
                breakDroppedStrikeableItems,
                struck.sameKindOresBrokenWhileLit,
                strikeDrops,
                extraCopiesOfDrops(player),
                ServerConfigs.GLINT_STRIKE_EXTRA_EXPERIENCE_PER_TIER.get() * tierPaid,
                ServerConfigs.GLINT_STRIKE_EXTRA_PMMO_XP_FRACTION_PER_TIER.get() * tierPaid,
                bonusRollsFor(tierPaid, struckWhileFlaring));
        NeoForge.EVENT_BUS.post(strike);
        if (breakDroppedStrikeableItems) {
            GlintStrikeBonuses.roll(event, player, strike);
            payOutStrike(event, player, strike, oreBlockItem, dropsOtherThanTheOreBlockItself);
        }
        sendEnded(player, pos, true);
        int levelAfterStrikeListeners = AbilityAPI.getPassiveLevel(player, this);
        if (struckByHand && levelAfterStrikeListeners > 0) {
            rollForGlintInVeinOf(player, levelAfterStrikeListeners, litOresOf(player), pos, event.getState());
        }
    }

    private static int bonusRollsFor(int tierPaid, boolean struckWhileFlaring) {
        int rollsForTier = switch (tierPaid) {
            case 3 -> ServerConfigs.GLINT_BONUS_ROLLS_AT_TIER_3.get();
            case 4 -> ServerConfigs.GLINT_BONUS_ROLLS_AT_TIER_4.get();
            case HIGHEST_TIER -> ServerConfigs.GLINT_BONUS_ROLLS_AT_TIER_5.get();
            case FABLED_TIER -> ServerConfigs.GLINT_BONUS_ROLLS_AT_FABLED_TIER.get();
            default -> 0;
        };
        return rollsForTier + (struckWhileFlaring ? ServerConfigs.GLINT_BONUS_ROLLS_FOR_A_FLARE.get() : 0);
    }

    private static void payOutStrike(BlockDropsEvent event, ServerPlayer player, GlintStrikeEvent strike,
                                     Item oreBlockItem, List<ItemEntity> dropsTheStrikeReplaces) {
        event.getDrops().removeAll(dropsTheStrikeReplaces);
        for (int copy = 0; copy <= strike.getExtraCopiesOfDrops(); copy++) {
            for (ItemStack stack : strike.getDrops()) {
                if (!stack.isEmpty() && !stack.is(oreBlockItem)) {
                    addInFullStacks(event, stack);
                }
            }
        }
        event.setDroppedExperience(Math.round(event.getDroppedExperience() * strike.getExperienceMultiplier())
                + strike.getExtraExperience());
        PmmoCompat.awardBlockBreakXp(player, Map.of(event.getState().getBlock(), 1), strike.getExtraPmmoXpFraction());
    }

    private static void addInFullStacks(BlockDropsEvent event, ItemStack stack) {
        int itemsLeft = stack.getCount();
        while (itemsLeft > 0) {
            int itemsInThisStack = Math.min(itemsLeft, stack.getMaxStackSize());
            event.getDrops().add(itemEntityAt(event.getLevel(), event.getPos(), stack.copyWithCount(itemsInThisStack)));
            itemsLeft -= itemsInThisStack;
        }
    }

    private static List<ItemStack> strikeDropsFor(BlockDropsEvent event, ServerPlayer player, int tier,
                                                  Item oreBlockItem, List<ItemEntity> originalDrops) {
        int extraFortuneLevels = ServerConfigs.GLINT_STRIKE_EXTRA_FORTUNE_LEVELS_PER_TIER.get() * tier;
        List<ItemStack> strikeDrops = new ArrayList<>(dropsRolledWithExtraFortune(event, player, extraFortuneLevels)
                .stream()
                .filter(stack -> !stack.is(oreBlockItem))
                .toList());
        if (strikeDrops.isEmpty()) {
            originalDrops.forEach(drop -> strikeDrops.add(drop.getItem().copy()));
        }
        int minimumCountPerDrop = ServerConfigs.GLINT_STRIKE_MINIMUM_COUNT_PER_DROP.get();
        strikeDrops.forEach(stack -> stack.setCount(Math.max(stack.getCount(), minimumCountPerDrop)));
        return strikeDrops;
    }

    private static List<ItemStack> dropsRolledWithExtraFortune(BlockDropsEvent event, ServerPlayer player,
                                                               int extraFortuneLevels) {
        ItemStack luckierTool = event.getTool().copy();
        event.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FORTUNE)
                .ifPresent(fortune -> luckierTool.enchant(fortune,
                        EnchantmentHelper.getTagEnchantmentLevel(fortune, luckierTool) + extraFortuneLevels));
        return Block.getDrops(event.getState(), event.getLevel(), event.getPos(), event.getBlockEntity(),
                player, luckierTool);
    }

    private static ItemEntity itemEntityAt(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemEntity itemEntity = new ItemEntity(level,
                pos.getX() + 0.5 + level.random.triangle(0.0, 0.25),
                pos.getY() + 0.5 - EntityType.ITEM.getHeight() / 2.0 + level.random.triangle(0.0, 0.25),
                pos.getZ() + 0.5 + level.random.triangle(0.0, 0.25),
                stack);
        itemEntity.setDefaultPickUpDelay();
        return itemEntity;
    }

    public void endGlintsThatExpiredOrLostTheirOre(ServerPlayer player) {
        List<LitOre> litOres = litOresByPlayerId.get(player.getUUID());
        if (litOres == null || litOres.isEmpty()) {
            return;
        }
        ServerLevel serverLevel = player.serverLevel();
        long gameTime = serverLevel.getGameTime();
        Map<LitOre, GlintEndedEvent.Reason> ended = null;
        List<LitOre> fadedFlares = null;
        for (LitOre litOre : litOres) {
            GlintEndedEvent.Reason endReason = reasonItEnds(player, serverLevel, litOre);
            if (endReason != null) {
                ended = ended == null ? new LinkedHashMap<>() : ended;
                ended.put(litOre, endReason);
            } else if (litOre.flareEndGameTime > 0 && !litOre.isFlaringAt(gameTime)) {
                fadedFlares = fadedFlares == null ? new ArrayList<>() : fadedFlares;
                fadedFlares.add(litOre);
            }
        }
        if (ended != null) {
            litOres.removeAll(ended.keySet());
            ended.forEach((litOre, endReason) -> endUnstruck(player, litOre, endReason));
        }
        if (fadedFlares != null) {
            settleFadedFlares(player, litOres, fadedFlares);
        }
    }

    private void settleFadedFlares(ServerPlayer player, List<LitOre> litOres, List<LitOre> fadedFlares) {
        for (LitOre fadedFlare : fadedFlares) {
            if (litOresByPlayerId.get(player.getUUID()) != litOres || !litOres.contains(fadedFlare)) {
                continue;
            }
            fadedFlare.flareEndGameTime = 0;
            NeoForge.EVENT_BUS.post(new GlintFlareFadedEvent(player, fadedFlare.pos, fadedFlare.state,
                    fadedFlare.source, fadedFlare.tier));
        }
    }

    private static GlintEndedEvent.Reason reasonItEnds(ServerPlayer player, ServerLevel serverLevel, LitOre litOre) {
        if (!player.isAlive()) {
            return GlintEndedEvent.Reason.PLAYER_DIED;
        }
        if (litOre.dimension != serverLevel.dimension()) {
            return GlintEndedEvent.Reason.LEFT_THE_DIMENSION;
        }
        if (serverLevel.getGameTime() >= litOre.endGameTime) {
            return GlintEndedEvent.Reason.EXPIRED;
        }
        if (!serverLevel.isLoaded(litOre.pos)
                || !OreVeins.areSameKind(serverLevel.getBlockState(litOre.pos), litOre.state)) {
            return GlintEndedEvent.Reason.ORE_LOST;
        }
        return null;
    }

    private static void endUnstruck(ServerPlayer player, LitOre litOre, GlintEndedEvent.Reason reason) {
        sendEnded(player, litOre.pos, false);
        postEnded(player, litOre, reason);
    }

    private static void postEnded(ServerPlayer player, LitOre litOre, GlintEndedEvent.Reason reason) {
        NeoForge.EVENT_BUS.post(new GlintEndedEvent(player, litOre.pos, litOre.state, litOre.source, litOre.tier,
                litOre.sameKindOresBrokenWhileLit, reason));
    }

    private LitOre litOreOf(ServerPlayer player, BlockPos pos) {
        List<LitOre> litOres = litOresByPlayerId.get(player.getUUID());
        return litOres == null ? null : litOreAt(litOres, player.serverLevel().dimension(), pos);
    }

    private List<LitOre> litOresOf(ServerPlayer player) {
        return litOresByPlayerId.computeIfAbsent(player.getUUID(), newPlayerId -> new ArrayList<>());
    }

    private static void countBreakTowardOtherLitOresOfSameKind(List<LitOre> litOres, LitOre litOreBeingMined,
                                                               BlockState minedState) {
        for (LitOre litOre : litOres) {
            if (litOre != litOreBeingMined && OreVeins.areSameKind(litOre.state, minedState)) {
                litOre.sameKindOresBrokenWhileLit++;
            }
        }
    }

    private static LitOre litOreAt(List<LitOre> litOres, ResourceKey<Level> dimension, BlockPos pos) {
        for (LitOre litOre : litOres) {
            if (litOre.dimension == dimension && litOre.pos.equals(pos)) {
                return litOre;
            }
        }
        return null;
    }

    private static boolean canLight(ServerLevel serverLevel, List<LitOre> litOres, BlockPos pos) {
        return serverLevel.getBlockState(pos).is(GLINT_ORES)
                && !PlacedBlocks.isPlaced(serverLevel, pos)
                && litOreAt(litOres, serverLevel.dimension(), pos) == null;
    }

    private static void light(ServerPlayer player, List<LitOre> litOres, BlockPos pos, int level, int lifetimeTicks,
                              ResourceLocation source, int tier, boolean asFlare) {
        ServerLevel serverLevel = player.serverLevel();
        BlockState state = serverLevel.getBlockState(pos);
        LitOre litOre = new LitOre(serverLevel.dimension(), pos, state, serverLevel.getGameTime() + lifetimeTicks,
                source, tier);
        boolean litAsFlare = asFlare
                || player.getRandom().nextDouble() < player.getAttributeValue(ReverieAttributes.GLINT_FLARE_CHANCE);
        int flareTicks = litAsFlare ? Math.min(lifetimeTicks, ServerConfigs.GLINT_FLARE_TICKS.get()) : 0;
        if (flareTicks > 0) {
            litOre.flareEndGameTime = serverLevel.getGameTime() + flareTicks
                    + TICKS_A_FLARE_STAYS_PAID_AFTER_IT_LOOKS_SETTLED;
        }
        litOres.add(litOre);
        PacketDistributor.sendToPlayer(player, new GlintPackets.Lit(pos, lifetimeTicks, tier, level >= MAX_LEVEL,
                flareTicks, ServerConfigs.GLINT_FLARE_TIER_BONUS.get()));
        NeoForge.EVENT_BUS.post(new GlintLitEvent(player, pos, state, level, source, tier, flareTicks > 0,
                lifetimeTicks));
    }

    private static int rolledSpawnTier(ServerPlayer player, int level) {
        double chanceToSpawnOneTierHigher = player.getAttributeValue(ReverieAttributes.GLINT_TIER_CHANCE)
                + switch (level) {
                    case 1 -> ServerConfigs.GLINT_HIGHER_TIER_CHANCE_LEVEL_1.get();
                    case 2 -> ServerConfigs.GLINT_HIGHER_TIER_CHANCE_LEVEL_2.get();
                    default -> ServerConfigs.GLINT_HIGHER_TIER_CHANCE_LEVEL_3.get();
                };
        int tier = FIRST_TIER;
        while (tier < HIGHEST_TIER_A_GLINT_SPAWNS_AT && player.getRandom().nextDouble() < chanceToSpawnOneTierHigher) {
            tier++;
        }
        return tier;
    }

    private static int lifetimeTicksOfRolledGlint(ServerPlayer player, int level) {
        int lifetimeSecondsAtLevel = switch (level) {
            case 1 -> ServerConfigs.GLINT_LIFETIME_SECONDS_LEVEL_1.get();
            case 2 -> ServerConfigs.GLINT_LIFETIME_SECONDS_LEVEL_2.get();
            default -> ServerConfigs.GLINT_LIFETIME_SECONDS_LEVEL_3.get();
        };
        return (int) Math.round(HarvestAbility.TICKS_PER_SECOND
                * (lifetimeSecondsAtLevel + player.getAttributeValue(ReverieAttributes.GLINT_LIFETIME_SECONDS)));
    }

    private static void sendEnded(ServerPlayer player, BlockPos pos, boolean struck) {
        PacketDistributor.sendToPlayer(player, new GlintPackets.Ended(pos, struck));
    }

    private static BlockPos randomNearest(List<BlockPos> candidates, BlockPos origin, RandomSource random) {
        double nearestDistanceSquared = candidates.stream()
                .mapToDouble(candidate -> candidate.distSqr(origin)).min().orElseThrow();
        List<BlockPos> nearestCandidates = candidates.stream()
                .filter(candidate -> candidate.distSqr(origin) == nearestDistanceSquared).toList();
        return nearestCandidates.get(random.nextInt(nearestCandidates.size()));
    }

    private static int capacity(ServerPlayer player) {
        return GLINTS_WITHOUT_EXTRA_CAPACITY + (int) player.getAttributeValue(ReverieAttributes.GLINT_CAPACITY);
    }

    private static double chance(ServerPlayer player, int level) {
        return player.getAttributeValue(ReverieAttributes.GLINT_CHANCE) + switch (level) {
            case 1 -> ServerConfigs.GLINT_CHANCE_LEVEL_1.get();
            case 2 -> ServerConfigs.GLINT_CHANCE_LEVEL_2.get();
            default -> ServerConfigs.GLINT_CHANCE_LEVEL_3.get();
        };
    }

    private static int extraCopiesOfDrops(ServerPlayer player) {
        double bonusCopies = player.getAttributeValue(ReverieAttributes.GLINT_YIELD);
        int wholeBonusCopies = (int) bonusCopies;
        int rolledBonusCopy = player.getRandom().nextDouble() < bonusCopies - wholeBonusCopies ? 1 : 0;
        return wholeBonusCopies + rolledBonusCopy;
    }
}
