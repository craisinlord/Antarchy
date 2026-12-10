package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BroodWombFillConsumer implements VertexConsumer {
    private final VertexConsumer target;
    private final Matrix4f inverseBlock;
    private final float height;
    private final int overlay;
    private final int color;
    private final int light;
    private final float depthOffset;
    private int quadColor;
    private final float[] wholeFace = new float[20];
    private int wholeFaceVertices;
    private final List<BroodWombFillClipper.Vertex> quad = new ArrayList<>(4);
    private final Vector3f scratchPosition = new Vector3f();
    private boolean pending;
    private float x, y, z, u, v, nx, ny, nz;

    public BroodWombFillConsumer(VertexConsumer target, Matrix4f inverseBlock, float height, int overlay) {
        this(target, inverseBlock, height, overlay, -1);
    }

    public BroodWombFillConsumer(VertexConsumer target, Matrix4f inverseBlock, float height, int overlay, int color) {
        this(target, inverseBlock, height, overlay, color, 0xF000F0, 0.0005F);
    }

    public BroodWombFillConsumer(VertexConsumer target, Matrix4f inverseBlock, float height, int overlay,
            int color, int light, float depthOffset) {
        this.color = color;
        this.light = light;
        this.depthOffset = depthOffset;
        this.target = target;
        this.inverseBlock = inverseBlock;
        this.height = height;
        this.overlay = overlay;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        finishVertex();
        this.x = x;
        this.y = y;
        this.z = z;
        this.pending = true;
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
    @Override
    public VertexConsumer setColor(int color) { return this; }
    @Override
    public VertexConsumer setUv(float u, float v) { this.u = u; this.v = v; return this; }
    @Override
    public VertexConsumer setUv1(int u, int v) { return this; }
    @Override
    public VertexConsumer setUv2(int u, int v) { return this; }
    public VertexConsumer setUv3(float u, float v) { return this; }
    @Override
    public VertexConsumer setNormal(float x, float y, float z) { nx = x; ny = y; nz = z; return this; }
    @Override
    public VertexConsumer setLineWidth(float width) { return this; }

    public void finish() {
        finishVertex();
        if (!quad.isEmpty() || wholeFaceVertices != 0) {
            throw new IllegalStateException("Incomplete Womb fill quad");
        }
    }

    private void finishVertex() {
        if (!pending) { return; }
        if (height == Float.POSITIVE_INFINITY) {
            int index = wholeFaceVertices * 5;
            wholeFace[index] = x;
            wholeFace[index + 1] = y;
            wholeFace[index + 2] = z;
            wholeFace[index + 3] = u;
            wholeFace[index + 4] = v;
            pending = false;
            if (++wholeFaceVertices == 4) {
                float centerU = (wholeFace[3] + wholeFace[8] + wholeFace[13] + wholeFace[18]) / 4;
                float centerV = (wholeFace[4] + wholeFace[9] + wholeFace[14] + wholeFace[19]) / 4;
                int tint = BroodWombTint.membrane(centerU, centerV, color);
                for (int i = 0; i < 20; i += 5) {
                    target.addVertex(wholeFace[i], wholeFace[i + 1], wholeFace[i + 2], tint,
                            wholeFace[i + 3], wholeFace[i + 4], overlay, light, nx, ny, nz);
                }
                wholeFaceVertices = 0;
            }
            return;
        }
        float blockY = inverseBlock.transformPosition(scratchPosition.set(x, y, z)).y;
        quad.add(new BroodWombFillClipper.Vertex(x, y, z, u, v, blockY));
        pending = false;
        if (quad.size() != 4) { return; }
        float centerU = 0;
        float centerV = 0;
        for (var vertex : quad) {
            centerU += vertex.u();
            centerV += vertex.v();
        }
        if (!BroodWombTint.isMembrane(centerU / 4, centerV / 4)) {
            quad.clear();
            return;
        }
        quadColor = color;
        var clipped = BroodWombFillClipper.below(quad, height);
        if (clipped.size() == 4) {
            clipped.forEach(this::emit);
            quad.clear();
            return;
        }
        for (int i = 1; i + 1 < clipped.size(); i++) {
            emit(clipped.getFirst());
            emit(clipped.get(i));
            emit(clipped.get(i + 1));
            emit(clipped.get(i + 1));
        }
        quad.clear();
    }

    private void emit(BroodWombFillClipper.Vertex vertex) {
        target.addVertex(vertex.x() + nx * depthOffset, vertex.y() + ny * depthOffset, vertex.z() + nz * depthOffset,
                quadColor, vertex.u(), vertex.v(), overlay, light, nx, ny, nz);
    }
}
