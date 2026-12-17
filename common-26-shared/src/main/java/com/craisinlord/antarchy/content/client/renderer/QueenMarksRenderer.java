package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.queen.QueenMarksEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenWaves;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class QueenMarksRenderer extends EntityRenderer<QueenMarksEntity, QueenMarksRenderer.MarksRenderState> {
    private static final Identifier RING = Antarchy.id("textures/entity/queen_cage/ring.png");
    private static final Identifier PUFF = Antarchy.id("textures/entity/queen_cage/puff.png");
    private static final Identifier FIRE = Antarchy.id("textures/entity/queen_cage/fire.png");
    private static final int FIRE_FRAMES = 16;
    private static final int PIECES = 160;
    private static final double OVERSIZE = 1.07D;
    private static final double INNER = 0.72D;
    private static final float RING_LIFT = 0.3F;
    private static final double DIMS_BY = 0.4D;
    private static final int PUFFS = 16;
    private static final int PUFF_FRAMES = 24;
    private static final int PUFF_ROWS = 32;
    private static final double PUFF_SIZE = 0.9D;
    private static final double PUFF_BEHIND = 0.9D;
    private static final int DIMMEST = 9;
    private static final double WALL = QueenCageLayout.PROFILE[0][1] - 0.3D;
    private static final int FLAMES = 34;
    private static final double GROW_TICKS = 10.0D;
    private static final double FADE_TICKS = 12.0D;
    private static final float[] EDGE_X = new float[PIECES + 1];
    private static final float[] EDGE_Z = new float[PIECES + 1];

    static {
        for (int i = 0; i <= PIECES; i++) {
            double angle = Mth.TWO_PI * i / PIECES;
            EDGE_X[i] = (float) Math.sin(angle);
            EDGE_Z[i] = (float) Math.cos(angle);
        }
    }

    public QueenMarksRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public MarksRenderState createRenderState() {
        return new MarksRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenMarksEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(QueenMarksEntity entity, MarksRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.time = BossClock.renderTime(partialTick);
        state.upsideDown = entity.upsideDown();
        state.upright = state.upsideDown ? new Quaternionf(GravityRotationUtil.getCameraRotationQuaternion(entity, partialTick)).invert() : new Quaternionf();
        state.middleX = entity.getX();
        state.middleZ = entity.getZ();
        state.rings = entity.drawn().stream().filter(mark -> mark.shape() == GroundMark.Shape.RING && QueenWaves.rolling(mark, state.time)).toList();
        state.fires = entity.drawn().stream().filter(mark -> mark.shape() != GroundMark.Shape.RING).toList();
    }

    @Override
    public void submit(MarksRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float up = state.upsideDown ? -1.0F : 1.0F;
        poseStack.pushPose();
        poseStack.last().rotate(state.upright);
        if (!state.rings.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(RING), (pose, buffer) -> {
                Pen pen = new Pen(pose.pose(), up, buffer);
                for (GroundMark mark : state.rings) {
                    ring(pen, mark, (float) (mark.x() - state.middleX), (float) (mark.z() - state.middleZ), state.time);
                }
            });
            int light = dimmed(state.lightCoords);
            Quaternionf facing = new Quaternionf(camera.orientation);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(PUFF), (pose, buffer) -> {
                Pen pen = new Pen(pose.pose(), up, buffer);
                for (GroundMark mark : state.rings) {
                    puffs(pen, mark, (float) (mark.x() - state.middleX), (float) (mark.z() - state.middleZ), state.time, light, facing);
                }
            });
        }
        if (!state.fires.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(FIRE), (pose, buffer) -> {
                Pen pen = new Pen(pose.pose(), up, buffer);
                for (GroundMark mark : state.fires) {
                    fire(pen, mark, (float) (mark.x() - state.middleX), (float) (mark.z() - state.middleZ), state.time);
                }
            });
        }
        poseStack.popPose();
    }

    private static void ring(Pen pen, GroundMark mark, float x, float z, double now) {
        double size = QueenWaves.radius(mark, now) * OVERSIZE;
        if (size <= 0.0D) {
            return;
        }
        float shade = (float) strength(mark, now);
        for (int i = 0; i < PIECES; i++) {
            float ax = EDGE_X[i];
            float az = EDGE_Z[i];
            float bx = EDGE_X[i + 1];
            float bz = EDGE_Z[i + 1];
            float outer = (float) size;
            float inner = (float) (size * INNER);
            if (!inside(x + (ax + bx) * 0.5F * outer / OVERSIZE, z + (az + bz) * 0.5F * outer / OVERSIZE)) {
                continue;
            }
            float in = (float) INNER * 0.5F;
            float au = 0.5F + ax * 0.5F;
            float av = 0.5F + az * 0.5F;
            float bu = 0.5F + bx * 0.5F;
            float bv = 0.5F + bz * 0.5F;
            float cu = 0.5F + bx * in;
            float cv = 0.5F + bz * in;
            float du = 0.5F + ax * in;
            float dv = 0.5F + az * in;
            pen.quad(x + ax * outer, RING_LIFT, z + az * outer, au, av, x + bx * outer, RING_LIFT, z + bz * outer, bu, bv,
                    x + bx * inner, RING_LIFT, z + bz * inner, cu, cv, x + ax * inner, RING_LIFT, z + az * inner, du, dv, shade);
            pen.quad(x + ax * inner, RING_LIFT, z + az * inner, du, dv, x + bx * inner, RING_LIFT, z + bz * inner, cu, cv,
                    x + bx * outer, RING_LIFT, z + bz * outer, bu, bv, x + ax * outer, RING_LIFT, z + az * outer, au, av, shade);
        }
    }

    private static void puffs(Pen pen, GroundMark mark, float x, float z, double now, int light, Quaternionf camera) {
        double radius = QueenWaves.radius(mark, now) + (QueenWaves.inward(mark) ? PUFF_BEHIND : -PUFF_BEHIND);
        if (radius <= 0.0D) {
            return;
        }
        float alpha = (float) strength(mark, now);
        int seed = (int) mark.strike();
        Vector3f right = camera.transform(new Vector3f(1.0F, 0.0F, 0.0F));
        Vector3f above = camera.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        for (int i = 0; i < PUFFS; i++) {
            double angle = i * Mth.TWO_PI / PUFFS + Math.floorMod(mark.strike(), 100L);
            double px = x + Math.cos(angle) * radius;
            double pz = z + Math.sin(angle) * radius;
            if (inside(px, pz)) {
                double share = Mth.frac(now * 0.1D + part(seed, i, 0));
                pen.puff(right, above, (float) px, (float) (0.5D + share * 0.5D), (float) pz, (float) PUFF_SIZE,
                        (int) ((0.15D + share * 0.6D) * PUFF_FRAMES), alpha, light);
            }
        }
    }

    private static double strength(GroundMark mark, double now) {
        return 1.0D - Math.clamp(QueenWaves.radius(mark, now) / QueenWaves.REACH, 0.0D, 1.0D) * DIMS_BY;
    }

    private static int dimmed(int light) {
        return LightCoordsUtil.pack(Math.max(DIMMEST, LightCoordsUtil.block(light)), LightCoordsUtil.sky(light));
    }

    private static boolean inside(double x, double z) {
        return QueenCageLayout.hexDistance(x, z) <= WALL;
    }

    private static void fire(Pen pen, GroundMark mark, float x, float z, double now) {
        double grown = Math.min((now - mark.show()) / GROW_TICKS, (mark.strike() - now) / FADE_TICKS);
        if (grown <= 0.0D) {
            return;
        }
        float scale = (float) Mth.smoothstep((float) Math.min(1.0D, grown));
        int seed = (int) (mark.show() ^ (long) (mark.x() * 31.0D + mark.z() * 17.0D));
        double across = (mark.first() - 0.5D) * 2.0D;
        for (int i = 0; i < FLAMES; i++) {
            float fx = x + (float) ((part(seed, i, 0) - 0.5D) * across);
            float fz = z + (float) ((part(seed, i, 1) - 0.5D) * across);
            float height = scale * (1.1F + 0.9F * (float) part(seed, i, 2));
            float half = 0.55F + 0.25F * (float) part(seed, i, 3);
            float angle = (float) (part(seed, i, 4) * Math.PI);
            int frame = Math.floorMod((int) (now * 0.6D) + i * 5, FIRE_FRAMES);
            float top = (float) frame / FIRE_FRAMES;
            float bottom = (float) (frame + 1) / FIRE_FRAMES;
            for (int plane = 0; plane < 2; plane++) {
                float dx = Mth.cos(angle + plane * Mth.HALF_PI) * half;
                float dz = Mth.sin(angle + plane * Mth.HALF_PI) * half;
                pen.quad(fx - dx, 0.0F, fz - dz, 0.0F, bottom, fx + dx, 0.0F, fz + dz, 1.0F, bottom,
                        fx + dx, height, fz + dz, 1.0F, top, fx - dx, height, fz - dz, 0.0F, top, 1.0F);
            }
        }
    }

    private static double part(int seed, int index, int which) {
        int mixed = (seed + index * 7919 + which * 104729) * 0x9E3779B9;
        mixed ^= mixed >>> 15;
        mixed *= 0x85EBCA6B;
        mixed ^= mixed >>> 13;
        return (mixed & 0xFFFF) / 65535.0D;
    }

    private static final class Pen {
        private final Matrix4f pose;
        private final float up;
        private final VertexConsumer buffer;

        private Pen(Matrix4f pose, float up, VertexConsumer buffer) {
            this.pose = pose;
            this.up = up;
            this.buffer = buffer;
        }

        private void quad(float ax, float ay, float az, float au, float av, float bx, float by, float bz, float bu, float bv,
                          float cx, float cy, float cz, float cu, float cv, float dx, float dy, float dz, float du, float dv, float shade) {
            this.corner(ax, ay, az, au, av, shade);
            this.corner(bx, by, bz, bu, bv, shade);
            this.corner(cx, cy, cz, cu, cv, shade);
            this.corner(dx, dy, dz, du, dv, shade);
        }

        private void puff(Vector3f right, Vector3f above, float x, float y, float z, float size, int frame, float alpha, int light) {
            float top = (float) frame / PUFF_ROWS;
            float bottom = (float) (frame + 1) / PUFF_ROWS;
            this.puffCorner(right, above, x, y, z, size, -size, 1.0F, bottom, alpha, light);
            this.puffCorner(right, above, x, y, z, size, size, 1.0F, top, alpha, light);
            this.puffCorner(right, above, x, y, z, -size, size, 0.0F, top, alpha, light);
            this.puffCorner(right, above, x, y, z, -size, -size, 0.0F, bottom, alpha, light);
        }

        private void puffCorner(Vector3f right, Vector3f above, float x, float y, float z, float across, float over, float u, float v, float alpha, int light) {
            this.buffer.addVertex(this.pose, x + right.x * across + above.x * over, y * this.up + right.y * across + above.y * over,
                    z + right.z * across + above.z * over).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
        }

        private void corner(float x, float y, float z, float u, float v, float shade) {
            this.buffer.addVertex(this.pose, x, (y + 0.01F) * this.up, z).setColor(shade, shade, shade, 1.0F).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0.0F, 1.0F, 0.0F);
        }
    }

    public static final class MarksRenderState extends EntityRenderState {
        private List<GroundMark> rings = List.of();
        private List<GroundMark> fires = List.of();
        private Quaternionf upright = new Quaternionf();
        private double middleX;
        private double middleZ;
        private double time;
        private boolean upsideDown;
    }
}
