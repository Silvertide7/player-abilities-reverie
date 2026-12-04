package net.silvertide.pa_reverie.ability;

import net.minecraft.resources.ResourceLocation;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.player_abilities.api.PassiveAbility;

public final class StealthAbility extends PassiveAbility {
    private static final ResourceLocation CLASS_CATEGORY = PAReverie.id("class");
    private static final int MAX_RAW_BRIGHTNESS = 15;

    @Override
    public ResourceLocation getCategory() {
        return CLASS_CATEGORY;
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    public int fadeOutTicks(int level) {
        return byLevel(level, 60, 40);
    }

    public int maxLightLevel(int level) {
        return byLevel(level, 10, MAX_RAW_BRIGHTNESS);
    }

    public int detectionRadiusBlocks(int level) {
        return byLevel(level, 5, 1);
    }

    public float backstabMultiplier(int level) {
        return byLevel(level, 1.5f, 2.0f);
    }

    public float sneakingSpeedBonus(int level) {
        return byLevel(level, 0.3f, 0.5f);
    }
}
