package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

import java.util.OptionalDouble;

public abstract class ReverieHighlightRenderType extends RenderType {

    private static final int LINES_BUFFER_SIZE = 1536;
    private static final int FLASH_BUFFER_SIZE = 1536;
    private static final double LINE_WIDTH = 3.0;

    private static final LayeringStateShard DEPTH_TEST_OFF_WHILE_DRAWING = new LayeringStateShard(
            "reverie_depth_test_off", RenderSystem::disableDepthTest, RenderSystem::enableDepthTest);

    private static final RenderType LINES_THROUGH_WALLS = create(
            "reverie_highlight_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            LINES_BUFFER_SIZE,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(LINE_WIDTH)))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setLayeringState(DEPTH_TEST_OFF_WHILE_DRAWING)
                    .createCompositeState(false)
    );

    private static final RenderType LINES_HIDDEN_BY_WALLS = create(
            "reverie_highlight_lines_hidden_by_walls",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            LINES_BUFFER_SIZE,
            false,
            false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(LINE_WIDTH)))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );

    private static final RenderType FLASH = create(
            "reverie_highlight_flash",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            FLASH_BUFFER_SIZE,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );

    private static final RenderType FLASH_THROUGH_WALLS = create(
            "reverie_highlight_flash_through_walls",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            FLASH_BUFFER_SIZE,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setLayeringState(DEPTH_TEST_OFF_WHILE_DRAWING)
                    .createCompositeState(false)
    );

    private ReverieHighlightRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
            boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType linesThroughWalls() {
        return LINES_THROUGH_WALLS;
    }

    public static RenderType linesHiddenByWalls() {
        return LINES_HIDDEN_BY_WALLS;
    }

    public static RenderType flash() {
        return FLASH;
    }

    public static RenderType flashThroughWalls() {
        return FLASH_THROUGH_WALLS;
    }
}
