package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.silvertide.pa_reverie.PAReverie;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class GlintRenderer {
    private static final int SOFT_WHITE_RGB_AT_LEVEL_1 = 0xFFF8E7;
    private static final int PALE_GOLD_RGB_AT_LEVEL_2 = 0xFFEFC2;
    private static final int SOFT_GOLD_RGB_AT_LEVEL_3 = 0xFFE49A;
    private static final float DIMMEST_ALPHA = 0.55f;
    private static final float BRIGHTEST_ALPHA = 0.95f;
    private static final float SHIMMERS_PER_SECOND = 1.5f;
    private static final float FADE_OUT_TICKS = 10f;
    private static final float FLASH_BEFORE_END_TICKS = 40f;
    private static final float FLASHES_PER_SECOND = 4f;
    private static final float OUTLINE_PADDING = 0.002f;
    private static final float TICKS_PER_SECOND = 20f;
    private static final int TICKS_BETWEEN_SPARKLES = 5;
    private static final int SPARKLES_IN_STRIKE_BURST = 14;
    private static final double SPARKLE_SPREAD_BEYOND_BLOCK = 0.15;
    private static final float APPEAR_CHIME_VOLUME = 0.5f;
    private static final float APPEAR_CHIME_PITCH = 1.2f;
    private static final float STRIKE_CHIME_VOLUME = 1.0f;
    private static final float STRIKE_CHIME_PITCH = 1.5f;

    private record Glint(long endGameTick, int rgb, boolean showsThroughWalls) {}

    private static final Map<BlockPos, Glint> GLINT_BY_LIT_ORE = new HashMap<>();

    private GlintRenderer() {}

    static void light(BlockPos pos, int lifetimeTicks, int glintLevel, boolean showsThroughWalls) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int rgb = switch (glintLevel) {
            case 1 -> SOFT_WHITE_RGB_AT_LEVEL_1;
            case 2 -> PALE_GOLD_RGB_AT_LEVEL_2;
            default -> SOFT_GOLD_RGB_AT_LEVEL_3;
        };
        GLINT_BY_LIT_ORE.put(pos, new Glint(level.getGameTime() + lifetimeTicks, rgb, showsThroughWalls));
        playChime(level, pos, SoundEvents.AMETHYST_BLOCK_CHIME, APPEAR_CHIME_VOLUME, APPEAR_CHIME_PITCH);
    }

    static void end(BlockPos pos, boolean struck) {
        GLINT_BY_LIT_ORE.remove(pos);
        ClientLevel level = Minecraft.getInstance().level;
        if (struck && level != null) {
            playChime(level, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, STRIKE_CHIME_VOLUME, STRIKE_CHIME_PITCH);
            for (int sparkle = 0; sparkle < SPARKLES_IN_STRIKE_BURST; sparkle++) {
                addSparkle(level, pos);
            }
        }
    }

    @SubscribeEvent
    public static void onClientLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            GLINT_BY_LIT_ORE.clear();
        }
    }

    @SubscribeEvent
    public static void sparkleAndForgetFadedGlints(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || GLINT_BY_LIT_ORE.isEmpty() || Minecraft.getInstance().isPaused()) {
            return;
        }
        long gameTick = level.getGameTime();
        GLINT_BY_LIT_ORE.values().removeIf(glint -> gameTick >= glint.endGameTick());
        if (gameTick % TICKS_BETWEEN_SPARKLES == 0) {
            GLINT_BY_LIT_ORE.keySet().forEach(pos -> addSparkle(level, pos));
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || minecraft.level == null || GLINT_BY_LIT_ORE.isEmpty()) {
            return;
        }
        long gameTick = minecraft.level.getGameTime();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);

        Vec3 cameraPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f matrix = poseStack.last().pose();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (RenderType renderType : List.of(RenderType.lines(), ReverieHighlightRenderType.linesThroughWalls())) {
            boolean drawsThroughWalls = renderType == ReverieHighlightRenderType.linesThroughWalls();
            VertexConsumer consumer = buffers.getBuffer(renderType);
            GLINT_BY_LIT_ORE.forEach((pos, glint) -> {
                if (glint.showsThroughWalls() == drawsThroughWalls) {
                    drawOutline(consumer, matrix, pos, glint, glint.endGameTick() - gameTick - partialTick);
                }
            });
            buffers.endBatch(renderType);
        }
        poseStack.popPose();
    }

    private static void drawOutline(VertexConsumer consumer, Matrix4f matrix, BlockPos pos, Glint glint,
                                    float ticksLeft) {
        boolean flashing = ticksLeft <= FLASH_BEFORE_END_TICKS;
        float pulsesPerSecond = flashing ? FLASHES_PER_SECOND : SHIMMERS_PER_SECOND;
        float pulse = 0.5f + 0.5f * Mth.cos(ticksLeft / TICKS_PER_SECOND * pulsesPerSecond * Mth.TWO_PI);
        float brightness = flashing ? BRIGHTEST_ALPHA * pulse : Mth.lerp(pulse, DIMMEST_ALPHA, BRIGHTEST_ALPHA);
        float fadeOut = Mth.clamp(ticksLeft / FADE_OUT_TICKS, 0f, 1f);
        int alpha = Math.round(brightness * fadeOut * 255f);
        ReverieHighlightLines.drawBox(consumer, matrix,
                pos.getX() - OUTLINE_PADDING, pos.getY() - OUTLINE_PADDING, pos.getZ() - OUTLINE_PADDING,
                pos.getX() + 1f + OUTLINE_PADDING, pos.getY() + 1f + OUTLINE_PADDING,
                pos.getZ() + 1f + OUTLINE_PADDING,
                (glint.rgb() >> 16) & 0xFF, (glint.rgb() >> 8) & 0xFF, glint.rgb() & 0xFF, alpha);
    }

    private static void playChime(ClientLevel level, BlockPos pos, SoundEvent chime, float volume, float pitch) {
        level.playLocalSound(pos, chime, SoundSource.BLOCKS, volume, pitch, false);
    }

    private static void addSparkle(ClientLevel level, BlockPos pos) {
        RandomSource random = level.getRandom();
        double spread = 1.0 + 2.0 * SPARKLE_SPREAD_BEYOND_BLOCK;
        level.addParticle(ParticleTypes.WAX_ON,
                pos.getX() - SPARKLE_SPREAD_BEYOND_BLOCK + random.nextDouble() * spread,
                pos.getY() - SPARKLE_SPREAD_BEYOND_BLOCK + random.nextDouble() * spread,
                pos.getZ() - SPARKLE_SPREAD_BEYOND_BLOCK + random.nextDouble() * spread,
                0.0, 0.0, 0.0);
    }
}
