package com.craisinlord.antarchy.content.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;

final class VfxRenderState implements ParticleGroupRenderState {
    private final Map<VfxRenderType.Layer, Mesh> meshes = new EnumMap<>(VfxRenderType.Layer.class);

    VfxRenderState() {
        for (VfxRenderType.Layer layer : VfxRenderType.Layer.values()) {
            this.meshes.put(layer, new Mesh());
        }
    }

    Mesh mesh(VfxRenderType.Layer layer) {
        return this.meshes.get(layer);
    }

    void restart() {
        this.meshes.values().forEach(mesh -> mesh.size = 0);
    }

    @Override
    public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
        PoseStack poseStack = new PoseStack();
        this.meshes.forEach((layer, mesh) -> {
            if (mesh.size > 0) {
                collector.order(layer.ordinal()).submitCustomGeometry(poseStack, VfxRenderTypes.of(layer), mesh::draw);
            }
        });
    }

    static final class Mesh {
        private float[] points = new float[1280];
        private int[] shades = new int[512];
        private int size;

        void vertex(float x, float y, float z, float u, float v, int color, int light) {
            int at = this.size * 5;
            if (at == this.points.length) {
                this.points = Arrays.copyOf(this.points, this.points.length * 2);
                this.shades = Arrays.copyOf(this.shades, this.shades.length * 2);
            }
            this.points[at] = x;
            this.points[at + 1] = y;
            this.points[at + 2] = z;
            this.points[at + 3] = u;
            this.points[at + 4] = v;
            this.shades[this.size * 2] = color;
            this.shades[this.size * 2 + 1] = light;
            this.size++;
        }

        private void draw(PoseStack.Pose pose, VertexConsumer consumer) {
            for (int i = 0; i < this.size; i++) {
                int at = i * 5;
                consumer.addVertex(pose, this.points[at], this.points[at + 1], this.points[at + 2])
                        .setUv(this.points[at + 3], this.points[at + 4])
                        .setColor(this.shades[i * 2])
                        .setLight(this.shades[i * 2 + 1]);
            }
        }
    }
}
