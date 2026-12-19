package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

// has to draw with the particles or the water covers it
public final class KrakenMarkSheets {
    private static final Identifier WHITE = Identifier.withDefaultNamespace("flash");

    private KrakenMarkSheets() {
    }

    public static void render(PoseStack poseStack, SubmitNodeCollector collector, Vec3 eye, float partialTick) {
        Marks marks = new Marks(poseStack.last().copy());
        KrakenMarkRenderer.render(marks::add, eye, partialTick);
        if (marks.any()) {
            collector.submitQuadParticleGroup(marks);
        }
    }

    private static final class Marks extends QuadParticleRenderState {
        private static final int FULL_BRIGHT = 0xF000F0;
        private static final int VALUES = 5;

        private final PoseStack.Pose pose;
        private final FloatArrayList strips = new FloatArrayList();
        private final IntArrayList colours = new IntArrayList();

        private Marks(PoseStack.Pose pose) {
            this.pose = pose;
        }

        private void add(float x0, float x1, float y, float z, float depth, int colour) {
            this.strips.add(x0);
            this.strips.add(x1);
            this.strips.add(y);
            this.strips.add(z);
            this.strips.add(depth);
            this.colours.add(colour);
        }

        private boolean any() {
            return !this.colours.isEmpty();
        }

        @Override
        public boolean isEmpty() {
            return !this.any();
        }

        @Override
        public Set<SingleQuadParticle.Layer> layers() {
            return Set.of(SingleQuadParticle.Layer.TRANSLUCENT);
        }

        @Override
        public void buildLayer(SingleQuadParticle.Layer layer, VertexConsumer buffer) {
            TextureAtlasSprite white = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(WHITE);
            float u = (white.getU0() + white.getU1()) * 0.5F;
            float v = (white.getV0() + white.getV1()) * 0.5F;
            for (int i = 0; i < this.colours.size(); i++) {
                float west = this.strips.getFloat(i * VALUES);
                float east = this.strips.getFloat(i * VALUES + 1);
                float y = this.strips.getFloat(i * VALUES + 2);
                float north = this.strips.getFloat(i * VALUES + 3);
                float south = north + this.strips.getFloat(i * VALUES + 4);
                int colour = this.colours.getInt(i);
                boolean above = y > 0.0F;
                float x0 = above ? east : west;
                float x1 = above ? west : east;
                this.corner(buffer, x0, y, north, u, v, colour);
                this.corner(buffer, x0, y, south, u, v, colour);
                this.corner(buffer, x1, y, south, u, v, colour);
                this.corner(buffer, x1, y, north, u, v, colour);
            }
        }

        private void corner(VertexConsumer buffer, float x, float y, float z, float u, float v, int colour) {
            buffer.addVertex(this.pose, x, y, z).setUv(u, v).setColor(colour).setLight(FULL_BRIGHT);
        }
    }
}
