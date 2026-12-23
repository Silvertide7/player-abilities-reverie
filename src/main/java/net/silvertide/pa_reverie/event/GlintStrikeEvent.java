package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

import java.util.List;

public final class GlintStrikeEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    private final BlockState state;
    private final int glintLevel;
    private final ResourceLocation source;
    private final int tier;
    private final boolean struckWhileFlaring;
    private final boolean paidOut;
    private final boolean struckByHand;
    private final int sameKindOresBrokenWhileLit;
    private final List<ItemStack> drops;
    private int extraCopiesOfDrops;
    private float experienceMultiplier = 1.0f;
    private int extraExperience;
    private double extraPmmoXpFraction;
    private int bonusRolls;

    public GlintStrikeEvent(ServerPlayer player, BlockPos pos, BlockState state, int glintLevel,
                            ResourceLocation source, int tier, boolean struckWhileFlaring, boolean struckByHand,
                            boolean paidOut, int sameKindOresBrokenWhileLit,
                            List<ItemStack> drops, int extraCopiesOfDrops, int extraExperience,
                            double extraPmmoXpFraction, int bonusRolls) {
        this.player = player;
        this.pos = pos;
        this.state = state;
        this.glintLevel = glintLevel;
        this.source = source;
        this.tier = tier;
        this.struckWhileFlaring = struckWhileFlaring;
        this.paidOut = paidOut;
        this.struckByHand = struckByHand;
        this.sameKindOresBrokenWhileLit = sameKindOresBrokenWhileLit;
        this.drops = drops;
        this.extraCopiesOfDrops = extraCopiesOfDrops;
        this.extraExperience = extraExperience;
        this.extraPmmoXpFraction = extraPmmoXpFraction;
        this.bonusRolls = bonusRolls;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    public int getGlintLevel() {
        return glintLevel;
    }

    public ResourceLocation getSource() {
        return source;
    }

    public int getTier() {
        return tier;
    }

    public boolean isStruckWhileFlaring() {
        return struckWhileFlaring;
    }

    public boolean isPaidOut() {
        return paidOut;
    }

    public boolean isStruckByHand() {
        return struckByHand;
    }

    public int getSameKindOresBrokenWhileLit() {
        return sameKindOresBrokenWhileLit;
    }

    public List<ItemStack> getDrops() {
        return drops;
    }

    public int getExtraCopiesOfDrops() {
        return extraCopiesOfDrops;
    }

    public void setExtraCopiesOfDrops(int extraCopiesOfDrops) {
        this.extraCopiesOfDrops = Math.max(0, extraCopiesOfDrops);
    }

    public float getExperienceMultiplier() {
        return experienceMultiplier;
    }

    public void setExperienceMultiplier(float experienceMultiplier) {
        this.experienceMultiplier = Math.max(0.0f, experienceMultiplier);
    }

    public int getExtraExperience() {
        return extraExperience;
    }

    public void setExtraExperience(int extraExperience) {
        this.extraExperience = Math.max(0, extraExperience);
    }

    public double getExtraPmmoXpFraction() {
        return extraPmmoXpFraction;
    }

    public void setExtraPmmoXpFraction(double extraPmmoXpFraction) {
        this.extraPmmoXpFraction = Math.max(0.0, extraPmmoXpFraction);
    }

    public int getBonusRolls() {
        return bonusRolls;
    }

    public void setBonusRolls(int bonusRolls) {
        this.bonusRolls = Math.max(0, bonusRolls);
    }
}
