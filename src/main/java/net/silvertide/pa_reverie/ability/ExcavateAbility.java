package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.ExcavateJob;
import net.silvertide.pa_reverie.support.ExcavateVolume;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.pa_reverie.support.PlayerSurveys;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityTickJobs;
import net.silvertide.player_abilities.api.AbilityUseType;

import java.util.List;

public final class ExcavateAbility extends HarvestAbility {
    private static final int[] COOLDOWN_SECONDS_BY_LEVEL = {20, 15, 10};
    private static final int BASE_SPELL_POWER = 1;
    private static final int SPELL_POWER_PER_LEVEL = 0;
    private static final int TELEPORT_DROPS_MIN_LEVEL = 3;

    @Override
    public AbilityUseType getUseType() {
        return AbilityUseType.CHARGED;
    }

    @Override
    public int getUseTicks(int level) {
        return 40;
    }

    @Override
    public boolean requiresOnGround() {
        return true;
    }

    @Override
    public int getCooldownTicks(int level) {
        return byLevel(level, COOLDOWN_SECONDS_BY_LEVEL) * TICKS_PER_SECOND;
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        return ExcavateJob.isHoldingAShovel(player) && (isAlreadyBeingUsedBy(player)
                || canPayForABlock(player) && !blocksToExcavate(player, level).isEmpty());
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        if (!ExcavateJob.isHoldingAShovel(player)) {
            return Component.translatable("message.pa_reverie.excavate_needs_shovel");
        }
        if (!canPayForABlock(player)) {
            return Component.translatable("message.pa_reverie.excavate_needs_grit");
        }
        return Component.translatable(ReverieAbilities.GRIT.get().surveys().surveyOf(player).isPresent()
                ? "message.pa_reverie.excavate_nothing_to_dig_in_survey"
                : "message.pa_reverie.excavate_nothing_to_dig");
    }

    @Override
    public void onUseStart(ServerPlayer player, int level) {
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.0f);
        tellWhatItWillCost(player, blocksToExcavate(player, level).size());
    }

    @Override
    public void onUseReleased(ServerPlayer player, int level) {
        ExcavateJob job = prepareJob(player, level);
        AbilityTickJobs.schedule(player, ExcavateJob.PROCESS_INTERVAL_TICKS, serverPlayer -> job.processWave());
    }

    public ExcavateJob prepareJob(ServerPlayer player, int level) {
        return new ExcavateJob(player, blocksToExcavate(player, level), level >= TELEPORT_DROPS_MIN_LEVEL);
    }

    private static boolean canPayForABlock(ServerPlayer player) {
        return GritPayment.mostBlocksAffordable(player, ServerConfigs.EXCAVATE_GRIT_PER_BLOCK.get()) > 0;
    }

    private static void tellWhatItWillCost(ServerPlayer player, int blocks) {
        double gritPerBlock = ServerConfigs.EXCAVATE_GRIT_PER_BLOCK.get();
        if (player.isCreative() || gritPerBlock == 0) {
            return;
        }
        int grit = AbilityAPI.getResourceValue(player, ReverieAbilities.GRIT.get());
        int gritToSpend = (int) Math.min(grit, Math.ceil(blocks * gritPerBlock));
        int blocksPaidFor = Math.min(blocks, GritPayment.mostBlocksAffordable(player, gritPerBlock));
        player.displayClientMessage(Component.translatable("message.pa_reverie.excavate_cost",
                blocksPaidFor, gritToSpend), true);
    }

    private List<BlockPos> blocksToExcavate(ServerPlayer player, int level) {
        PlayerSurveys surveys = ReverieAbilities.GRIT.get().surveys();
        List<BlockPos> blocks = surveys.surveyOf(player).isPresent()
                ? surveys.blocksLeftFromTheTop(player)
                : blocksInFrontOf(player, level);
        return blocks.stream().filter(pos -> ExcavateJob.canDig(player.serverLevel(), pos)
                && player.serverLevel().mayInteract(player, pos)).toList();
    }

    private List<BlockPos> blocksInFrontOf(ServerPlayer player, int level) {
        int levelIndex = Math.clamp(level, 1, getMaxLevel()) - 1;
        int spellPowerBonus = ExcavateVolume.bonusForSpellPower(
                spellPower(player, BASE_SPELL_POWER, SPELL_POWER_PER_LEVEL, level));
        int depth = ExcavateVolume.depthFor(levelIndex, spellPowerBonus);
        int halfWidth = ExcavateVolume.halfWidthFor(levelIndex, spellPowerBonus);
        int height = ExcavateVolume.heightFor(levelIndex, spellPowerBonus);
        return ExcavateVolume.collect(player, depth, halfWidth, height);
    }
}
