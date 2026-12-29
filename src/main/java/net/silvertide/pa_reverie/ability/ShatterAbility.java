package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.OreVeins;
import net.silvertide.pa_reverie.support.PlacedBlocks;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityUseType;
import net.silvertide.player_abilities.config.AbilityConfigs;
import net.silvertide.player_abilities.api.event.AbilityPerformedEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ShatterAbility extends HarvestAbility {
    private static final int FAULT_LINE_STEP_REACH = 2;

    private static double splinterChanceOfShatterBreakInProgress;
    private static BlockPos posOfShatterBreakInProgress;

    private final Set<UUID> playersWhoShatteredTheirOwnGlint = new HashSet<>();

    private record ShatterTarget(BlockPos pos, BlockState state, boolean isOwnGlint) {
    }

    @Override
    public boolean isDisabledInAdventureMode() {
        return true;
    }

    @Override
    public boolean isDisabledInProtectedStructures() {
        return true;
    }

    @Override
    public AbilityUseType getUseType() {
        return AbilityUseType.CHARGED;
    }

    @Override
    public int getUseTicks(int level) {
        return ServerConfigs.SHATTER_CHARGE_TICKS.get();
    }

    @Override
    public int getCooldownTicks(int level) {
        return byLevel(level,
                ServerConfigs.SHATTER_COOLDOWN_SECONDS_LEVEL_1.get(),
                ServerConfigs.SHATTER_COOLDOWN_SECONDS_LEVEL_2.get(),
                ServerConfigs.SHATTER_COOLDOWN_SECONDS_LEVEL_3.get()) * TICKS_PER_SECOND;
    }

    @Override
    public int getMaxCharges(int level) {
        return byLevel(level,
                ServerConfigs.SHATTER_CHARGES_LEVEL_1.get(),
                ServerConfigs.SHATTER_CHARGES_LEVEL_2.get(),
                ServerConfigs.SHATTER_CHARGES_LEVEL_3.get());
    }

    @Override
    public int adjustMaxCharges(ServerPlayer player, int level, int resolvedCharges) {
        return resolvedCharges + (int) player.getAttributeValue(ReverieAttributes.SHATTER_EXTRA_CHARGES);
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        if (!player.getMainHandItem().is(ItemTags.PICKAXES)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.shatter_needs_pickaxe");
            return false;
        }
        ServerLevel serverLevel = player.serverLevel();
        BlockPos aimed = raycastBlock(player, player.blockInteractionRange());
        if (aimed == null || !serverLevel.getBlockState(aimed).is(GlintAbility.GLINT_ORES)
                || PlacedBlocks.isPlaced(serverLevel, aimed)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.shatter_no_ore");
            return false;
        }
        if (!player.hasCorrectToolForDrops(serverLevel.getBlockState(aimed), serverLevel, aimed)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.shatter_pickaxe_too_weak");
            return false;
        }
        if (player.blockActionRestricted(serverLevel, aimed, player.gameMode.getGameModeForPlayer())
                || !serverLevel.mayInteract(player, aimed)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.shatter_protected");
            return false;
        }
        boolean isOwnGlint = ReverieAbilities.GLINT.get().litOrePositions(player).contains(aimed);
        AbilityAPI.setUseData(player, new ShatterTarget(aimed, serverLevel.getBlockState(aimed), isOwnGlint));
        return true;
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return AbilityAPI.getUseData(player) instanceof String failureKey
                ? Component.translatable(failureKey)
                : Component.translatable("message.pa_reverie.shatter_no_ore");
    }

    @Override
    public void onUseReleased(ServerPlayer player, int level) {
        if (!(AbilityAPI.getUseData(player) instanceof ShatterTarget target)) {
            return;
        }
        ServerLevel serverLevel = player.serverLevel();
        if (!OreVeins.areSameKind(serverLevel.getBlockState(target.pos()), target.state())) {
            return;
        }
        if (target.isOwnGlint()) {
            playersWhoShatteredTheirOwnGlint.add(player.getUUID());
        }
        List<BlockPos> oresToBreak = oresInTheShatter(player, level, serverLevel, target);
        List<BlockPos> litGlintsAlreadyPaidByTheirStrike = ReverieAbilities.GLINT.get().litOrePositions(player);
        boolean deliversToInventory = player.getAttributeValue(ReverieAttributes.SHATTER_TO_INVENTORY) > 0;
        double splinterChance = player.getAttributeValue(ReverieAttributes.SHATTER_SPLINTER_CHANCE);
        player.swing(InteractionHand.MAIN_HAND, true);
        serverLevel.playSound(null, target.pos(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS,
                1.0f, 0.7f);
        for (BlockPos ore : oresToBreak) {
            if (!player.getMainHandItem().is(ItemTags.PICKAXES)) {
                return;
            }
            breakOneOre(player, ore, deliversToInventory,
                    litGlintsAlreadyPaidByTheirStrike.contains(ore) ? 0 : splinterChance);
        }
    }

    private List<BlockPos> oresInTheShatter(ServerPlayer player, int level, ServerLevel serverLevel,
                                           ShatterTarget target) {
        int maxOres = maxOresInTheShatter(player, level, target);
        int stepReach = player.getAttributeValue(ReverieAttributes.SHATTER_FAULT_LINE) > 0 ? FAULT_LINE_STEP_REACH : 1;
        List<BlockPos> ores = new ArrayList<>();
        ores.add(target.pos());
        ores.addAll(OreVeins.oresOfSameKindWithin(serverLevel, target.pos(), target.state(), maxOres - 1, stepReach));
        return ores;
    }

    private static int maxOresInTheShatter(ServerPlayer player, int level, ShatterTarget target) {
        int levelMaxOres = byLevel(level,
                ServerConfigs.SHATTER_MAX_ORES_LEVEL_1.get(),
                ServerConfigs.SHATTER_MAX_ORES_LEVEL_2.get(),
                ServerConfigs.SHATTER_MAX_ORES_LEVEL_3.get());
        int maxOres = (int) player.getAttributeValue(ReverieAttributes.SHATTER_EXTRA_ORES);
        if (target.isOwnGlint()) {
            maxOres += levelMaxOres * ServerConfigs.SHATTER_GLINT_MAX_ORES_MULTIPLIER.get()
                    + aftershockOres(player, target);
        } else {
            maxOres += levelMaxOres;
        }
        return Math.min(maxOres, ServerConfigs.SHATTER_MOST_ORES_IN_ONE_SHATTER.get());
    }

    private static int aftershockOres(ServerPlayer player, ShatterTarget target) {
        double aftershock = player.getAttributeValue(ReverieAttributes.SHATTER_AFTERSHOCK);
        if (aftershock <= 0) {
            return 0;
        }
        return ReverieAbilities.GLINT.get().litGlints(player).stream()
                .filter(glint -> glint.pos().equals(target.pos()))
                .findFirst()
                .map(glint -> (int) (aftershock * (glint.sameKindOresBrokenWhileLit() + glint.tierIfStruckNow() - 1)))
                .orElse(0);
    }

    private static void breakOneOre(ServerPlayer player, BlockPos pos, boolean deliversToInventory,
                                    double splinterChance) {
        splinterChanceOfShatterBreakInProgress = splinterChance;
        posOfShatterBreakInProgress = pos;
        try {
            PlayerBlockBreaker.destroyAsPlayer(player, pos, deliversToInventory);
        } finally {
            splinterChanceOfShatterBreakInProgress = 0;
            posOfShatterBreakInProgress = null;
        }
    }

    public void refundPartOfTheCooldownOfAGlintShatter(AbilityPerformedEvent event) {
        if (event.getAbility() != this || !(event.getEntity() instanceof ServerPlayer player)
                || !playersWhoShatteredTheirOwnGlint.remove(player.getUUID())) {
            return;
        }
        double refundFraction = ServerConfigs.SHATTER_GLINT_COOLDOWN_REFUND_FRACTION.get();
        AbilityAPI.reduceCooldown(player, this,
                (int) Math.round(AbilityConfigs.cooldownTicks(player, this, event.getLevel()) * refundFraction));
    }

    public static void splinterDropsOfShatteredOre(BlockDropsEvent event) {
        if (splinterChanceOfShatterBreakInProgress <= 0 || !event.getPos().equals(posOfShatterBreakInProgress)) {
            return;
        }
        List<ItemEntity> splinters = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            boolean isTheOreBlockItself = drop.getItem().is(event.getState().getBlock().asItem());
            if (!isTheOreBlockItself && event.getLevel().random.nextDouble() < splinterChanceOfShatterBreakInProgress) {
                splinters.add(new ItemEntity(event.getLevel(), drop.getX(), drop.getY(), drop.getZ(),
                        drop.getItem().copy()));
            }
        }
        event.getDrops().addAll(splinters);
    }
}
