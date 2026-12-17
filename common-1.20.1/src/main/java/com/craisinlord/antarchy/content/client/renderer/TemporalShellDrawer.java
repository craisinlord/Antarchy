package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class TemporalShellDrawer {
    public static final float EDGE_WIDTH = 0.125F;
    private static final ResourceLocation SHELL_TEXTURE = texture("shell");
    private static final ResourceLocation FRAME_TEXTURE = texture("frame");
    private static final ResourceLocation CORE_TEXTURE = texture("core");
    private static final int SIDES = 9;
    private static final int BANDS = 6;
    private static final int GLOW_STEPS = 4;
    private static final float EDGE_UV = 0.06F;
    private static final Vector3f[] CUBE_NORMALS = {
            new Vector3f(0, 1, 0), new Vector3f(0, -1, 0), new Vector3f(1, 0, 0),
            new Vector3f(-1, 0, 0), new Vector3f(0, 0, 1), new Vector3f(0, 0, -1)
    };
    private static final Vector3f[][] UNIT_SHELL = unitShell();
    private static final Vector3f X_AXIS = new Vector3f(1.0F, 0.0F, 0.0F);
    private static final Vector3f Y_AXIS = new Vector3f(0.0F, 1.0F, 0.0F);
    private static final List<Vector3f[][]> POINT_POOL = new ArrayList<>();
    private static final Map<Integer, Shell> QUEUED = new LinkedHashMap<>();
    private static final Quaternionf ROTATION = new Quaternionf();
    private static final Quaternionf ORBIT_TILT = new Quaternionf();
    private static final Vector3f TILT_AXIS = new Vector3f();
    private static final Vector3f FRAME_CENTER = new Vector3f();
    private static final Vector3f SHARD_CENTER = new Vector3f();
    private static final Vector3f OFFSET = new Vector3f();
    private static final Vector3f MIDDLE = new Vector3f();
    private static final Vector3f DIRECTION = new Vector3f();
    private static final Vector3f SIDE = new Vector3f();
    private static final Vector3f NORMAL = new Vector3f();
    private static final Vector3f TANGENT = new Vector3f();
    private static final Vector3f BITANGENT = new Vector3f();
    private static final Vector3f FACE_CENTER = new Vector3f();
    private static final Vector3f U = new Vector3f();
    private static final Vector3f V = new Vector3f();
    private static final float[] FACE_COLOR = new float[3];

    public record Style(float[] body, float[] edge, float[] core, float spin, float tumble, float pulse) {
    }

    public record Shell(Style style, Vec3 center, float radius, float alpha, float seed, float squash, double time,
                        float edgeWidth, boolean inner, @Nullable float[] coreColor, float coreScale) {
        public Shell(Style style, Vec3 center, float radius, float alpha, float seed, float squash, double time) {
            this(style, center, radius, alpha, seed, squash, time, EDGE_WIDTH, true, null, 1.0F);
        }
    }

    private record Shape(Shell shell, Vector3f center, Vector3f axis, Vector3f[][] points) {
        Style style() {
            return this.shell.style();
        }

        float alpha() {
            return this.shell.alpha();
        }

        float seed() {
            return this.shell.seed();
        }
    }

    private TemporalShellDrawer() {
    }

    private static ResourceLocation texture(String name) {
        return Antarchy.id("textures/entity/temporal_bubble/" + name + ".png");
    }

    public static void queue(int id, Shell shell) {
        QUEUED.put(id, shell);
    }

    static void render(List<Shell> shells, Camera camera, Matrix4f frustumMatrix, Matrix4f projectionMatrix) {
        if (shells.isEmpty() && QUEUED.isEmpty()) {
            return;
        }
        List<Shell> all = new ArrayList<>(shells);
        all.addAll(QUEUED.values());
        QUEUED.clear();
        Vec3 cameraPos = camera.getPosition();
        Frustum frustum = new Frustum(frustumMatrix, projectionMatrix);
        frustum.prepare(cameraPos.x, cameraPos.y, cameraPos.z);

        List<Shape> shapes = new ArrayList<>();
        for (Shell shell : all) {
            Vec3 center = shell.center();
            double extent = shell.radius() * 1.2D + 0.5D;
            if (shell.alpha() <= 0.01F || !frustum.isVisible(new AABB(center.x - extent, center.y - extent, center.z - extent,
                    center.x + extent, center.y + extent, center.z + extent))) {
                continue;
            }
            float seed = shell.seed();
            Shape shape = new Shape(shell,
                    new Vector3f((float) (center.x - cameraPos.x), (float) (center.y - cameraPos.y), (float) (center.z - cameraPos.z)),
                    new Vector3f(Mth.sin(seed), 1.6F, Mth.cos(seed)).normalize(), pooledPoints(shapes.size()));
            shellPoints(shape);
            shapes.add(shape);
        }
        if (shapes.isEmpty()) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projectionMatrix, VertexSorting.DISTANCE_TO_ORIGIN);
        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.last().pose().set(frustumMatrix);
        RenderSystem.applyModelViewMatrix();

        BufferBuilder bodies = begin();
        for (Shape shape : shapes) {
            drawShell(bodies, shape);
        }
        draw(bodies, SHELL_TEXTURE);

        BufferBuilder frames = begin();
        for (Shape shape : shapes) {
            drawShellEdges(frames, shape);
            if (shape.shell().inner()) {
                drawFrames(frames, shape);
            }
        }
        draw(frames, FRAME_TEXTURE);

        BufferBuilder cores = begin();
        for (Shape shape : shapes) {
            if (shape.shell().inner()) {
                drawCore(cores, shape);
            }
        }
        draw(cores, CORE_TEXTURE);

        modelViewStack.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static Vector3f[][] unitShell() {
        Vector3f[][] points = new Vector3f[BANDS + 1][SIDES];
        for (int i = 0; i <= BANDS; i++) {
            float theta = Mth.PI * i / BANDS;
            for (int j = 0; j < SIDES; j++) {
                float phi = Mth.TWO_PI * (j + (i % 2) * 0.5F) / SIDES;
                points[i][j] = new Vector3f(Mth.sin(theta) * Mth.cos(phi), Mth.cos(theta), Mth.sin(theta) * Mth.sin(phi));
            }
        }
        return points;
    }

    private static Vector3f[][] pooledPoints(int index) {
        while (POINT_POOL.size() <= index) {
            Vector3f[][] points = new Vector3f[BANDS + 1][SIDES];
            for (Vector3f[] band : points) {
                for (int j = 0; j < SIDES; j++) {
                    band[j] = new Vector3f();
                }
            }
            POINT_POOL.add(points);
        }
        return POINT_POOL.get(index);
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

    private static void shellPoints(Shape shape) {
        Quaternionf spin = ROTATION.rotationAxis((float) (shape.shell().time() * shape.style().spin()) + shape.seed(), shape.axis());
        float radius = shape.shell().radius();
        float squash = shape.shell().squash();
        float spread = radius * (1.0F + squash * 0.5F);
        float height = radius * (1.0F - squash);
        Vector3f[][] points = shape.points();
        for (int i = 0; i <= BANDS; i++) {
            for (int j = 0; j < SIDES; j++) {
                spin.transform(UNIT_SHELL[i][j], points[i][j]).mul(spread, height, spread).add(shape.center());
            }
        }
    }

    private static void drawShell(BufferBuilder buffer, Shape shape) {
        Vector3f[][] points = shape.points();
        float[] color = shape.style().body();
        for (int i = 0; i < BANDS; i++) {
            for (int j = 0; j < SIDES; j++) {
                int next = (j + 1) % SIDES;
                Vector3f a = points[i][j];
                Vector3f b = points[i + 1][j];
                Vector3f c = points[i + 1][next];
                Vector3f d = points[i][next];
                Vector3f middle = MIDDLE.set(a).add(b).add(c).add(d).mul(0.25F);
                Vector3f normal = NORMAL.set(middle).sub(shape.center()).normalize();
                float middleLengthSqr = middle.lengthSquared();
                float facing = middleLengthSqr > 1.0E-4F ? Math.abs(normal.dot(middle) / Mth.sqrt(middleLengthSqr)) : 1.0F;
                float step = Math.round((1.0F - facing) * GLOW_STEPS) / (float) GLOW_STEPS;
                float alpha = shape.alpha() * (0.12F + 0.78F * step * step);
                float top = a.distance(d);
                float bottom = b.distance(c);
                float height = a.distance(b);
                vertex(buffer, a.x, a.y, a.z, 0.0F, 0.0F, color, alpha);
                vertex(buffer, b.x, b.y, b.z, 0.0F, height, color, alpha);
                vertex(buffer, c.x, c.y, c.z, bottom, height, color, alpha);
                vertex(buffer, d.x, d.y, d.z, top, 0.0F, color, alpha);
            }
        }
    }

    private static void drawShellEdges(BufferBuilder buffer, Shape shape) {
        Vector3f[][] points = shape.points();
        float[] color = shape.style().edge();
        float alpha = shape.alpha();
        float width = shape.shell().edgeWidth();
        for (int i = 1; i < BANDS; i++) {
            for (int j = 0; j < SIDES; j++) {
                edge(buffer, points[i][j], points[i][(j + 1) % SIDES], width, color, alpha);
            }
        }
        for (int i = 0; i < BANDS; i++) {
            for (int j = 0; j < SIDES; j++) {
                edge(buffer, points[i][j], points[i + 1][j], width, color, alpha * 0.7F);
            }
        }
    }

    private static void drawFrames(BufferBuilder buffer, Shape shape) {
        Style style = shape.style();
        float t = (float) shape.shell().time();
        float tumble = style.tumble();
        float bob = 0.15F * Mth.sin(t * 0.05F + shape.seed());
        Vector3f center = FRAME_CENTER.set(shape.center()).add(0.0F, bob, 0.0F);
        cube(buffer, center, 0.85F, ROTATION.rotationXYZ(t * 0.031F * tumble + shape.seed(), t * 0.047F * tumble, t * 0.023F * tumble),
                style.edge(), shape.alpha() * 0.95F, false);
        cube(buffer, center, 0.6F, ROTATION.rotationXYZ(-t * 0.043F * tumble, t * 0.029F * tumble + shape.seed(), -t * 0.053F * tumble),
                style.edge(), shape.alpha() * 0.85F, false);

        Quaternionf orbitTilt = ORBIT_TILT.rotationAxis(0.5F, TILT_AXIS.set(shape.axis().z, 0.0F, -shape.axis().x).normalize());
        float orbit = t * 0.02F * tumble * 3.0F + shape.seed();
        for (int k = 0; k < SIDES; k++) {
            float angle = orbit + Mth.TWO_PI * k / SIDES;
            orbitTilt.transform(Mth.cos(angle) * 1.6F, 0.0F, Mth.sin(angle) * 1.6F, OFFSET);
            cube(buffer, SHARD_CENTER.set(center).add(OFFSET), 0.14F, ROTATION.rotationXYZ(angle * 2.0F, t * 0.07F * tumble, angle),
                    style.edge(), shape.alpha() * 0.9F, true);
        }
    }

    private static void drawCore(BufferBuilder buffer, Shape shape) {
        Style style = shape.style();
        Shell shell = shape.shell();
        float t = (float) shell.time();
        float pulse = 1.0F + 0.12F * Mth.sin(t * style.pulse() * 2.0F + shape.seed());
        Quaternionf spin = ROTATION.rotationXYZ(0.6F, t * 0.04F * style.tumble() + shape.seed(), 0.6F);
        float bob = 0.15F * Mth.sin(t * 0.05F + shape.seed());
        float[] color = shell.coreColor() == null ? style.core() : shell.coreColor();
        cube(buffer, FRAME_CENTER.set(shape.center()).add(0.0F, bob, 0.0F), 0.32F * pulse * shell.coreScale(), spin, color, shape.alpha(), true);
    }

    private static void cube(BufferBuilder buffer, Vector3f center, float half, Quaternionf rotation, float[] color,
                             float alpha, boolean shaded) {
        for (Vector3f baseNormal : CUBE_NORMALS) {
            Vector3f normal = rotation.transform(baseNormal, NORMAL);
            Vector3f tangent = rotation.transform(Math.abs(baseNormal.y) > 0.5F ? X_AXIS : Y_AXIS, TANGENT);
            Vector3f bitangent = normal.cross(tangent, BITANGENT);
            float shade = shaded ? 0.55F + 0.45F * (normal.y * 0.5F + 0.5F) : 1.0F;
            FACE_COLOR[0] = color[0] * shade;
            FACE_COLOR[1] = color[1] * shade;
            FACE_COLOR[2] = color[2] * shade;
            Vector3f faceCenter = FACE_CENTER.set(normal).mul(half).add(center);
            Vector3f u = U.set(tangent).mul(half);
            Vector3f v = V.set(bitangent).mul(half);
            vertex(buffer, faceCenter.x - u.x - v.x, faceCenter.y - u.y - v.y, faceCenter.z - u.z - v.z, 0.0F, 1.0F, FACE_COLOR, alpha);
            vertex(buffer, faceCenter.x + u.x - v.x, faceCenter.y + u.y - v.y, faceCenter.z + u.z - v.z, 1.0F, 1.0F, FACE_COLOR, alpha);
            vertex(buffer, faceCenter.x + u.x + v.x, faceCenter.y + u.y + v.y, faceCenter.z + u.z + v.z, 1.0F, 0.0F, FACE_COLOR, alpha);
            vertex(buffer, faceCenter.x - u.x + v.x, faceCenter.y - u.y + v.y, faceCenter.z - u.z + v.z, 0.0F, 0.0F, FACE_COLOR, alpha);
        }
    }

    private static void edge(BufferBuilder buffer, Vector3f from, Vector3f to, float width, float[] color, float alpha) {
        Vector3f middle = MIDDLE.set(from).add(to).mul(0.5F);
        Vector3f side = DIRECTION.set(to).sub(from).cross(middle, SIDE);
        if (side.lengthSquared() < 1.0E-6F) {
            return;
        }
        side.normalize(width * 0.5F);
        vertex(buffer, from.x + side.x, from.y + side.y, from.z + side.z, 0.0F, 0.0F, color, alpha);
        vertex(buffer, from.x - side.x, from.y - side.y, from.z - side.z, EDGE_UV, 0.0F, color, alpha);
        vertex(buffer, to.x - side.x, to.y - side.y, to.z - side.z, EDGE_UV, EDGE_UV, color, alpha);
        vertex(buffer, to.x + side.x, to.y + side.y, to.z + side.z, 0.0F, EDGE_UV, color, alpha);
    }

    private static void vertex(BufferBuilder buffer, float x, float y, float z, float u, float v, float[] color, float alpha) {
        buffer.vertex(x, y, z).uv(u, v).color(color[0], color[1], color[2], alpha).endVertex();
    }
}
