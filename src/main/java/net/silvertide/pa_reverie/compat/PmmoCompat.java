package net.silvertide.pa_reverie.compat;

import harmonised.pmmo.core.Core;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.ModList;

public final class PmmoCompat {
    private static final boolean PMMO_LOADED = ModList.get().isLoaded("pmmo");

    private PmmoCompat() {
    }

    public static void clearVeinTargetAt(ServerPlayer player, BlockPos pos) {
        if (PMMO_LOADED) {
            Bridge.clearVeinTargetAt(player, pos);
        }
    }

    private static final class Bridge {
        private static void clearVeinTargetAt(ServerPlayer player, BlockPos pos) {
            Core core = Core.get(LogicalSide.SERVER);
            if (core.getMarkedPos(player.getUUID()).equals(pos)) {
                core.setMarkedPos(player.getUUID(), BlockPos.ZERO);
            }
        }
    }
}
