package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.entity.BurrowEntity;
import net.silvertide.pa_reverie.network.SurveyDepthPacket;
import net.silvertide.pa_reverie.network.SurveyPacket;
import net.silvertide.pa_reverie.support.SurveyBox;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class SurveyRenderer {
    private static final int TICKS_BETWEEN_SCANS = 10;
    private static final int MOST_BLOCKS_LEFT_TO_COUNT_DOWN = 5;
    private static final int TICKS_BEFORE_THE_SIZE_TEXT_FADES = 40;
    private static final float SCALE_THAT_LIFTS_LINES_OFF_BLOCK_FACES = 0.995f;
    private static final float BORDER_ALPHA = 0.8f;
    private static final float PREVIEW_ALPHA = 0.9f;
    private static final int HAZARD_RED = 0xE0, HAZARD_GREEN = 0x28, HAZARD_BLUE = 0x1C, HAZARD_ALPHA = 0x60;

    private static final int FARTHEST_HAZARD_SHOWN_BLOCKS = 8;

    private record Hazard(BlockPos pos, Direction face) {
    }

    private static SurveyPacket shown = SurveyPacket.NOTHING_STAKED;
    private static int blocksBelowTheCorners;
    private static BoundingBox previewWhoseSizeWasLastShown;
    private static int ticksUntilSizeIsShownAgain;
    private static List<Hazard> hazards = List.of();
    private static int blocksLeft;

    private SurveyRenderer() {}

    static boolean isTheStakedSurveyLoose() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getGameTime() < shown.gameTimeSurveySettles();
    }

    static boolean isInTheStakedSurvey(BlockPos pos) {
        return shown.survey().filter(survey -> survey.isInside(pos)).isPresent();
    }

    static Optional<BoundingBox> surveyToBackfill() {
        return shown.survey().or(shown::finishedSurvey);
    }

    static boolean isPlacingACorner() {
        return shown.firstCorner().isPresent();
    }

    static void show(SurveyPacket packet) {
        if (!packet.firstCorner().equals(shown.firstCorner())) {
            blocksBelowTheCorners = 0;
            previewWhoseSizeWasLastShown = packet.firstCorner().map(BoundingBox::new).orElse(null);
            ticksUntilSizeIsShownAgain = TICKS_BEFORE_THE_SIZE_TEXT_FADES;
        }
        if (packet.survey().isEmpty() && blocksLeft > 0 && blocksLeft <= MOST_BLOCKS_LEFT_TO_COUNT_DOWN) {
            showAboveHotbar(Component.empty());
        }
        boolean isSameSurvey = packet.survey().equals(shown.survey());
        shown = packet;
        if (!isSameSurvey) {
            hazards = List.of();
            blocksLeft = 0;
            scanSurvey();
        }
    }

    @SubscribeEvent
    public static void onClientLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            show(SurveyPacket.NOTHING_STAKED);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        keepShowingPreviewSize();
        if (shown.survey().isPresent() && level.getGameTime() % TICKS_BETWEEN_SCANS == 0) {
            int blocksLeftBefore = blocksLeft;
            scanSurvey();
            if (blocksLeft <= MOST_BLOCKS_LEFT_TO_COUNT_DOWN && blocksLeft != blocksLeftBefore) {
                showAboveHotbar(blocksLeft == 0 ? Component.empty()
                        : Component.translatable("message.pa_reverie.survey_blocks_left", blocksLeft));
            }
        }
    }

    @SubscribeEvent
    public static void setDepthByCrouchScrolling(InputEvent.MouseScrollingEvent event) {
        Player player = Minecraft.getInstance().player;
        double scrolled = event.getScrollDeltaY() != 0 ? event.getScrollDeltaY() : -event.getScrollDeltaX();
        if (player == null || shown.firstCorner().isEmpty() || scrolled == 0
                || !player.isSecondaryUseActive() || !player.getMainHandItem().is(ItemTags.SHOVELS)) {
            return;
        }
        event.setCanceled(true);
        int newDepth = SurveyBox.clampDepth(blocksBelowTheCorners - (int) Math.signum(scrolled),
                shown.mostBlocks());
        if (newDepth != blocksBelowTheCorners) {
            blocksBelowTheCorners = newDepth;
            BlockPos firstCorner = shown.firstCorner().get();
            PacketDistributor.sendToServer(new SurveyDepthPacket(firstCorner, newDepth));
            showSizeOf(previewFrom(firstCorner));
        }
    }

    private static void keepShowingPreviewSize() {
        if (shown.firstCorner().isEmpty() || cornerAimedAt().isEmpty()) {
            return;
        }
        BoundingBox preview = previewFrom(shown.firstCorner().get());
        ticksUntilSizeIsShownAgain--;
        if (!preview.equals(previewWhoseSizeWasLastShown) || ticksUntilSizeIsShownAgain <= 0) {
            showSizeOf(preview);
        }
    }

    private static void showSizeOf(BoundingBox preview) {
        previewWhoseSizeWasLastShown = preview;
        ticksUntilSizeIsShownAgain = TICKS_BEFORE_THE_SIZE_TEXT_FADES;
        MutableComponent size = Component.translatable("message.pa_reverie.survey_size",
                preview.getXSpan(), preview.getYSpan(), preview.getZSpan(),
                SurveyBox.blocksIn(preview), shown.mostBlocks());
        if (!fits(preview)) {
            size.withStyle(ChatFormatting.RED);
        } else if (blocksBelowTheCorners == 0) {
            size.append(Component.translatable("message.pa_reverie.survey_depth_hint"));
        }
        showAboveHotbar(size);
    }

    private static void showAboveHotbar(Component message) {
        Minecraft.getInstance().gui.setOverlayMessage(message, false);
    }

    private static Optional<BlockPos> cornerAimedAt() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getMainHandItem().is(ItemTags.SHOVELS)
                && minecraft.hitResult instanceof BlockHitResult aimedAt
                && aimedAt.getType() == HitResult.Type.BLOCK) {
            return Optional.of(aimedAt.getBlockPos());
        }
        return Optional.empty();
    }

    private static BoundingBox previewFrom(BlockPos firstCorner) {
        return SurveyBox.between(firstCorner, cornerAimedAt().orElse(firstCorner), blocksBelowTheCorners);
    }

    private static boolean fits(BoundingBox preview) {
        return SurveyBox.blocksIn(preview) <= shown.mostBlocks();
    }

    private static void scanSurvey() {
        ClientLevel level = Minecraft.getInstance().level;
        Player player = Minecraft.getInstance().player;
        if (level == null || player == null || shown.survey().isEmpty() || !isFullyLoaded(level, shown.survey().get())
                || player.getVehicle() instanceof BurrowEntity) {
            return;
        }
        List<Hazard> hazardsFound = new ArrayList<>();
        int blocksLeftFound = 0;
        BoundingBox survey = shown.survey().get();
        for (BlockPos pos : BlockPos.betweenClosed(survey.minX(), survey.minY(), survey.minZ(),
                survey.maxX(), survey.maxY(), survey.maxZ())) {
            if (level.getBlockState(pos).is(GritAbility.GRIT_BLOCKS)) {
                blocksLeftFound++;
            }
            if (pos.closerToCenterThan(player.position(), FARTHEST_HAZARD_SHOWN_BLOCKS)) {
                addFacesTouchingFluid(level, pos, hazardsFound);
            }
        }
        hazards = hazardsFound;
        blocksLeft = blocksLeftFound;
    }

    private static boolean isFullyLoaded(ClientLevel level, BoundingBox survey) {
        return survey.intersectingChunks()
                .allMatch(chunkPos -> level.getChunkSource().hasChunk(chunkPos.x, chunkPos.z));
    }

    private static void addFacesTouchingFluid(ClientLevel level, BlockPos pos, List<Hazard> hazardsFound) {
        if (!level.getFluidState(pos).isEmpty()) {
            return;
        }
        for (Direction face : Direction.values()) {
            if (!level.getFluidState(pos.relative(face)).isEmpty()) {
                hazardsFound.add(new Hazard(pos.immutable(), face));
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || shown.firstCorner().isEmpty() && shown.survey().isEmpty()) {
            return;
        }
        Vec3 cameraPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.scale(SCALE_THAT_LIFTS_LINES_OFF_BLOCK_FACES, SCALE_THAT_LIFTS_LINES_OFF_BLOCK_FACES,
                SCALE_THAT_LIFTS_LINES_OFF_BLOCK_FACES);
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        drawHazards(buffers, poseStack.last().pose());
        shown.survey().ifPresent(survey -> drawSurvey(buffers, poseStack, survey));
        shown.firstCorner().ifPresent(firstCorner -> drawPreview(buffers, poseStack, previewFrom(firstCorner)));
        poseStack.popPose();
    }

    private static void drawSurvey(MultiBufferSource.BufferSource buffers, PoseStack poseStack, BoundingBox survey) {
        RenderType borderType = ReverieHighlightRenderType.linesHiddenByWalls();
        drawEarthBox(buffers.getBuffer(borderType), poseStack, survey, BORDER_ALPHA);
        buffers.endBatch(borderType);
    }

    private static void drawPreview(MultiBufferSource.BufferSource buffers, PoseStack poseStack, BoundingBox preview) {
        RenderType previewType = ReverieHighlightRenderType.linesThroughWalls();
        VertexConsumer lines = buffers.getBuffer(previewType);
        if (fits(preview)) {
            drawEarthBox(lines, poseStack, preview, PREVIEW_ALPHA);
        } else {
            LevelRenderer.renderLineBox(poseStack, lines, AABB.of(preview),
                    HAZARD_RED / 255f, HAZARD_GREEN / 255f, HAZARD_BLUE / 255f, PREVIEW_ALPHA);
        }
        buffers.endBatch(previewType);
    }

    private static void drawEarthBox(VertexConsumer lines, PoseStack poseStack, BoundingBox box, float alpha) {
        LevelRenderer.renderLineBox(poseStack, lines, AABB.of(box),
                FastColor.ARGB32.red(ReverieHighlightLines.SURVEY_RGB) / 255f,
                FastColor.ARGB32.green(ReverieHighlightLines.SURVEY_RGB) / 255f,
                FastColor.ARGB32.blue(ReverieHighlightLines.SURVEY_RGB) / 255f, alpha);
    }

    private static void drawHazards(MultiBufferSource.BufferSource buffers, Matrix4f matrix) {
        if (hazards.isEmpty()) {
            return;
        }
        RenderType quadType = ReverieHighlightRenderType.flashThroughWalls();
        VertexConsumer quads = buffers.getBuffer(quadType);
        for (Hazard hazard : hazards) {
            Vec3 outward = Vec3.atLowerCornerOf(hazard.face().getNormal());
            Vec3 center = Vec3.atCenterOf(hazard.pos()).add(outward.scale(0.5));
            Direction.Axis axis = hazard.face().getAxis();
            Vec3 across = axis == Direction.Axis.X ? new Vec3(0, 0.5, 0) : new Vec3(0.5, 0, 0);
            Vec3 otherAcross = axis == Direction.Axis.Z ? new Vec3(0, 0.5, 0) : new Vec3(0, 0, 0.5);
            addHazardCorner(quads, matrix, center.subtract(across).subtract(otherAcross));
            addHazardCorner(quads, matrix, center.add(across).subtract(otherAcross));
            addHazardCorner(quads, matrix, center.add(across).add(otherAcross));
            addHazardCorner(quads, matrix, center.subtract(across).add(otherAcross));
        }
        buffers.endBatch(quadType);
    }

    private static void addHazardCorner(VertexConsumer quads, Matrix4f matrix, Vec3 corner) {
        quads.addVertex(matrix, (float) corner.x, (float) corner.y, (float) corner.z)
                .setColor(HAZARD_RED, HAZARD_GREEN, HAZARD_BLUE, HAZARD_ALPHA);
    }
}
