package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;

final class BroodWombHollowConsumer implements VertexConsumer {
    private static final float CORE_U = 40F / 128F;
    private static final float CORE_V = 41F / 128F;

    private final VertexConsumer target;
    private final float[] x = new float[4];
    private final float[] y = new float[4];
    private final float[] z = new float[4];
    private final float[] u = new float[4];
    private final float[] v = new float[4];
    private final int[] color = new int[4];
    private final int[] overlay = new int[4];
    private final int[] light = new int[4];
    private float nx, ny, nz;
    private int count;

    BroodWombHollowConsumer(VertexConsumer target) {
        this.target = target;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (this.count == 4) {
            this.finish();
        }
        this.x[this.count] = x;
        this.y[this.count] = y;
        this.z[this.count] = z;
        this.color[this.count] = -1;
        this.count++;
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return this.setColor(a << 24 | r << 16 | g << 8 | b);
    }

    @Override
    public VertexConsumer setColor(int color) {
        this.color[this.count - 1] = color;
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        this.u[this.count - 1] = u;
        this.v[this.count - 1] = v;
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        this.overlay[this.count - 1] = u & 0xFFFF | v << 16;
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        this.light[this.count - 1] = u & 0xFFFF | v << 16;
        return this;
    }

    public VertexConsumer setUv3(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        this.nx = x;
        this.ny = y;
        this.nz = z;
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    void finish() {
        if (this.count == 4 && !this.nearWallOfCore()) {
            for (int i = 0; i < 4; i++) {
                this.target.addVertex(this.x[i], this.y[i], this.z[i], this.color[i], this.u[i], this.v[i],
                        this.overlay[i], this.light[i], this.nx, this.ny, this.nz);
            }
        }
        this.count = 0;
    }

    private boolean nearWallOfCore() {
        for (int i = 0; i < 4; i++) {
            if (this.u[i] > CORE_U || this.v[i] > CORE_V) {
                return false;
            }
        }
        return this.x[0] * this.nx + this.y[0] * this.ny + this.z[0] * this.nz < 0.0F;
    }
}
