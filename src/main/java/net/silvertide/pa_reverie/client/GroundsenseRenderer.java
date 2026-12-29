package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.network.GroundsensePacket;
import net.silvertide.pa_reverie.registry.ReverieAttributes;
import net.silvertide.pa_reverie.support.GroundScan;
import org.joml.Matrix4f;

import java.util.List;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class GroundsenseRenderer {
    private static final int ROOM_RED = 0xFF, ROOM_GREEN = 0xD8, ROOM_BLUE = 0x7A;
    private static final int LAVA_RED = 0xFF, LAVA_GREEN = 0x5A, LAVA_BLUE = 0x1E;
    private static final int FIND_RED = 0x6F, FIND_GREEN = 0xE3, FIND_BLUE = 0xD0;
    private static final float ALPHA = 0.9f;
    private static final float SHARE_OF_ALPHA_IN_PLAYERS_ROOM = 0.4f;
    private static final float RIPPLE_BLOCKS_PER_TICK = 0.8f;
    private static final float SCALE_THAT_KEEPS_VISIBLE_WALLS_CLEAR = 0.97f;
    private static final float SLOWEST_STEPS_FELT = 0.1f;
    private static final double HALF_A_BLOCK = 0.5;
    private static final float TICKS_TO_FADE_IN = 6f;
    private static final float TICKS_TO_FADE_OUT = 60f;

    private record Pulse(GroundScan.Result found, Vec3 center, long startGameTime, int durationTicks,
                         boolean sensesTremors) {
        int alphaAt(double distanceFromCenter, float ticksElapsed) {
            float ticksSinceRippleArrived = ticksElapsed - (float) distanceFromCenter / RIPPLE_BLOCKS_PER_TICK;
            float fadeIn = Mth.clamp(ticksSinceRippleArrived / TICKS_TO_FADE_IN, 0f, 1f);
            float fadeOut = Mth.clamp((durationTicks - ticksElapsed) / TICKS_TO_FADE_OUT, 0f, 1f);
            return Math.round(ALPHA * fadeIn * fadeOut * 255f);
        }
    }

    private static Pulse pulse;

    private GroundsenseRenderer() {}

    static void show(GroundsensePacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }
        GroundScan.Result found = GroundScan.around(level, packet.center(), packet.range(),
                minecraft.player.getAttributeValue(ReverieAttributes.GROUNDSENSE_LAVA) >= 1,
                packet.areaAroundSurvey(), packet.hiddenAreas());
        MutableComponent whatWasFelt = describeHollowGround(found, packet);
        if (!found.finds().isEmpty()) {
            whatWasFelt.append(Component.translatable("message.pa_reverie.groundsense_finds", found.finds().size()));
        }
        boolean sensesTremors = minecraft.player.getAttributeValue(ReverieAttributes.GROUNDSENSE_TREMOR) >= 1;
        long creatures = sensesTremors ? countCreaturesInOtherRooms(level, found) : 0;
        if (creatures > 0) {
            whatWasFelt.append(Component.translatable("message.pa_reverie.groundsense_creatures", creatures));
        }
        minecraft.player.displayClientMessage(whatWasFelt, true);
        pulse = new Pulse(found, packet.center().getCenter(), level.getGameTime(), packet.durationTicks(),
                sensesTremors);
    }

    private static long countCreaturesInOtherRooms(ClientLevel level, GroundScan.Result found) {
        return StreamSupport.stream(level.entitiesForRendering().spliterator(), false)
                .filter(entity -> entity instanceof Mob && isInAnotherRoom(found, entity))
                .count();
    }

    private static boolean isInAnotherRoom(GroundScan.Result found, Entity entity) {
        Vec3 aboveTheFloor = entity.position().add(0, HALF_A_BLOCK, 0);
        return found.isInAnotherRoom().test(BlockPos.containing(aboveTheFloor));
    }

    public static boolean isFeltMovingInAnotherRoom(Entity entity) {
        return pulse != null && pulse.sensesTremors() && entity instanceof Mob mob
                && mob.walkAnimation.speed() > SLOWEST_STEPS_FELT
                && isInAnotherRoom(pulse.found(), mob)
                && pulse.alphaAt(mob.position().distanceTo(pulse.center()),
                        mob.level().getGameTime() - pulse.startGameTime()) > 0;
    }

    private static MutableComponent describeHollowGround(GroundScan.Result found, GroundsensePacket packet) {
        boolean isHollow = found.otherRooms() > 0;
        if (packet.areaAroundSurvey().isPresent()) {
            return Component.translatable(isHollow ? "message.pa_reverie.groundsense_survey_hollow"
                    : "message.pa_reverie.groundsense_survey_solid", packet.range());
        }
        return isHollow ? describeOtherRooms(found, packet.center())
                : Component.translatable("message.pa_reverie.groundsense_nothing", packet.range());
    }

    private static MutableComponent describeOtherRooms(GroundScan.Result found, BlockPos center) {
        BlockPos toNearest = found.nearestInOtherRooms().subtract(center);
        List<Component> wayToNearest = Stream.of(Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z)
                .filter(axis -> toNearest.get(axis) != 0)
                .map(axis -> describeBlocksAlong(axis, toNearest.get(axis)))
                .toList();
        return Component.translatable("message.pa_reverie.groundsense_rooms", found.otherRooms(),
                ComponentUtils.formatList(wayToNearest, Component.literal(", ")));
    }

    private static Component describeBlocksAlong(Direction.Axis axis, int blocks) {
        Direction direction = Direction.fromAxisAndDirection(axis,
                blocks > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        return Component.translatable("message.pa_reverie.groundsense_blocks_" + direction.getName(), Math.abs(blocks));
    }

    @SubscribeEvent
    public static void forgetPulseOnLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            pulse = null;
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || pulse == null || level == null) {
            return;
        }
        float ticksElapsed = level.getGameTime() - pulse.startGameTime()
                + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (ticksElapsed >= pulse.durationTicks()) {
            pulse = null;
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Matrix4f matrix = event.getPoseStack().last().pose();
        Vec3 camera = event.getCamera().getPosition();
        drawEdges(pulse.found().edges(), buffers.getBuffer(ReverieHighlightRenderType.linesOnlyBehindBlocks()),
                new Matrix4f(matrix).scale(SCALE_THAT_KEEPS_VISIBLE_WALLS_CLEAR), camera, ticksElapsed);
        buffers.endBatch(ReverieHighlightRenderType.linesOnlyBehindBlocks());
        VertexConsumer lines = buffers.getBuffer(ReverieHighlightRenderType.linesThroughWalls());
        pulse.found().finds().stream()
                .filter(find -> level.getBlockState(find).is(GroundScan.ARCHAEOLOGY_FINDS))
                .forEach(find -> drawFind(find, lines, matrix, camera, ticksElapsed));
        buffers.endBatch(ReverieHighlightRenderType.linesThroughWalls());
    }

    private static void drawEdges(List<GroundScan.Edge> edges, VertexConsumer lines, Matrix4f matrix,
                                  Vec3 camera, float ticksElapsed) {
        for (GroundScan.Edge edge : edges) {
            boolean isLava = edge.feature() == GroundScan.Feature.LAVA;
            float shareOfAlpha = edge.feature() == GroundScan.Feature.PLAYERS_ROOM ? SHARE_OF_ALPHA_IN_PLAYERS_ROOM : 1f;
            int alpha = Math.round(shareOfAlpha * pulse.alphaAt(edge.distanceFromCenter(), ticksElapsed));
            if (alpha > 0) {
                ReverieHighlightLines.drawEdge(lines, matrix, edge.axis(), (float) (edge.start().getX() - camera.x),
                        (float) (edge.start().getY() - camera.y), (float) (edge.start().getZ() - camera.z),
                        edge.length(), isLava ? LAVA_RED : ROOM_RED, isLava ? LAVA_GREEN : ROOM_GREEN,
                        isLava ? LAVA_BLUE : ROOM_BLUE, alpha);
            }
        }
    }

    private static void drawFind(BlockPos find, VertexConsumer lines, Matrix4f matrix, Vec3 camera,
                                 float ticksElapsed) {
        int alpha = pulse.alphaAt(find.getCenter().distanceTo(pulse.center()), ticksElapsed);
        if (alpha > 0) {
            Vec3 fromCamera = Vec3.atLowerCornerOf(find).subtract(camera);
            float x = (float) fromCamera.x, y = (float) fromCamera.y, z = (float) fromCamera.z;
            ReverieHighlightLines.drawBoxEdgesTheBoxDoesNotHide(lines, matrix, Vec3.ZERO,
                    x, y, z, x + 1, y + 1, z + 1, FIND_RED, FIND_GREEN, FIND_BLUE, alpha);
        }
    }
}
