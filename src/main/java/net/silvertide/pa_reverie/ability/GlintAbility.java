package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.event.GlintStrikeEvent;
import net.silvertide.pa_reverie.network.GlintPackets;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.OreVeins;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.PassiveAbility;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GlintAbility extends PassiveAbility {
    public static final TagKey<Block> GLINT_ORES = TagKey.create(Registries.BLOCK, PAReverie.id("glint_ores"));
    private static final int MAX_LEVEL = 3;
    private static final int GLINTS_WITHOUT_EXTRA_CAPACITY = 1;

    private static final class LitOre {
        private final ResourceKey<Level> dimension;
        private final BlockPos pos;
        private final BlockState state;
        private final long endGameTime;
        private int sameKindOresBrokenWhileLit;

        private LitOre(ResourceKey<Level> dimension, BlockPos pos, BlockState state, long endGameTime) {
            this.dimension = dimension;
            this.pos = pos;
            this.state = state;
            this.endGameTime = endGameTime;
        }
    }

    private final Map<UUID, List<LitOre>> litOresByPlayerId = new HashMap<>();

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
        List<LitOre> litOres = litOresByPlayerId.remove(player.getUUID());
        if (litOres != null) {
            litOres.forEach(litOre -> sendEnded(player, litOre.pos, false));
        }
    }

    public void forgetGlintsOfPlayerWhoLeftOrRespawned(ServerPlayer player) {
        litOresByPlayerId.remove(player.getUUID());
    }

    public List<BlockPos> litOrePositions(ServerPlayer player) {
        return litOresByPlayerId.getOrDefault(player.getUUID(), List.of()).stream().map(litOre -> litOre.pos).toList();
    }

    public boolean tryCreate(ServerPlayer player, BlockPos pos, boolean showsThroughWalls) {
        int level = AbilityAPI.getPassiveLevel(player, this);
        ServerLevel serverLevel = player.serverLevel();
        if (level <= 0 || !serverLevel.isLoaded(pos)) {
            return false;
        }
        List<LitOre> litOres = litOresOf(player);
        if (litOres.size() >= capacity(player) || !canLight(serverLevel, litOres, pos)) {
            return false;
        }
        light(player, litOres, pos, level, showsThroughWalls);
        return true;
    }

    public void rollForGlintIfOreMinedByHand(ServerPlayer player, BlockPos minedPos, BlockState minedState) {
        if (!isMiningGlintOreForItsDrops(player, minedState) || PlayerBlockBreaker.isAbilityBreakInProgress()) {
            return;
        }
        int level = AbilityAPI.getPassiveLevel(player, this);
        ServerLevel serverLevel = player.serverLevel();
        if (level <= 0 || PlacedBlocks.isPlaced(serverLevel, minedPos)) {
            return;
        }
        List<LitOre> litOres = litOresOf(player);
        LitOre litOreBeingMined = litOreAt(litOres, serverLevel.dimension(), minedPos);
        countBreakTowardOtherLitOresOfSameKind(litOres, litOreBeingMined, minedState);
        int litOresLeftAfterThisBreak = litOres.size() - (litOreBeingMined == null ? 0 : 1);
        if (litOresLeftAfterThisBreak >= capacity(player)
                || player.getRandom().nextDouble() >= chance(player, level)) {
            return;
        }
        List<BlockPos> candidates = OreVeins.oresOfSameKindConnectedTo(serverLevel, minedPos, minedState,
                        ServerConfigs.GLINT_MAX_VEIN_SCAN_BLOCKS.get()).stream()
                .filter(candidate -> canLight(serverLevel, litOres, candidate))
                .toList();
        if (!candidates.isEmpty()) {
            light(player, litOres, randomNearest(candidates, minedPos, player.getRandom()), level, false);
        }
    }

    public void strikeIfBreakerMinedTheirLitOre(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)
                || player instanceof FakePlayer
                || !event.getTool().is(ItemTags.PICKAXES)) {
            return;
        }
        List<LitOre> litOres = litOresByPlayerId.get(player.getUUID());
        if (litOres == null) {
            return;
        }
        ServerLevel serverLevel = event.getLevel();
        BlockPos pos = event.getPos();
        LitOre struck = litOreAt(litOres, serverLevel.dimension(), pos);
        if (struck == null || !OreVeins.areSameKind(event.getState(), struck.state)) {
            return;
        }
        litOres.remove(struck);
        GlintStrikeEvent strike = new GlintStrikeEvent(player, pos, event.getState(),
                AbilityAPI.getPassiveLevel(player, this),
                !PlayerBlockBreaker.isAbilityBreakInProgress(),
                struck.sameKindOresBrokenWhileLit,
                litOrePositions(player),
                extraCopiesOfDrops(player));
        NeoForge.EVENT_BUS.post(strike);
        List<ItemEntity> dropsOtherThanTheOreBlockItself = event.getDrops().stream()
                .filter(drop -> !drop.getItem().is(event.getState().getBlock().asItem()))
                .toList();
        for (int copy = 0; copy < strike.getExtraCopiesOfDrops(); copy++) {
            dropsOtherThanTheOreBlockItself.forEach(drop -> event.getDrops().add(drop.copy()));
        }
        event.setDroppedExperience(Math.round(event.getDroppedExperience() * strike.getExperienceMultiplier()));
        sendEnded(player, pos, true);
    }

    public void endGlintsThatExpiredOrLostTheirOre(ServerPlayer player) {
        List<LitOre> litOres = litOresByPlayerId.get(player.getUUID());
        if (litOres == null || litOres.isEmpty()) {
            return;
        }
        ServerLevel serverLevel = player.serverLevel();
        litOres.removeIf(litOre -> {
            boolean stillLit = player.isAlive()
                    && litOre.dimension == serverLevel.dimension()
                    && serverLevel.getGameTime() < litOre.endGameTime
                    && serverLevel.isLoaded(litOre.pos)
                    && OreVeins.areSameKind(serverLevel.getBlockState(litOre.pos), litOre.state);
            if (!stillLit) {
                sendEnded(player, litOre.pos, false);
            }
            return !stillLit;
        });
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

    private static boolean isMiningGlintOreForItsDrops(ServerPlayer player, BlockState minedState) {
        return minedState.is(GLINT_ORES)
                && !player.isCreative()
                && player.getMainHandItem().is(ItemTags.PICKAXES)
                && player.hasCorrectToolForDrops(minedState);
    }

    private static boolean canLight(ServerLevel serverLevel, List<LitOre> litOres, BlockPos pos) {
        return serverLevel.getBlockState(pos).is(GLINT_ORES)
                && !PlacedBlocks.isPlaced(serverLevel, pos)
                && litOreAt(litOres, serverLevel.dimension(), pos) == null;
    }

    private static void light(ServerPlayer player, List<LitOre> litOres, BlockPos pos, int level,
                              boolean showsThroughWallsBelowMaxLevel) {
        ServerLevel serverLevel = player.serverLevel();
        int lifetimeSecondsAtLevel = switch (level) {
            case 1 -> ServerConfigs.GLINT_LIFETIME_SECONDS_LEVEL_1.get();
            case 2 -> ServerConfigs.GLINT_LIFETIME_SECONDS_LEVEL_2.get();
            default -> ServerConfigs.GLINT_LIFETIME_SECONDS_LEVEL_3.get();
        };
        int lifetimeTicks = (int) Math.round(HarvestAbility.TICKS_PER_SECOND
                * (lifetimeSecondsAtLevel + player.getAttributeValue(ReverieAttributes.GLINT_LIFETIME_SECONDS)));
        litOres.add(new LitOre(serverLevel.dimension(), pos, serverLevel.getBlockState(pos),
                serverLevel.getGameTime() + lifetimeTicks));
        PacketDistributor.sendToPlayer(player, new GlintPackets.Lit(pos, lifetimeTicks, level,
                showsThroughWallsBelowMaxLevel || level >= MAX_LEVEL));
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
        return ServerConfigs.GLINT_EXTRA_COPIES_PER_STRIKE.get() + wholeBonusCopies + rolledBonusCopy;
    }
}
