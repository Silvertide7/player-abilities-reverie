package net.silvertide.pa_reverie.compat;

import harmonised.pmmo.api.APIUtils;
import harmonised.pmmo.api.enums.EventType;
import harmonised.pmmo.api.enums.ObjectType;
import harmonised.pmmo.api.events.XpEvent;
import harmonised.pmmo.core.Core;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

public final class PmmoCompat {
    private static final boolean PMMO_LOADED = ModList.get().isLoaded("pmmo");

    private PmmoCompat() {
    }

    public static boolean isLoaded() {
        return PMMO_LOADED;
    }

    public static void clearVeinTargetAt(ServerPlayer player, BlockPos pos) {
        if (PMMO_LOADED) {
            Bridge.clearVeinTargetAt(player, pos);
        }
    }

    public static void awardBlockBreakXp(ServerPlayer player, Map<Block, Integer> countsByBlock, double xpFraction) {
        if (PMMO_LOADED && xpFraction > 0.0) {
            Bridge.awardBlockBreakXp(player, countsByBlock, xpFraction);
        }
    }

    public static void scaleXpGainedWhile(BooleanSupplier scalingActive, DoubleSupplier xpFraction) {
        if (PMMO_LOADED) {
            Bridge.scaleXpGainedWhile(scalingActive, xpFraction);
        }
    }

    private static final class Bridge {
        private static void scaleXpGainedWhile(BooleanSupplier scalingActive, DoubleSupplier xpFraction) {
            NeoForge.EVENT_BUS.addListener(XpEvent.class, event -> {
                if (scalingActive.getAsBoolean()) {
                    event.amountAwarded = roundRandomly(event.amountAwarded * xpFraction.getAsDouble());
                    event.setCanceled(event.amountAwarded <= 0);
                }
            });
        }

        private static long roundRandomly(double xp) {
            long wholeXp = (long) Math.floor(xp);
            return ThreadLocalRandom.current().nextDouble() < xp - wholeXp ? wholeXp + 1 : wholeXp;
        }

        private static void clearVeinTargetAt(ServerPlayer player, BlockPos pos) {
            Core core = Core.get(LogicalSide.SERVER);
            if (core.getMarkedPos(player.getUUID()).equals(pos)) {
                core.setMarkedPos(player.getUUID(), BlockPos.ZERO);
            }
        }

        private static void awardBlockBreakXp(ServerPlayer player, Map<Block, Integer> countsByBlock,
                double xpFraction) {
            Map<String, Double> rawXpBySkill = new HashMap<>();
            countsByBlock.forEach((block, count) -> APIUtils.getXpAwardMap(ObjectType.BLOCK, EventType.BLOCK_BREAK,
                            BuiltInRegistries.BLOCK.getKey(block), LogicalSide.SERVER, player)
                    .forEach((skill, xpPerBlock) -> rawXpBySkill.merge(skill,
                            (double) xpPerBlock * count * xpFraction, Double::sum)));
            Map<String, Long> xpBySkill = new HashMap<>();
            rawXpBySkill.forEach((skill, xp) -> {
                long roundedXp = roundRandomly(xp);
                if (roundedXp > 0) {
                    xpBySkill.put(skill, roundedXp);
                }
            });
            if (!xpBySkill.isEmpty()) {
                Core.get(LogicalSide.SERVER).awardXP(List.of(player), xpBySkill);
            }
        }
    }
}
