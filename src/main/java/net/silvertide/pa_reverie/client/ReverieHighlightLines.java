package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ReverieHighlightLines {
    static final int SURVEY_RGB = 0xA855FF;

    private ReverieHighlightLines() {}

    public static void drawBoxEdgesTheBoxDoesNotHide(VertexConsumer consumer, Matrix4f matrix, Vec3 camera,
                                                     float x0, float y0, float z0,
                                                     float x1, float y1, float z1,
                                                     int r, int g, int b, int a) {
        boolean seesWest = camera.x < x0;
        boolean seesEast = camera.x > x1;
        boolean seesBottom = camera.y < y0;
        boolean seesTop = camera.y > y1;
        boolean seesNorth = camera.z < z0;
        boolean seesSouth = camera.z > z1;
        if (seesBottom || seesNorth) edgeAlongX(consumer, matrix, x0, x1, y0, z0, r, g, b, a);
        if (seesBottom || seesSouth) edgeAlongX(consumer, matrix, x0, x1, y0, z1, r, g, b, a);
        if (seesTop || seesNorth) edgeAlongX(consumer, matrix, x0, x1, y1, z0, r, g, b, a);
        if (seesTop || seesSouth) edgeAlongX(consumer, matrix, x0, x1, y1, z1, r, g, b, a);
        if (seesWest || seesNorth) edgeAlongY(consumer, matrix, x0, y0, y1, z0, r, g, b, a);
        if (seesWest || seesSouth) edgeAlongY(consumer, matrix, x0, y0, y1, z1, r, g, b, a);
        if (seesEast || seesNorth) edgeAlongY(consumer, matrix, x1, y0, y1, z0, r, g, b, a);
        if (seesEast || seesSouth) edgeAlongY(consumer, matrix, x1, y0, y1, z1, r, g, b, a);
        if (seesWest || seesBottom) edgeAlongZ(consumer, matrix, x0, y0, z0, z1, r, g, b, a);
        if (seesWest || seesTop) edgeAlongZ(consumer, matrix, x0, y1, z0, z1, r, g, b, a);
        if (seesEast || seesBottom) edgeAlongZ(consumer, matrix, x1, y0, z0, z1, r, g, b, a);
        if (seesEast || seesTop) edgeAlongZ(consumer, matrix, x1, y1, z0, z1, r, g, b, a);
    }

    public static void drawInsetFramesOnFacesTheBoxDoesNotHide(VertexConsumer consumer, Matrix4f matrix,
                                                               Vec3 camera, float x0, float y0, float z0,
                                                               float x1, float y1, float z1, float inset,
                                                               int r, int g, int b, int a) {
        float innerX0 = x0 + inset, innerX1 = x1 - inset;
        float innerY0 = y0 + inset, innerY1 = y1 - inset;
        float innerZ0 = z0 + inset, innerZ1 = z1 - inset;
        if (camera.x < x0) frameOnFaceAcrossX(consumer, matrix, x0, innerY0, innerY1, innerZ0, innerZ1, r, g, b, a);
        if (camera.x > x1) frameOnFaceAcrossX(consumer, matrix, x1, innerY0, innerY1, innerZ0, innerZ1, r, g, b, a);
        if (camera.y < y0) frameOnFaceAcrossY(consumer, matrix, y0, innerX0, innerX1, innerZ0, innerZ1, r, g, b, a);
        if (camera.y > y1) frameOnFaceAcrossY(consumer, matrix, y1, innerX0, innerX1, innerZ0, innerZ1, r, g, b, a);
        if (camera.z < z0) frameOnFaceAcrossZ(consumer, matrix, z0, innerX0, innerX1, innerY0, innerY1, r, g, b, a);
        if (camera.z > z1) frameOnFaceAcrossZ(consumer, matrix, z1, innerX0, innerX1, innerY0, innerY1, r, g, b, a);
    }

    private static void frameOnFaceAcrossX(VertexConsumer consumer, Matrix4f matrix, float x,
                                           float y0, float y1, float z0, float z1, int r, int g, int b, int a) {
        edgeAlongY(consumer, matrix, x, y0, y1, z0, r, g, b, a);
        edgeAlongY(consumer, matrix, x, y0, y1, z1, r, g, b, a);
        edgeAlongZ(consumer, matrix, x, y0, z0, z1, r, g, b, a);
        edgeAlongZ(consumer, matrix, x, y1, z0, z1, r, g, b, a);
    }

    private static void frameOnFaceAcrossY(VertexConsumer consumer, Matrix4f matrix, float y,
                                           float x0, float x1, float z0, float z1, int r, int g, int b, int a) {
        edgeAlongX(consumer, matrix, x0, x1, y, z0, r, g, b, a);
        edgeAlongX(consumer, matrix, x0, x1, y, z1, r, g, b, a);
        edgeAlongZ(consumer, matrix, x0, y, z0, z1, r, g, b, a);
        edgeAlongZ(consumer, matrix, x1, y, z0, z1, r, g, b, a);
    }

    private static void frameOnFaceAcrossZ(VertexConsumer consumer, Matrix4f matrix, float z,
                                           float x0, float x1, float y0, float y1, int r, int g, int b, int a) {
        edgeAlongX(consumer, matrix, x0, x1, y0, z, r, g, b, a);
        edgeAlongX(consumer, matrix, x0, x1, y1, z, r, g, b, a);
        edgeAlongY(consumer, matrix, x0, y0, y1, z, r, g, b, a);
        edgeAlongY(consumer, matrix, x1, y0, y1, z, r, g, b, a);
    }

    public static void drawEdge(VertexConsumer consumer, Matrix4f matrix, Direction.Axis axis,
                                float x, float y, float z, float length, int r, int g, int b, int a) {
        switch (axis) {
            case X -> edgeAlongX(consumer, matrix, x, x + length, y, z, r, g, b, a);
            case Y -> edgeAlongY(consumer, matrix, x, y, y + length, z, r, g, b, a);
            case Z -> edgeAlongZ(consumer, matrix, x, y, z, z + length, r, g, b, a);
        }
    }

    private static void edgeAlongX(VertexConsumer consumer, Matrix4f matrix,
                                   float x0, float x1, float y, float z,
                                   int r, int g, int b, int a) {
        consumer.addVertex(matrix, x0, y, z).setColor(r, g, b, a).setNormal(1f, 0f, 0f);
        consumer.addVertex(matrix, x1, y, z).setColor(r, g, b, a).setNormal(1f, 0f, 0f);
    }

    private static void edgeAlongY(VertexConsumer consumer, Matrix4f matrix,
                                   float x, float y0, float y1, float z,
                                   int r, int g, int b, int a) {
        consumer.addVertex(matrix, x, y0, z).setColor(r, g, b, a).setNormal(0f, 1f, 0f);
        consumer.addVertex(matrix, x, y1, z).setColor(r, g, b, a).setNormal(0f, 1f, 0f);
    }

    private static void edgeAlongZ(VertexConsumer consumer, Matrix4f matrix,
                                   float x, float y, float z0, float z1,
                                   int r, int g, int b, int a) {
        consumer.addVertex(matrix, x, y, z0).setColor(r, g, b, a).setNormal(0f, 0f, 1f);
        consumer.addVertex(matrix, x, y, z1).setColor(r, g, b, a).setNormal(0f, 0f, 1f);
    }
}
