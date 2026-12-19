package com.craisinlord.antarchy.content.client;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class QueenCageRenderer {
    private static final ResourceLocation SHELL_TEXTURE = Antarchy.id("textures/entity/temporal_bubble/shell.png");
    private static final ResourceLocation FRAME_TEXTURE = Antarchy.id("textures/entity/temporal_bubble/frame.png");
    private static final int SIDES = QueenCageLayout.SIDES;
    private static final int RINGS = QueenCageLayout.PROFILE.length;
    private static final double RENDER_RANGE = 320.0D;
    private static final double OUTLINE_SPARE = 4.0D;
    private static final float TILE = 4.0F;
    private static final float EDGE_WIDTH = 0.25F;
    private static final float EDGE_UV = 0.06F;
    private static final float MARK_RADIUS = 1.5F;
    private static final float STROKE_WIDTH = 0.07F;
    private static final float RING_RADIUS = 1.5F;
    private static final double RING_DROP = 0.2D;
    private static final int RING_SEGMENTS = 24;
    private static final float[] BODY = {0.62F, 0.52F, 0.92F};
    private static final float[] GOLD = {1.0F, 0.79F, 0.24F};
    private static final float[] STRAIN = {0.74F, 0.28F, 1.0F};
    private static final float[][][] UNIT = unitPoints();
    private static final QueenCagePlates.Rune[] RUNES = QueenCagePlates.Rune.values();
    private static final int[] BOTH_SIDES = {1, -1};
    private static final float RUNE_SIZE = 12.0F;
    private static final float DARK_RUNE = 0.08F;
    private static final float[] WHITE = {1.0F, 1.0F, 1.0F};
    private static final float[][][] RUNE_QUADS = runeQuads();
    private static final Vector3f RUNE_POINT = new Vector3f();
    private static final Vector3f[][] POINTS = new Vector3f[RINGS][SIDES];
    private static final Vector3f MIDDLE = new Vector3f();
    private static final Vector3f NORMAL = new Vector3f();
    private static final Vector3f DIRECTION = new Vector3f();
    private static final Vector3f SIDE = new Vector3f();
    private static final Vector3f CENTER = new Vector3f();
    private static final Vector3f[] MARK = new Vector3f[SIDES];

    static {
        for (Vector3f[] ring : POINTS) {
            for (int k = 0; k < SIDES; k++) {
                ring[k] = new Vector3f();
            }
        }
        for (int k = 0; k < SIDES; k++) {
            MARK[k] = new Vector3f();
        }
    }

    private QueenCageRenderer() {
    }

    private record Mark(Vector3f center, Vector3f normal) {
    }

    public static void render(Camera camera, Matrix4f pose) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Vec3 eye = camera.getPosition();
        List<QueenCageLayout> cages = QueenCageClient.cages(minecraft.level);
        if (cages.isEmpty()) {
            return;
        }
        Frustum frustum = new Frustum(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose), RenderSystem.getProjectionMatrix());
        frustum.prepare(eye.x, eye.y, eye.z);
        List<QueenCageLayout> visible = new ArrayList<>();
        for (QueenCageLayout cage : cages) {
            if (Math.max(Math.abs(cage.centerX() - eye.x), Math.abs(cage.centerZ() - eye.z)) <= RENDER_RANGE && frustum.isVisible(outline(cage))) {
                visible.add(cage);
            }
        }
        if (visible.isEmpty()) {
            return;
        }
        Player player = minecraft.player;
        float partialTick = minecraft.getFrameTime();
        QueenCageLayout leaving = QueenCageClient.leaving();
        Mark mark = leaving == null || player == null ? null : mark(leaving, player, eye);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        BufferBuilder bodies = begin();
        for (QueenCageLayout cage : visible) {
            for (int sign : BOTH_SIDES) {
                points(cage, eye, sign);
                body(bodies, pose, cage, eye, sign);
            }
        }
        draw(bodies, SHELL_TEXTURE);

        for (int k = 0; k < SIDES; k++) {
            BufferBuilder runes = begin();
            for (QueenCageLayout cage : visible) {
                float alpha = Mth.lerp(QueenCagePlatesClient.lit(cage, minecraft.level, RUNES[k], partialTick), DARK_RUNE, 1.0F);
                for (int sign : BOTH_SIDES) {
                    rune(runes, pose, cage, eye, sign, RUNE_QUADS[k], alpha);
                }
            }
            draw(runes, QueenCagePlatesClient.texture(RUNES[k]));
        }

        BufferBuilder frames = begin();
        for (QueenCageLayout cage : visible) {
            for (int sign : BOTH_SIDES) {
                points(cage, eye, sign);
                frame(frames, pose);
            }
        }
        if (mark != null) {
            float progress = QueenCageClient.leaveProgress(partialTick);
            leaveMark(frames, pose, mark, progress);
            leaveRing(frames, pose, player, mark, eye, partialTick, progress);
        }
        draw(frames, FRAME_TEXTURE);
        QueenCagePlatesClient.render(visible, minecraft.level, pose, eye, partialTick);

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static AABB outline(QueenCageLayout cage) {
        double wide = QueenCageLayout.CAGE_HALF + OUTLINE_SPARE;
        double tall = QueenCageLayout.CAGE_HEIGHT + OUTLINE_SPARE;
        return new AABB(cage.centerX() - wide, -tall, cage.centerZ() - wide, cage.centerX() + wide, tall, cage.centerZ() + wide);
    }

    private static float[][][] unitPoints() {
        float[][][] points = new float[RINGS][SIDES][3];
        double stretch = 1.0D / Math.cos(Math.PI / SIDES);
        for (int j = 0; j < RINGS; j++) {
            double height = QueenCageLayout.PROFILE[j][0];
            double radius = QueenCageLayout.PROFILE[j][1] * stretch;
            for (int k = 0; k < SIDES; k++) {
                double angle = Math.PI * 2.0D * (k + 0.5D) / SIDES;
                points[j][k][0] = (float) (Math.cos(angle) * radius);
                points[j][k][1] = (float) height;
                points[j][k][2] = (float) (Math.sin(angle) * radius);
            }
        }
        return points;
    }

    private static float[][][] runeQuads() {
        float[][][] quads = new float[SIDES][4][3];
        for (int k = 0; k < SIDES; k++) {
            int next = (k + 1) % SIDES;
            Vector3f a = new Vector3f(UNIT[0][k][0], UNIT[0][k][1], UNIT[0][k][2]);
            Vector3f b = new Vector3f(UNIT[1][k][0], UNIT[1][k][1], UNIT[1][k][2]);
            Vector3f c = new Vector3f(UNIT[1][next][0], UNIT[1][next][1], UNIT[1][next][2]);
            Vector3f d = new Vector3f(UNIT[0][next][0], UNIT[0][next][1], UNIT[0][next][2]);
            Vector3f middle = new Vector3f(a).add(b).add(c).add(d).mul(0.25F);
            Vector3f across = new Vector3f(d).sub(a).normalize();
            Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a)).normalize();
            if (normal.dot(middle) < 0.0F) {
                normal.negate();
            }
            Vector3f up = new Vector3f(normal).cross(across).normalize();
            if (up.dot(new Vector3f(b).sub(a)) < 0.0F) {
                up.negate();
            }
            middle.add(new Vector3f(normal).mul(0.1F));
            float half = RUNE_SIZE * 0.5F;
            float[][] corners = {{-half, half}, {-half, -half}, {half, -half}, {half, half}};
            for (int i = 0; i < 4; i++) {
                Vector3f corner = new Vector3f(middle).add(new Vector3f(across).mul(corners[i][0])).add(new Vector3f(up).mul(corners[i][1]));
                quads[k][i][0] = corner.x;
                quads[k][i][1] = corner.y;
                quads[k][i][2] = corner.z;
            }
        }
        return quads;
    }

    private static void rune(BufferBuilder buffer, Matrix4f pose, QueenCageLayout cage, Vec3 eye, int sign, float[][] quad, float alpha) {
        float cx = (float) (cage.centerX() - eye.x);
        float cy = (float) -eye.y;
        float cz = (float) (cage.centerZ() - eye.z);
        float[][] uv = {{0.0F, 0.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}};
        for (int i = 0; i < 4; i++) {
            RUNE_POINT.set(cx + quad[i][0], cy + sign * quad[i][1], cz + quad[i][2]);
            vertex(buffer, pose, RUNE_POINT, uv[i][0], uv[i][1], WHITE, alpha);
        }
    }

    private static void points(QueenCageLayout cage, Vec3 eye, int sign) {
        float cx = (float) (cage.centerX() - eye.x);
        float cy = (float) -eye.y;
        float cz = (float) (cage.centerZ() - eye.z);
        for (int j = 0; j < RINGS; j++) {
            for (int k = 0; k < SIDES; k++) {
                float[] unit = UNIT[j][k];
                POINTS[j][k].set(cx + unit[0], cy + sign * unit[1], cz + unit[2]);
            }
        }
    }

    private static void body(BufferBuilder buffer, Matrix4f pose, QueenCageLayout cage, Vec3 eye, int sign) {
        Vector3f center = CENTER.set((float) (cage.centerX() - eye.x), (float) -eye.y, (float) (cage.centerZ() - eye.z));
        for (int j = 0; j + 1 < RINGS; j++) {
            for (int k = 0; k < SIDES; k++) {
                int next = (k + 1) % SIDES;
                panel(buffer, pose, center, POINTS[j][k], POINTS[j + 1][k], POINTS[j + 1][next], POINTS[j][next]);
            }
        }
        Vector3f[] top = POINTS[RINGS - 1];
        panel(buffer, pose, center, top[0], top[1], top[2], top[3]);
        panel(buffer, pose, center, top[3], top[4], top[5], top[0]);
    }

    private static void panel(BufferBuilder buffer, Matrix4f pose, Vector3f center, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        Vector3f middle = MIDDLE.set(a).add(b).add(c).add(d).mul(0.25F);
        Vector3f normal = NORMAL.set(b).sub(a).cross(DIRECTION.set(d).sub(a));
        if (normal.dot(SIDE.set(middle).sub(center)) < 0.0F) {
            normal.negate();
        }
        normal.normalize();
        float distance = middle.length();
        float facing = distance > 1.0E-3F ? Math.abs(normal.dot(middle) / distance) : 1.0F;
        float glow = 1.0F - facing;
        float alpha = 0.2F + 0.45F * glow * glow;
        float top = a.distance(d) / TILE;
        float bottom = b.distance(c) / TILE;
        float height = a.distance(b) / TILE;
        vertex(buffer, pose, a, 0.0F, 0.0F, BODY, alpha);
        vertex(buffer, pose, b, 0.0F, height, BODY, alpha);
        vertex(buffer, pose, c, bottom, height, BODY, alpha);
        vertex(buffer, pose, d, top, 0.0F, BODY, alpha);
    }

    private static void frame(BufferBuilder buffer, Matrix4f pose) {
        for (int j = 0; j < RINGS; j++) {
            for (int k = 0; k < SIDES; k++) {
                edge(buffer, pose, POINTS[j][k], POINTS[j][(k + 1) % SIDES], EDGE_WIDTH, GOLD, 0.9F);
            }
        }
        for (int j = 0; j + 1 < RINGS; j++) {
            for (int k = 0; k < SIDES; k++) {
                edge(buffer, pose, POINTS[j][k], POINTS[j + 1][k], EDGE_WIDTH, GOLD, 0.75F);
            }
        }
    }

    @Nullable
    private static Mark mark(QueenCageLayout cage, Player player, Vec3 eye) {
        double dx = player.getX() - cage.centerX();
        double dz = player.getZ() - cage.centerZ();
        double y = player.getY() + 1.0D;
        double h = QueenCageLayout.height(y);
        int side = QueenCageLayout.side(dx, dz);
        double angle = Math.PI * 2.0D * side / SIDES;
        double nx = Math.cos(angle);
        double nz = Math.sin(angle);
        double push = QueenCageLayout.radiusAt(Math.min(h, QueenCageLayout.CAGE_HEIGHT)) - 0.1D - (dx * nx + dz * nz);
        return new Mark(new Vector3f((float) (player.getX() + nx * push - eye.x), (float) (y - eye.y),
                (float) (player.getZ() + nz * push - eye.z)), new Vector3f((float) nx, 0.0F, (float) nz));
    }

    private static void leaveMark(BufferBuilder buffer, Matrix4f pose, Mark mark, float progress) {
        Vector3f tangent = new Vector3f(-mark.normal().z, 0.0F, mark.normal().x);
        for (int k = 0; k < SIDES; k++) {
            double angle = Math.PI * 0.5D - Math.PI * 2.0D * k / SIDES;
            MARK[k].set(mark.center())
                    .add(new Vector3f(tangent).mul((float) Math.cos(angle) * MARK_RADIUS))
                    .add(0.0F, (float) Math.sin(angle) * MARK_RADIUS, 0.0F);
        }
        for (int k = 0; k < SIDES; k++) {
            stroke(buffer, pose, MARK[k], MARK[(k + 1) % SIDES], progress * SIDES - k);
        }
    }

    private static void leaveRing(BufferBuilder buffer, Matrix4f pose, Player player, Mark mark, Vec3 eye, float partialTick, float progress) {
        Vec3 at = player.getPosition(partialTick).subtract(eye);
        double middle = player.getBoundingBox().getCenter().y - player.getY();
        double up = GravityApi.getGravityDirection(player) == GravityDirection.UP ? -1.0D : 1.0D;
        float y = (float) (at.y + middle - up * RING_DROP);
        double start = Math.atan2(mark.normal().z, mark.normal().x);
        Vector3f from = new Vector3f();
        Vector3f to = new Vector3f();
        for (int k = 0; k < RING_SEGMENTS; k++) {
            ringPoint(from, at, y, start + Math.PI * 2.0D * k / RING_SEGMENTS);
            ringPoint(to, at, y, start + Math.PI * 2.0D * (k + 1) / RING_SEGMENTS);
            stroke(buffer, pose, from, to, progress * RING_SEGMENTS - k);
        }
    }

    private static void ringPoint(Vector3f point, Vec3 at, float y, double angle) {
        point.set((float) (at.x + Math.cos(angle) * RING_RADIUS), y, (float) (at.z + Math.sin(angle) * RING_RADIUS));
    }

    private static void stroke(BufferBuilder buffer, Matrix4f pose, Vector3f from, Vector3f to, float filled) {
        edge(buffer, pose, from, to, STROKE_WIDTH, STRAIN, 0.35F);
        if (filled > 0.0F) {
            Vector3f end = new Vector3f(from).lerp(to, Math.min(1.0F, filled));
            edge(buffer, pose, from, end, STROKE_WIDTH * 1.6F, GOLD, 1.0F);
        }
    }

    private static BufferBuilder begin() {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        return buffer;
    }

    private static void draw(BufferBuilder buffer, ResourceLocation texture) {
        BufferBuilder.RenderedBuffer mesh = buffer.end();
        if (mesh.isEmpty()) {
            mesh.release();
            return;
        }
        RenderSystem.setShaderTexture(0, texture);
        BufferUploader.drawWithShader(mesh);
    }

    private static void edge(BufferBuilder buffer, Matrix4f pose, Vector3f from, Vector3f to, float width, float[] color, float alpha) {
        Vector3f middle = MIDDLE.set(from).add(to).mul(0.5F);
        Vector3f side = DIRECTION.set(to).sub(from).cross(middle, SIDE);
        if (side.lengthSquared() < 1.0E-6F) {
            return;
        }
        side.normalize(width * 0.5F);
        buffer.vertex(pose, from.x + side.x, from.y + side.y, from.z + side.z).uv(0.0F, 0.0F).color(color[0], color[1], color[2], alpha).endVertex();
        buffer.vertex(pose, from.x - side.x, from.y - side.y, from.z - side.z).uv(EDGE_UV, 0.0F).color(color[0], color[1], color[2], alpha).endVertex();
        buffer.vertex(pose, to.x - side.x, to.y - side.y, to.z - side.z).uv(EDGE_UV, EDGE_UV).color(color[0], color[1], color[2], alpha).endVertex();
        buffer.vertex(pose, to.x + side.x, to.y + side.y, to.z + side.z).uv(0.0F, EDGE_UV).color(color[0], color[1], color[2], alpha).endVertex();
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose, Vector3f at, float u, float v, float[] color, float alpha) {
        buffer.vertex(pose, at.x, at.y, at.z).uv(u, v).color(color[0], color[1], color[2], alpha).endVertex();
    }
}
