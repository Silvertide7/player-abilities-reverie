package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.BackfillAbility;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.network.LastBackfillPacket;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.BackfillJob;
import net.silvertide.pa_reverie.support.BackfillPlan;
import net.silvertide.pa_reverie.support.CarriedEarth;
import net.silvertide.pa_reverie.support.GritPayment;
import net.silvertide.player_abilities.api.AbilityAPI;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class BackfillPreviewRenderer {
    private static final int TICKS_BETWEEN_PREVIEWS = 4;
    private static final int EARTH_ARGB = 0xE6000000 | ReverieHighlightLines.SURVEY_RGB;
    private static final int NOTHING_CAN_BE_PLACED_ARGB = 0xE6E0281C;

    private static BackfillPlan shown = BackfillPlan.NOTHING;
    private static VoxelShape outline = Shapes.empty();
    private static int blocksItCanPlace;
    private static final Set<BlockPos> LAST_BACKFILL = new HashSet<>();
    private static int ticksLastBackfillCanBeTakenBack;
    private static boolean wasAimingToTakeItBack;
    private static boolean isStillBuilding;

    private BackfillPreviewRenderer() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            shown = BackfillPlan.NOTHING;
            LAST_BACKFILL.clear();
            isStillBuilding = false;
            return;
        }
        if (!isStillBuilding) {
            ticksLastBackfillCanBeTakenBack--;
        }
        if (player.tickCount % TICKS_BETWEEN_PREVIEWS == 0) {
            updatePreview(player);
        }
    }

    private static void updatePreview(LocalPlayer player) {
        boolean isSelected = isBackfillSelected(player);
        boolean isAimingToTakeItBack = isSelected && isAimingToTakeBackTheLastBackfill(player);
        if (isAimingToTakeItBack && !wasAimingToTakeItBack) {
            showAboveHotbar(Component.translatable("message.pa_reverie.backfill_take_back"));
        }
        wasAimingToTakeItBack = isAimingToTakeItBack;
        BackfillPlan plan = isSelected && !isAimingToTakeItBack && !SurveyRenderer.isPlacingACorner()
                ? BackfillPlan.aimedBy(player, AbilityAPI.getLevel(player, ReverieAbilities.BACKFILL.get()),
                        SurveyRenderer.surveyToBackfill())
                : BackfillPlan.NOTHING;
        int canPlaceNow = Math.min(plan.blocks().size(), Math.min(
                CarriedEarth.count(player, plan.mayUseFallingEarth()),
                GritPayment.mostPaymentsAffordable(player, BackfillAbility.gritPerBlock(player))));
        boolean needsNewText = plan.blocks().size() != shown.blocks().size() || canPlaceNow != blocksItCanPlace;
        if (!plan.equals(shown)) {
            shown = plan;
            outline = outlineOf(plan);
        }
        blocksItCanPlace = canPlaceNow;
        if (needsNewText && !isStillBuilding && !plan.blocks().isEmpty()) {
            int grit = player.isCreative() ? 0
                    : (int) Math.ceil(canPlaceNow * BackfillAbility.gritPerBlock(player));
            showAboveHotbar(Component.translatable("message.pa_reverie.backfill_preview",
                    canPlaceNow, plan.blocks().size(), grit));
        }
    }

    static void rememberLastBackfill(LastBackfillPacket packet) {
        if (!packet.extendsTheLastOne()) {
            LAST_BACKFILL.clear();
        }
        LAST_BACKFILL.addAll(packet.blocks());
        ticksLastBackfillCanBeTakenBack = BackfillJob.TICKS_TO_TAKE_IT_BACK;
        if (packet.blocks().isEmpty()) {
            isStillBuilding = false;
        } else if (!packet.extendsTheLastOne()) {
            isStillBuilding = true;
        }
    }

    private static boolean isAimingToTakeBackTheLastBackfill(LocalPlayer player) {
        return ticksLastBackfillCanBeTakenBack > 0 && player.isSecondaryUseActive()
                && player.pick(BackfillPlan.AIM_REACH_BLOCKS, 1, false) instanceof BlockHitResult aimedAt
                && LAST_BACKFILL.contains(aimedAt.getBlockPos())
                && player.level().getBlockState(aimedAt.getBlockPos()).is(GritAbility.GRIT_BLOCKS);
    }

    private static void showAboveHotbar(Component message) {
        Minecraft.getInstance().gui.setOverlayMessage(message, false);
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
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderType lineType = ReverieHighlightRenderType.linesThroughWalls();
        VertexConsumer lines = buffers.getBuffer(lineType);
        int color = blocksItCanPlace > 0 ? EARTH_ARGB : NOTHING_CAN_BE_PLACED_ARGB;
        outline.forAllEdges((fromX, fromY, fromZ, toX, toY, toZ) -> addLine(lines, pose,
                new Vec3(fromX, fromY, fromZ).subtract(cameraPos), new Vec3(toX, toY, toZ).subtract(cameraPos), color));
        buffers.endBatch(lineType);
    }

    private static void addLine(VertexConsumer lines, PoseStack.Pose pose, Vec3 from, Vec3 to, int color) {
        Vec3 along = to.subtract(from).normalize();
        for (Vec3 end : List.of(from, to)) {
            lines.addVertex(pose, (float) end.x, (float) end.y, (float) end.z).setColor(color)
                    .setNormal(pose, (float) along.x, (float) along.y, (float) along.z);
        }
    }
}
