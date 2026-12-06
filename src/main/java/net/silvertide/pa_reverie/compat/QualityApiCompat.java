package net.silvertide.pa_reverie.compat;

import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.silvertide.quality_api.api.Qualities;

public final class QualityApiCompat {
    private static final boolean QUALITY_API_LOADED = ModList.get().isLoaded("quality_api");

    private QualityApiCompat() {
    }

    public static int qualityLevel(ItemStack stack) {
        return QUALITY_API_LOADED ? Bridge.qualityLevel(stack) : 0;
    }

    private static final class Bridge {
        private static int qualityLevel(ItemStack stack) {
            return Qualities.level(stack);
        }
    }
}
