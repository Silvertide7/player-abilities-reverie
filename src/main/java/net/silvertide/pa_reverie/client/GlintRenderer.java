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
import net.minecraft.util.FastColor.ARGB32;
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
import net.silvertide.pa_reverie.ability.GlintAbility;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class GlintRenderer {
    private static final int[] OUTLINE_RGB_BY_TIER = {
            0xFFFFFF,
            0xFFEEAA,
            0xFFD447,
            0xFFB234,
            0xFF7B2C
    };
    private static final int FABLED_DEEP_RGB = 0xFF4A1C;
    private static final int FABLED_BRIGHT_RGB = 0xFFE27A;
    private static final float FABLED_SHIMMERS_PER_SECOND = 3f;
    private static final int SPARKLES_WHEN_FABLED = 24;
    private static final float FABLED_SOUND_VOLUME = 1.0f;
    private static final float FABLED_SOUND_PITCH = 1.6f;
    private static final float DIMMEST_ALPHA = 0.55f;
    private static final float BRIGHTEST_ALPHA = 0.95f;
    private static final float SHIMMERS_PER_SECOND = 1.5f;
    private static final float FADE_OUT_TICKS = 10f;
    private static final float FLASH_BEFORE_END_TICKS = 40f;
    private static final float FLASHES_PER_SECOND = 4f;
    private static final float OUTLINE_PADDING = 0.002f;
    private static final float TIER_FRAME_SPACING = 0.005f;
    private static final float TIER_FRAME_ALPHA_LOST_PER_FRAME = 0.15f;
    private static final long TICKS_KEPT_AFTER_END_IN_CASE_THE_SERVER_IS_BEHIND = 40;
    private static final float FLASH_TICKS = 12f;
    private static final float FLASH_PEAK_ALPHA = 0.6f;
    private static final float FLASH_PADDING = 0.004f;
    private static final int SPARKLES_WHEN_CHARGED = 6;
    private static final float FLARE_STROBES_PER_SECOND = 6f;
    private static final float FLARE_STROBE_PEAK_ALPHA = 0.7f;
    private static final float FLARE_CHIME_PITCH = 2.0f;
    private static final float FLARE_SETTLE_VOLUME = 0.6f;
    private static final float FLARE_SETTLE_PITCH = 0.6f;
    private static final float CHARGE_RESONANCE_VOLUME = 0.8f;
    private static final float TICKS_PER_SECOND = 20f;
    private static final int TICKS_BETWEEN_SPARKLES = 5;
    private static final int SPARKLES_IN_STRIKE_BURST = 14;
    private static final double SPARKLE_SPREAD_BEYOND_BLOCK = 0.15;
    private static final float APPEAR_CHIME_VOLUME = 0.5f;
    private static final float APPEAR_CHIME_PITCH_AT_TIER_1 = 1.2f;
    private static final float CHIME_PITCH_RISE_PER_TIER = 0.15f;
    private static final float STRIKE_CHIME_VOLUME = 1.0f;
    private static final float STRIKE_CHIME_PITCH = 1.5f;

    private record Glint(long endGameTick, int tier, boolean showsThroughWalls, long flashStartGameTick,
                         long flareEndGameTick, int flareTierBonus, boolean chargedWhileFlaring) {
        boolean isFlaringAt(long gameTick) {
            return gameTick < flareEndGameTick;
        }

        int shownTierAt(long gameTick) {
            if (!isFlaringAt(gameTick)) {
                return tier;
            }
            int highestTierThisFlareCanReach = chargedWhileFlaring
                    ? GlintAbility.FABLED_TIER : GlintAbility.HIGHEST_TIER;
            return Math.min(highestTierThisFlareCanReach, tier + flareTierBonus);
        }

        float ticksSinceFlash(long gameTick, float partialTick) {
            return (gameTick - flashStartGameTick) + partialTick;
        }

        int rgbAt(long gameTick, float partialTick) {
            int shownTier = shownTierAt(gameTick);
            if (shownTier >= GlintAbility.FABLED_TIER) {
                float shimmer = 0.5f + 0.5f * Mth.cos(ticksSinceFlash(gameTick, partialTick) / TICKS_PER_SECOND
                        * FABLED_SHIMMERS_PER_SECOND * Mth.TWO_PI);
                return ARGB32.lerp(shimmer, FABLED_DEEP_RGB, FABLED_BRIGHT_RGB) & 0xFFFFFF;
            }
            return OUTLINE_RGB_BY_TIER[Math.clamp(shownTier, 1, OUTLINE_RGB_BY_TIER.length) - 1];
        }
    }

    private static final Map<BlockPos, Glint> GLINT_BY_LIT_ORE = new HashMap<>();

    private GlintRenderer() {}

    static boolean isLitGlint(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        Glint glint = GLINT_BY_LIT_ORE.get(pos);
        return level != null && glint != null && level.getGameTime() < glint.endGameTick();
    }

    static void light(BlockPos pos, int lifetimeTicks, int tier, boolean showsThroughWalls, int flareTicks,
                      int flareTierBonus) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        long gameTime = level.getGameTime();
        GLINT_BY_LIT_ORE.put(pos, new Glint(gameTime + lifetimeTicks, tier, showsThroughWalls, gameTime,
                flareTicks > 0 ? gameTime + flareTicks : 0, flareTierBonus, false));
        if (flareTicks > 0) {
            playChime(level, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, CHARGE_RESONANCE_VOLUME, FLARE_CHIME_PITCH);
            playChime(level, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, APPEAR_CHIME_VOLUME, FLARE_CHIME_PITCH);
        } else {
            playChime(level, pos, SoundEvents.AMETHYST_BLOCK_CHIME, APPEAR_CHIME_VOLUME, chimePitchAt(tier));
        }
    }

    static void charge(BlockPos pos, int tier, boolean chargedWhileFlaring) {
        ClientLevel level = Minecraft.getInstance().level;
        Glint glint = GLINT_BY_LIT_ORE.get(pos);
        if (level == null || glint == null) {
            return;
        }
        long gameTime = level.getGameTime();
        Glint charged = new Glint(glint.endGameTick(), tier, glint.showsThroughWalls(), gameTime,
                glint.flareEndGameTick(), glint.flareTierBonus(), chargedWhileFlaring);
        GLINT_BY_LIT_ORE.put(pos, charged);
        if (charged.shownTierAt(gameTime) >= GlintAbility.FABLED_TIER
                && glint.shownTierAt(gameTime) < GlintAbility.FABLED_TIER) {
            playChime(level, pos, SoundEvents.BEACON_ACTIVATE, FABLED_SOUND_VOLUME, FABLED_SOUND_PITCH);
            for (int sparkle = 0; sparkle < SPARKLES_WHEN_FABLED; sparkle++) {
                addSparkle(level, pos);
            }
        }
        playChime(level, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, CHARGE_RESONANCE_VOLUME, chimePitchAt(tier));
        playChime(level, pos, SoundEvents.AMETHYST_BLOCK_CHIME, APPEAR_CHIME_VOLUME, chimePitchAt(tier));
        for (int sparkle = 0; sparkle < SPARKLES_WHEN_CHARGED; sparkle++) {
            addSparkle(level, pos);
        }
    }

    static void extend(BlockPos pos, int ticksLeft) {
        ClientLevel level = Minecraft.getInstance().level;
        Glint glint = GLINT_BY_LIT_ORE.get(pos);
        if (level == null || glint == null) {
            return;
        }
        GLINT_BY_LIT_ORE.put(pos, new Glint(level.getGameTime() + ticksLeft, glint.tier(), glint.showsThroughWalls(),
                glint.flashStartGameTick(), glint.flareEndGameTick(), glint.flareTierBonus(),
                glint.chargedWhileFlaring()));
    }

    private static float chimePitchAt(int tier) {
        return APPEAR_CHIME_PITCH_AT_TIER_1 + CHIME_PITCH_RISE_PER_TIER * (tier - 1);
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
        GLINT_BY_LIT_ORE.values().removeIf(glint ->
                gameTick >= glint.endGameTick() + TICKS_KEPT_AFTER_END_IN_CASE_THE_SERVER_IS_BEHIND);
        GLINT_BY_LIT_ORE.replaceAll((pos, glint) -> {
            if (glint.flareEndGameTick() == 0 || glint.isFlaringAt(gameTick)) {
                return glint;
            }
            playChime(level, pos, SoundEvents.AMETHYST_BLOCK_STEP, FLARE_SETTLE_VOLUME, FLARE_SETTLE_PITCH);
            return new Glint(glint.endGameTick(), glint.tier(), glint.showsThroughWalls(), glint.flashStartGameTick(),
                    0, glint.flareTierBonus(), glint.chargedWhileFlaring());
        });
        if (gameTick % TICKS_BETWEEN_SPARKLES == 0) {
            GLINT_BY_LIT_ORE.forEach((pos, glint) -> {
                if (gameTick < glint.endGameTick()) {
                    addSparkle(level, pos);
                }
            });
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
        drawGlints(buffers, matrix, cameraPos, gameTick, partialTick, false,
                ReverieHighlightRenderType.flash(), RenderType.lines());
        drawGlints(buffers, matrix, cameraPos, gameTick, partialTick, true,
                ReverieHighlightRenderType.flashThroughWalls(), ReverieHighlightRenderType.linesThroughWalls());
        poseStack.popPose();
    }

    private static void drawGlints(MultiBufferSource.BufferSource buffers, Matrix4f matrix, Vec3 camera,
                                   long gameTick, float partialTick, boolean drawsThroughWalls,
                                   RenderType flashType, RenderType outlineType) {
        VertexConsumer flashConsumer = buffers.getBuffer(flashType);
        for (Map.Entry<BlockPos, Glint> litOre : GLINT_BY_LIT_ORE.entrySet()) {
            if (litOre.getValue().showsThroughWalls() == drawsThroughWalls) {
                drawFlash(flashConsumer, matrix, camera, litOre.getKey(), litOre.getValue(), gameTick, partialTick);
            }
        }
        buffers.endBatch(flashType);
        VertexConsumer outlineConsumer = buffers.getBuffer(outlineType);
        for (Map.Entry<BlockPos, Glint> litOre : GLINT_BY_LIT_ORE.entrySet()) {
            if (litOre.getValue().showsThroughWalls() == drawsThroughWalls) {
                drawOutline(outlineConsumer, matrix, camera, litOre.getKey(), litOre.getValue(), gameTick,
                        partialTick);
            }
        }
        buffers.endBatch(outlineType);
    }

    private static void drawFlash(VertexConsumer consumer, Matrix4f matrix, Vec3 camera, BlockPos pos, Glint glint,
                                  long gameTick, float partialTick) {
        float ticksSinceFlash = glint.ticksSinceFlash(gameTick, partialTick);
        float brightness;
        if (glint.isFlaringAt(gameTick)) {
            float strobe = 0.5f + 0.5f * Mth.cos(ticksSinceFlash / TICKS_PER_SECOND * FLARE_STROBES_PER_SECOND
                    * Mth.TWO_PI);
            brightness = FLARE_STROBE_PEAK_ALPHA * strobe;
        } else if (ticksSinceFlash >= 0f && ticksSinceFlash < FLASH_TICKS) {
            float flashLeft = 1f - ticksSinceFlash / FLASH_TICKS;
            brightness = FLASH_PEAK_ALPHA * flashLeft * flashLeft;
        } else {
            return;
        }
        int alpha = Math.round(brightness * 255f);
        int rgb = glint.rgbAt(gameTick, partialTick);
        drawFacesTheCubeDoesNotHide(consumer, matrix, camera,
                pos.getX() - FLASH_PADDING, pos.getY() - FLASH_PADDING, pos.getZ() - FLASH_PADDING,
                pos.getX() + 1f + FLASH_PADDING, pos.getY() + 1f + FLASH_PADDING, pos.getZ() + 1f + FLASH_PADDING,
                (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alpha);
    }

    private static void drawFacesTheCubeDoesNotHide(VertexConsumer consumer, Matrix4f matrix, Vec3 camera,
                                                    float x0, float y0, float z0, float x1, float y1, float z1,
                                                    int r, int g, int b, int a) {
        boolean[] faceIsSeen = {camera.y < y0, camera.y > y1, camera.z < z0, camera.z > z1, camera.x < x0,
                camera.x > x1};
        float[][] faces = {
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0},
                {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
                {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}
        };
        for (int face = 0; face < faces.length; face++) {
            if (!faceIsSeen[face]) {
                continue;
            }
            for (int corner = 0; corner < 4; corner++) {
                consumer.addVertex(matrix, faces[face][corner * 3], faces[face][corner * 3 + 1],
                        faces[face][corner * 3 + 2]).setColor(r, g, b, a);
            }
        }
    }

    private static void drawOutline(VertexConsumer consumer, Matrix4f matrix, Vec3 camera, BlockPos pos,
                                    Glint glint, long gameTick, float partialTick) {
        float ticksLeft = (glint.endGameTick() - gameTick) - partialTick;
        boolean flashing = ticksLeft <= FLASH_BEFORE_END_TICKS;
        float pulsesPerSecond = flashing ? FLASHES_PER_SECOND : SHIMMERS_PER_SECOND;
        float pulse = 0.5f + 0.5f * Mth.cos(ticksLeft / TICKS_PER_SECOND * pulsesPerSecond * Mth.TWO_PI);
        float brightness = flashing ? BRIGHTEST_ALPHA * pulse : Mth.lerp(pulse, DIMMEST_ALPHA, BRIGHTEST_ALPHA);
        float fadeOut = Mth.clamp(ticksLeft / FADE_OUT_TICKS, 0f, 1f);
        int alpha = Math.round(brightness * fadeOut * 255f);
        if (alpha <= 0) {
            return;
        }
        int rgb = glint.rgbAt(gameTick, partialTick);
        int shownTier = glint.shownTierAt(gameTick);
        float x0 = pos.getX() - OUTLINE_PADDING, y0 = pos.getY() - OUTLINE_PADDING, z0 = pos.getZ() - OUTLINE_PADDING;
        float x1 = pos.getX() + 1f + OUTLINE_PADDING, y1 = pos.getY() + 1f + OUTLINE_PADDING;
        float z1 = pos.getZ() + 1f + OUTLINE_PADDING;
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        ReverieHighlightLines.drawBoxEdgesTheBoxDoesNotHide(consumer, matrix, camera, x0, y0, z0, x1, y1, z1,
                r, g, b, alpha);
        for (int tierFrame = 1; tierFrame < shownTier; tierFrame++) {
            int frameAlpha = Math.round(alpha * Math.max(0f, 1f - tierFrame * TIER_FRAME_ALPHA_LOST_PER_FRAME));
            ReverieHighlightLines.drawInsetFramesOnFacesTheBoxDoesNotHide(consumer, matrix, camera,
                    x0, y0, z0, x1, y1, z1, tierFrame * TIER_FRAME_SPACING, r, g, b, frameAlpha);
        }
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
