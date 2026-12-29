package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.network.GroundsensePacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.pa_reverie.support.HollowEcho;
import net.silvertide.pa_reverie.support.PlayerSurveys;
import net.silvertide.pa_reverie.support.ProtectedStructures;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

public final class GroundsenseAbility extends HarvestAbility {
    private static final int[] RANGE_BY_LEVEL = {12, 18, 24};
    private static final int BLOCKS_SENSED_AROUND_A_SURVEY = 3;
    private static final float SHARE_OF_GRIT_SPENT_ON_A_SURVEY = 0.5f;
    private static final int OUTLINE_SECONDS = 10;
    private static final int[] COOLDOWN_SECONDS_BY_LEVEL = {60, 50, 40};

    private final Map<ServerPlayer, HollowEcho> echoAwaitedByPlayer = new WeakHashMap<>();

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
        return AbilityUseType.INSTANT;
    }

    @Override
    public boolean requiresOnGround() {
        return true;
    }

    @Override
    public int getCooldownTicks(int level) {
        return byLevel(level, COOLDOWN_SECONDS_BY_LEVEL) * TICKS_PER_SECOND;
    }

    private static int gritCost(ServerPlayer player, int level) {
        int gritCost = gritCostAwayFromASurvey(level);
        return ReverieAbilities.GRIT.get().surveys().surveyStoodOnBy(player).isPresent()
                ? Mth.ceil(gritCost * SHARE_OF_GRIT_SPENT_ON_A_SURVEY) : gritCost;
    }

    private static int gritCostAwayFromASurvey(int level) {
        return switch (level) {
            case 1 -> ServerConfigs.GROUNDSENSE_GRIT_LEVEL_1.get();
            case 2 -> ServerConfigs.GROUNDSENSE_GRIT_LEVEL_2.get();
            default -> ServerConfigs.GROUNDSENSE_GRIT_LEVEL_3.get();
        };
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        return new GritPayment().canPay(player, gritCost(player, level));
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return Component.translatable("message.pa_reverie.groundsense_needs_grit", gritCost(player, level));
    }

    @Override
    public void onUse(ServerPlayer player, int level) {
        GritPayment payment = new GritPayment();
        payment.pay(player, gritCost(player, level));
        BlockPos stampedAt = player.blockPosition();
        int range = byLevel(level, RANGE_BY_LEVEL);
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        Optional<BoundingBox> areaAroundSurvey = surveys.surveyStoodOnBy(player)
                .map(survey -> survey.inflatedBy(BLOCKS_SENSED_AROUND_A_SURVEY));
        awaitEcho(player, stampedAt, range, areaAroundSurvey, payment.gritSpent());
        PacketDistributor.sendToPlayer(player, new GroundsensePacket(stampedAt, range,
                OUTLINE_SECONDS * TICKS_PER_SECOND,
                areaAroundSurvey,
                ProtectedStructures.piecesKeepingOut(player, this, stampedAt, range)));
        player.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, player.getBlockStateOn()),
                player.getX(), player.getY() + 0.1, player.getZ(), 30, 0.8, 0.05, 0.8, 0.1);
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 0.8f);
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 0.8f, 0.6f);
    }

    private void awaitEcho(ServerPlayer player, BlockPos stampedAt, int range,
                           Optional<BoundingBox> areaAroundSurvey, int gritSpent) {
        echoAwaitedByPlayer.remove(player);
        int gritReturned = (int) Math.round(gritSpent * player.getAttributeValue(ReverieAttributes.GROUNDSENSE_ECHO));
        if (gritReturned > 0) {
            echoAwaitedByPlayer.put(player, new HollowEcho(player.level(), stampedAt, range, areaAroundSurvey,
                    gritReturned));
        }
    }

    public void echoIfDiggingOpensARoom(ServerPlayer player, BlockPos dugPos) {
        HollowEcho echo = echoAwaitedByPlayer.get(player);
        if (echo != null && echo.isAnsweredByDigging(player, dugPos)) {
            answer(player, echo);
        }
    }

    public void echoIfPlayerArrivedInARoom(ServerPlayer player) {
        HollowEcho echo = echoAwaitedByPlayer.get(player);
        if (echo != null && echo.isAnsweredByArriving(player)) {
            answer(player, echo);
        }
    }

    public void forgetEcho(ServerPlayer player) {
        echoAwaitedByPlayer.remove(player);
    }

    private void answer(ServerPlayer player, HollowEcho echo) {
        echoAwaitedByPlayer.remove(player);
        AbilityAPI.addResourceValue(player, ReverieAbilities.GRIT.get(), echo.gritReturned());
        AbilityAPI.showMessage(player,
                Component.translatable("message.pa_reverie.groundsense_echo", echo.gritReturned()));
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.8f);
    }
}
