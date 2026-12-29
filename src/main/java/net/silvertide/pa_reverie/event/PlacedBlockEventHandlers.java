package net.silvertide.pa_reverie.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.support.PlacedBlocks;

import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class PlacedBlockEventHandlers {

    private PlacedBlockEventHandlers() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rememberPlacedBlocks(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || grewFromTheBlockThatWasThere(event)) {
            return;
        }
        List<BlockSnapshot> replacedBlocks = event instanceof BlockEvent.EntityMultiPlaceEvent multiPlace
                ? multiPlace.getReplacedBlockSnapshots()
                : List.of(event.getBlockSnapshot());
        UUID placer = event.getEntity() instanceof ServerPlayer player ? player.getUUID() : null;
        for (BlockSnapshot replacedBlock : replacedBlocks) {
            if (level.getBlockState(replacedBlock.getPos()).is(PlacedBlocks.TRACKS_PLACEMENT)) {
                PlacedBlocks.remember(level, replacedBlock.getPos(), placer);
            }
        }
    }

    private static boolean grewFromTheBlockThatWasThere(BlockEvent.EntityPlaceEvent event) {
        return !event.getBlockSnapshot().getState().canBeReplaced();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void forgetBrokenBlockOnceItIsGone(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getState().is(PlacedBlocks.TRACKS_PLACEMENT)) {
            PlacedBlocks.forgetAtEndOfTickIfBlockIsGone(level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void forgetExplodedBlocksOnceTheyAreGone(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            for (BlockPos pos : event.getAffectedBlocks()) {
                if (level.getBlockState(pos).is(PlacedBlocks.TRACKS_PLACEMENT)) {
                    PlacedBlocks.forgetAtEndOfTickIfBlockIsGone(level, pos);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void carryPlacedRecordIntoFall(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getLevel() instanceof ServerLevel level
                && event.getEntity() instanceof FallingBlockEntity fallingBlock) {
            PlacedBlocks.carryPlacedRecordIntoFall(level, fallingBlock);
        }
    }

    @SubscribeEvent
    public static void restorePlacedRecordWhereItLanded(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && event.getEntity() instanceof FallingBlockEntity fallingBlock) {
            PlacedBlocks.restorePlacedRecordWhereItLanded(level, fallingBlock);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void notePlacedBlocksAPistonMayMove(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!event.getPistonMoveType().isExtend) {
            if (level.getBlockState(event.getPos()).is(Blocks.STICKY_PISTON)) {
                PlacedBlocks.notePlacedBlocksAStickyPistonMayPull(level, event.getPos(), event.getDirection());
            }
            return;
        }
        PistonStructureResolver structure = event.getStructureHelper();
        if (structure != null && structure.resolve()) {
            PlacedBlocks.notePlacedBlocksAPistonWillMove(level, structure.getToPush());
        }
    }

    @SubscribeEvent
    public static void followPlacedBlocksThePistonMoved(PistonEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PlacedBlocks.followPlacedBlocksThePistonMoved(level, event.getPistonMoveType().isExtend
                    ? event.getDirection()
                    : event.getDirection().getOpposite());
        }
    }

    @SubscribeEvent
    public static void forgetPositionsWhoseBlockIsGone(ServerTickEvent.Post event) {
        PlacedBlocks.forgetPositionsWhoseBlockIsGone(event.getServer());
    }
}
