package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.CanopyScanner;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityUseType;

public final class CanopyLeapAbility extends HarvestAbility {
    private static final int[] COOLDOWN_SECONDS_BY_LEVEL = {240, 180, 120};
    private static final int LANDING_CLEARANCE_BLOCKS = 4;
    private static final int LANDING_HEIGHT_ABOVE_CANOPY = 3;
    private static final int COOLDOWN_TICKS_SHAVED_PER_HAND_BROKEN_LOG = TICKS_PER_SECOND;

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
        return 40;
    }

    @Override
    public int getCooldownTicks(int level) {
        return byLevel(level, COOLDOWN_SECONDS_BY_LEVEL) * TICKS_PER_SECOND;
    }

    @Override
    public int adjustMaxCharges(ServerPlayer player, int level, int resolvedCharges) {
        return resolvedCharges + (int) player.getAttributeValue(ReverieAttributes.CANOPY_LEAP_CHARGES);
    }

    public void shortenCooldownIfLogBroken(ServerPlayer player, BlockState brokenBlock) {
        if (brokenBlock.is(BlockTags.LOGS)) {
            AbilityAPI.reduceCooldown(player, this, COOLDOWN_TICKS_SHAVED_PER_HAND_BROKEN_LOG + (int) Math.round(
                    player.getAttributeValue(ReverieAttributes.CANOPY_LEAP_LOG_RECOVERY) * TICKS_PER_SECOND));
        }
    }

    @Override
    public boolean canUse(ServerPlayer player, int level) {
        if (isAlreadyBeingUsedBy(player) && AbilityAPI.getUseData(player) instanceof Vec3 destination) {
            return hasClearLandingAbove(player, BlockPos.containing(destination).below(LANDING_HEIGHT_ABOVE_CANOPY));
        }
        BlockPos treeHit = raycastTree(player, level);
        if (treeHit == null) {
            AbilityAPI.setUseData(player, "message.pa_reverie.canopy_leap_no_tree");
            return false;
        }
        CanopyScanner.CanopyTop canopyTop = CanopyScanner.findCanopyTop(player.serverLevel(), treeHit,
                byLevel(level, 64, 96, 128));
        if (canopyTop.result() != CanopyScanner.Result.SUCCESS) {
            AbilityAPI.setUseData(player, canopyTop.result() == CanopyScanner.Result.NOT_A_TREE
                    ? "message.pa_reverie.canopy_leap_not_living" : "message.pa_reverie.canopy_leap_too_tall");
            return false;
        }
        BlockPos top = canopyTop.top();
        if (!hasClearLandingAbove(player, top)) {
            AbilityAPI.setUseData(player, "message.pa_reverie.canopy_leap_no_landing");
            return false;
        }
        if (AbilityAPI.isKeptOutByAStructureAt(player, this, top.above())
                || AbilityAPI.isKeptOutByAStructureAt(player, this, top.above(LANDING_HEIGHT_ABOVE_CANOPY))) {
            AbilityAPI.setUseData(player, "message.pa_reverie.canopy_leap_protected");
            return false;
        }
        AbilityAPI.setUseData(player,
                new Vec3(top.getX() + 0.5, top.getY() + LANDING_HEIGHT_ABOVE_CANOPY, top.getZ() + 0.5));
        return true;
    }

    private static boolean hasClearLandingAbove(ServerPlayer player, BlockPos canopyTop) {
        if (player.serverLevel().getBlockState(canopyTop).isAir()) {
            return false;
        }
        for (int clearance = 1; clearance <= LANDING_CLEARANCE_BLOCKS; clearance++) {
            if (!player.serverLevel().getBlockState(canopyTop.above(clearance)).isAir()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Component getUseFailureMessage(ServerPlayer player, int level) {
        return AbilityAPI.getUseData(player) instanceof String failureKey
                ? Component.translatable(failureKey)
                : Component.translatable("message.pa_reverie.canopy_leap_no_tree");
    }

    @Override
    public void onUseReleased(ServerPlayer player, int level) {
        if (!(AbilityAPI.getUseData(player) instanceof Vec3 destination)) {
            return;
        }
        Vec3 origin = player.position();
        player.stopRiding();
        player.teleportTo(player.serverLevel(), destination.x, destination.y, destination.z,
                player.getYRot(), player.getXRot());
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, true));
        player.serverLevel().sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                origin.x, origin.y + 1, origin.z, 24, 0.3, 0.5, 0.3, 0.0);
        player.serverLevel().sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                destination.x, destination.y, destination.z, 24, 0.4, 0.4, 0.4, 0.0);
        player.level().playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.level().playSound(null, destination.x, destination.y, destination.z,
                SoundEvents.AZALEA_LEAVES_FALL, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    private BlockPos raycastTree(ServerPlayer player, int level) {
        BlockPos hit = raycastBlock(player, Mth.clamp(Math.round(spellPower(player, 16, 8, level))
                + (int) player.getAttributeValue(ReverieAttributes.CANOPY_LEAP_RANGE), 16, 64));
        if (hit == null) {
            return null;
        }
        var state = player.level().getBlockState(hit);
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) ? hit : null;
    }
}
