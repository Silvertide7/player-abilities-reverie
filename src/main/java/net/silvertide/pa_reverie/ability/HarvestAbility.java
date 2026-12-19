package net.silvertide.pa_reverie.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.support.AbilityPower;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.ActiveAbility;

public abstract class HarvestAbility extends ActiveAbility {
    public static final ResourceLocation HARVEST_CATEGORY = PAReverie.id("harvest");
    protected static final int TICKS_PER_SECOND = 20;

    protected static float spellPower(LivingEntity caster, int baseSpellPower,
                                      int spellPowerPerLevel, int level) {
        return (float) AbilityPower.scaled(caster,
                (double) (baseSpellPower + spellPowerPerLevel * (level - 1)));
    }

    protected static BlockPos raycastBlock(ServerPlayer player, double reachBlocks) {
        Vec3 eyePosition = player.getEyePosition();
        Vec3 reachEnd = eyePosition.add(player.getViewVector(1.0f).scale(reachBlocks));
        BlockHitResult hit = player.level().clip(new ClipContext(eyePosition, reachEnd,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
    }

    protected boolean isAlreadyBeingUsedBy(ServerPlayer player) {
        return AbilityAPI.getActiveUse(player).filter(use -> use.getAbility() == this).isPresent();
    }

    @Override
    public ResourceLocation getCategory() {
        return HARVEST_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }
}
