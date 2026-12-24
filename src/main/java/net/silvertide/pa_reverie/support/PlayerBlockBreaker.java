package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.compat.PmmoCompat;

import java.util.List;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class PlayerBlockBreaker {
    private static final int LEVEL_EVENT_BLOCK_BREAK_PARTICLES_AND_SOUND = 2001;
    private static ServerPlayer playerReceivingDropsOfBlockBeingDestroyed;
    private static boolean abilityBreakInProgress;
    private static boolean toolWearSpared;

    private PlayerBlockBreaker() {
    }

    public static boolean isAbilityBreakInProgress() {
        return abilityBreakInProgress;
    }

    public static boolean isToolWearSpared() {
        return toolWearSpared;
    }

    public static boolean destroyAsPlayer(ServerPlayer player, BlockPos pos, boolean deliverDropsToPlayer) {
        return destroyAsPlayer(player, pos, deliverDropsToPlayer, false);
    }

    public static boolean destroyAsPlayerSparingTheTool(ServerPlayer player, BlockPos pos,
                                                        boolean deliverDropsToPlayer) {
        return destroyAsPlayer(player, pos, deliverDropsToPlayer, true);
    }

    private static boolean destroyAsPlayer(ServerPlayer player, BlockPos pos, boolean deliverDropsToPlayer,
                                           boolean sparesTheTool) {
        ServerLevel level = player.serverLevel();
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        PmmoCompat.clearVeinTargetAt(player, pos);
        ServerPlayer playerReceivingDropsOfOuterDestroy = playerReceivingDropsOfBlockBeingDestroyed;
        playerReceivingDropsOfBlockBeingDestroyed = deliverDropsToPlayer ? player : null;
        boolean outerAbilityBreakInProgress = abilityBreakInProgress;
        boolean outerToolWearSpared = toolWearSpared;
        abilityBreakInProgress = true;
        toolWearSpared = sparesTheTool;
        try {
            boolean destroyed = player.gameMode.destroyBlock(pos);
            if (destroyed) {
                player.connection.send(new ClientboundLevelEventPacket(
                        LEVEL_EVENT_BLOCK_BREAK_PARTICLES_AND_SOUND, pos, Block.getId(state), false));
            }
            return destroyed;
        } finally {
            playerReceivingDropsOfBlockBeingDestroyed = playerReceivingDropsOfOuterDestroy;
            abilityBreakInProgress = outerAbilityBreakInProgress;
            toolWearSpared = outerToolWearSpared;
        }
    }

    public static boolean holdsBackFluid(ServerLevel level, BlockPos pos) {
        if (touchesFluid(level, pos)) {
            return true;
        }
        BlockPos above = pos.above();
        while (level.getBlockState(above).getBlock() instanceof Fallable) {
            if (touchesFluid(level, above)) {
                return true;
            }
            above = above.above();
        }
        return false;
    }

    private static boolean touchesFluid(ServerLevel level, BlockPos pos) {
        return Direction.stream().anyMatch(side -> !level.getFluidState(pos.relative(side)).isEmpty());
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        ServerPlayer player = playerReceivingDropsOfBlockBeingDestroyed;
        if (player != null && event.getBreaker() == player) {
            deliverDropsToPlayer(event.getDrops(), player);
        }
    }

    public static void deliverDropsToPlayer(List<ItemEntity> drops, ServerPlayer player) {
        drops.removeIf(drop -> {
            player.getInventory().add(drop.getItem());
            if (drop.getItem().isEmpty()) {
                return true;
            }
            drop.setPos(player.position());
            return false;
        });
    }
}
