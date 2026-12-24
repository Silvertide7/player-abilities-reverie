package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.BackfillPlan;
import net.silvertide.pa_reverie.support.CarriedEarth;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class BackfillPreviewRenderer {
    private static final int TICKS_BETWEEN_PREVIEWS = 4;
    private static final int EARTH_ARGB = 0xE6D9A05B;
    private static final int NOTHING_CAN_BE_PLACED_ARGB = 0xE6E0281C;
    private static final BackfillPlan NOTHING_PLANNED = new BackfillPlan(List.of(), Optional.empty());

    private static BackfillPlan shown = NOTHING_PLANNED;
    private static VoxelShape outline = Shapes.empty();
    private static int blocksItCanPlace;

    private BackfillPreviewRenderer() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            shown = NOTHING_PLANNED;
        } else if (player.tickCount % TICKS_BETWEEN_PREVIEWS == 0) {
            updatePreview(player);
        }
    }

    private static void updatePreview(LocalPlayer player) {
        BackfillPlan plan = isBackfillSelected(player) && !SurveyRenderer.isPlacingACorner()
                ? BackfillPlan.aimedBy(player, AbilityAPI.getLevel(player, ReverieAbilities.BACKFILL.get()),
                        SurveyRenderer.surveyToBackfill())
                : NOTHING_PLANNED;
        int canPlaceNow = Math.min(plan.blocks().size(), Math.min(
                CarriedEarth.count(player, plan.mayUseFallingEarth()),
                GritPayment.mostBlocksAffordable(player, ServerConfigs.BACKFILL_GRIT_PER_BLOCK.get())));
        boolean needsNewText = plan.blocks().size() != shown.blocks().size() || canPlaceNow != blocksItCanPlace;
        if (!plan.equals(shown)) {
            shown = plan;
            outline = outlineOf(plan);
        }
        blocksItCanPlace = canPlaceNow;
        if (needsNewText && !plan.blocks().isEmpty()) {
            int grit = player.isCreative() ? 0
                    : (int) Math.ceil(canPlaceNow * ServerConfigs.BACKFILL_GRIT_PER_BLOCK.get());
            Minecraft.getInstance().gui.setOverlayMessage(Component.translatable("message.pa_reverie.backfill_preview",
                    canPlaceNow, plan.blocks().size(), grit), false);
        }
    }

    private static boolean isBackfillSelected(LocalPlayer player) {
        return AbilityAPI.getSelected(player).filter(ReverieAbilities.BACKFILL.get()::equals).isPresent();
    }

    private static VoxelShape outlineOf(BackfillPlan plan) {
        return plan.surveyToFill()
                .map(survey -> Shapes.create(AABB.of(survey)))
                .orElseGet(() -> plan.blocks().stream()
                        .map(pos -> Shapes.create(new AABB(pos)))
                        .reduce(Shapes.empty(), Shapes::or));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shown.blocks().isEmpty()) {
            return;
        }
        Vec3 cameraPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderType lineType = ReverieHighlightRenderType.linesThroughWalls();
        VertexConsumer lines = buffers.getBuffer(lineType);
        int color = blocksItCanPlace > 0 ? EARTH_ARGB : NOTHING_CAN_BE_PLACED_ARGB;
        outline.forAllEdges((fromX, fromY, fromZ, toX, toY, toZ) -> addLine(lines, poseStack.last(),
                new Vec3(fromX, fromY, fromZ), new Vec3(toX, toY, toZ), color));
        buffers.endBatch(lineType);
        poseStack.popPose();
    }

    private static void addLine(VertexConsumer lines, PoseStack.Pose pose, Vec3 from, Vec3 to, int color) {
        Vec3 along = to.subtract(from).normalize();
        for (Vec3 end : List.of(from, to)) {
            lines.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(color)
                    .setNormal(pose, (float) along.x, (float) along.y, (float) along.z);
        }
    }
}
