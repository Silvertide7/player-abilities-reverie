package net.silvertide.pa_reverie.support;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.compat.PmmoCompat;

import java.util.List;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class PlayerBlockBreaker {
    private static final int LEVEL_EVENT_BLOCK_BREAK_PARTICLES_AND_SOUND = 2001;
    private static ServerPlayer playerReceivingDropsOfBlockBeingDestroyed;
    private static boolean abilityBreakInProgress;

    private PlayerBlockBreaker() {
    }

    public static boolean isAbilityBreakInProgress() {
        return abilityBreakInProgress;
    }

    public static boolean destroyAsPlayer(ServerPlayer player, BlockPos pos, boolean deliverDropsToPlayer) {
        ServerLevel level = player.serverLevel();
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        PmmoCompat.clearVeinTargetAt(player, pos);
        ServerPlayer playerReceivingDropsOfOuterDestroy = playerReceivingDropsOfBlockBeingDestroyed;
        playerReceivingDropsOfBlockBeingDestroyed = deliverDropsToPlayer ? player : null;
        boolean outerAbilityBreakInProgress = abilityBreakInProgress;
        abilityBreakInProgress = true;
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
        }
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

    public static boolean breakAndDeliverDrops(ServerPlayer player, ServerLevel level, BlockPos pos,
                                               BlockState state, boolean teleportDropsToPlayer) {
        if (player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())
                || !level.mayInteract(player, pos)) {
            return false;
        }
        List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos),
                player, player.getMainHandItem());

        PmmoCompat.clearVeinTargetAt(player, pos);
        BlockEvent.BreakEvent breakEvent = new BlockEvent.BreakEvent(level, pos, state, player);
        boolean outerAbilityBreakInProgress = abilityBreakInProgress;
        abilityBreakInProgress = true;
        try {
            NeoForge.EVENT_BUS.post(breakEvent);
        } finally {
            abilityBreakInProgress = outerAbilityBreakInProgress;
        }
        if (breakEvent.isCanceled()) {
            return false;
        }

        level.removeBlock(pos, false);
        level.levelEvent(LEVEL_EVENT_BLOCK_BREAK_PARTICLES_AND_SOUND, pos, Block.getId(state));
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            if (teleportDropsToPlayer) {
                if (!player.getInventory().add(drop)) {
                    Block.popResource(level, player.blockPosition(), drop);
                }
            } else {
                Block.popResource(level, pos, drop);
            }
        }
        return true;
    }
}
