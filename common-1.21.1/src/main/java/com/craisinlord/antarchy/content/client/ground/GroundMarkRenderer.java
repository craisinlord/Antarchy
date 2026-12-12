package com.craisinlord.antarchy.content.client.ground;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.boss.ground.GroundMarkSource;
import com.craisinlord.antarchy.content.boss.ground.GroundSurface;
import com.craisinlord.anthology.gravity.GravityApi;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class GroundMarkRenderer {
    private static final float LIFT = 0.012F;
    private static final double CELL_MARGIN = 0.75D;
    private static final double SHADOW_GLIDE_TICKS = 10.0D;
    private static final int PLAIN_PIXELS = 4;
    private static final double TRAP_PULSE_SPEED = 0.45D;
    private static final Map<GroundMark, List<Top>> TOPS = new HashMap<>();

    private GroundMarkRenderer() {
    }

    public static void render(Camera camera, Matrix4f matrix, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            TOPS.clear();
            return;
        }
        double now = BossClock.renderTime(partialTick);
        List<Placed> marks = new ArrayList<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof GroundMarkSource source) {
                boolean upsideDown = GravityApi.isGravityInverted(entity);
                for (GroundMark mark : source.groundMarks()) {
                    if (mark.visible(now)) {
                        GroundMark placed = mark.follows() ? aimed(minecraft.level, entity, mark, partialTick) : mark;
                        if (placed != null) {
                            marks.add(new Placed(placed, upsideDown, source));
                        }
                    }
                }
            }
        }
        if (marks.isEmpty()) {
            TOPS.clear();
            return;
        }
        TOPS.keySet().retainAll(marks.stream().map(Placed::mark).toList());
        marks.sort(Comparator.comparingInt(placed -> layer(placed.mark())));

        boolean shader = GroundMarkProgram.available();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.polygonOffset(-1.0F, -4.0F);
        RenderSystem.enablePolygonOffset();
        if (shader) {
            GroundMarkProgram.begin();
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }
        for (Placed placed : marks) {
            draw(minecraft.level, camera.getPosition(), matrix, placed.mark(), placed.upsideDown(), placed.source(), now, partialTick, shader);
        }
        if (shader) {
            GroundMarkProgram.end();
        }
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    @Nullable
    private static GroundMark aimed(Level level, Entity source, GroundMark mark, float partialTick) {
        Entity followed = level.getEntity(mark.follow());
        return followed == null ? null : mark.aimed(source.getPosition(partialTick), followed.getPosition(partialTick));
    }

    private static int layer(GroundMark mark) {
        return switch (mark.shape()) {
            case SHADOW -> 0;
            case RING, TRAP -> 2;
            default -> 1;
        };
    }

    private static void draw(Level level, Vec3 camera, Matrix4f matrix, GroundMark mark, boolean upsideDown, GroundMarkSource source, double now, float partialTick, boolean shader) {
        Vec3 center = center(level, mark, now, partialTick);
        float fill = (float) mark.fill(now);
        float first = mark.first();
        float inner = 0.0F;
        float second = mark.second();
        float angle = mark.angle();
        if (mark.shape() == GroundMark.Shape.RING) {
            first = (float) mark.front(now);
            inner = first - GroundMarkPaint.RING_HALF_WIDTH - 1.0F;
            if (first >= mark.first()) {
                return;
            }
        } else if (mark.shape() == GroundMark.Shape.SHADOW) {
            first = Mth.lerp(fill, mark.first(), mark.second());
        } else if (mark.shape() == GroundMark.Shape.TRAP) {
            fill = (float) (0.5D + 0.5D * Math.sin(now * TRAP_PULSE_SPEED));
        } else if (mark.shape() == GroundMark.Shape.SWEEP && now >= mark.strike()) {
            second = 1.0F;
            angle += (float) mark.turned(now);
        } else if (mark.shape() == GroundMark.Shape.WEDGE) {
            angle = (float) mark.angleAt(now);
        }
        List<Top> tops = mark.follow() >= 0
                ? tops(level, mark, center, upsideDown, source)
                : TOPS.computeIfAbsent(mark, key -> tops(level, key, key.center(), upsideDown, source));
        int originX = Mth.floor(center.x);
        int originZ = Mth.floor(center.z);
        float centerX = (float) (center.x - originX);
        float centerZ = (float) (center.z - originZ);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, shader ? DefaultVertexFormat.POSITION_TEX : DefaultVertexFormat.POSITION_COLOR);
        for (Top top : tops) {
            if (mark.shape() == GroundMark.Shape.RING) {
                double distance = Math.sqrt(Mth.square((top.x0 + top.x1) * 0.5D - center.x) + Mth.square((top.z0 + top.z1) * 0.5D - center.z));
                if (distance < inner || distance > first + GroundMarkPaint.RING_HALF_WIDTH + 1.0F) {
                    continue;
                }
            }
            if (shader) {
                quad(buffer, matrix, camera, top, originX, originZ);
            } else {
                plain(buffer, matrix, camera, top, mark, originX, originZ, centerX, centerZ, first, second, fill, angle);
            }
        }
        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }
        if (shader) {
            GroundMarkProgram.shape(mark.shape().ordinal(), centerX, centerZ, first, second, fill, angle);
            BufferUploader.draw(mesh);
        } else {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static Vec3 center(Level level, GroundMark mark, double now, float partialTick) {
        if (mark.follow() < 0) {
            return mark.center();
        }
        Entity followed = level.getEntity(mark.follow());
        if (followed == null) {
            return mark.center();
        }
        double glide = Mth.clamp((now - mark.show()) / SHADOW_GLIDE_TICKS, 0.0D, 1.0D);
        return mark.center().lerp(followed.getPosition(partialTick), glide * glide * (3.0D - 2.0D * glide));
    }

    private static List<Top> tops(Level level, GroundMark mark, Vec3 center, boolean upsideDown, GroundMarkSource source) {
        List<Top> tops = new ArrayList<>();
        double reach = mark.reach() + 1.0D;
        for (int x = Mth.floor(center.x - reach); x <= Mth.floor(center.x + reach); x++) {
            for (int z = Mth.floor(center.z - reach); z <= Mth.floor(center.z + reach); z++) {
                if (!covers(mark, center, x + 0.5D, z + 0.5D)) {
                    continue;
                }
                int y = GroundSurface.floorBlock(level, x, z, center.y, upsideDown);
                if (y == GroundSurface.NONE || !source.marksGround(mark, level, new BlockPos(x, y, z))) {
                    continue;
                }
                for (AABB box : GroundSurface.shape(level, new BlockPos(x, y, z)).toAabbs()) {
                    double face = upsideDown ? y + box.minY - LIFT : y + box.maxY + LIFT;
                    tops.add(new Top(x + box.minX, z + box.minZ, x + box.maxX, z + box.maxZ, face));
                }
            }
        }
        return tops;
    }

    private static boolean covers(GroundMark mark, Vec3 center, double x, double z) {
        if (mark.shape() == GroundMark.Shape.RING || mark.shape() == GroundMark.Shape.WEDGE || !mark.dangerous() && !mark.aims()) {
            return Mth.square(x - center.x) + Mth.square(z - center.z) < Mth.square(mark.reach() + CELL_MARGIN);
        }
        return mark.covers(x, z, CELL_MARGIN, mark.strike());
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, Vec3 camera, Top top, int originX, int originZ) {
        corner(buffer, matrix, camera, top.x0, top.y, top.z0).setUv((float) (top.x0 - originX), (float) (top.z0 - originZ));
        corner(buffer, matrix, camera, top.x0, top.y, top.z1).setUv((float) (top.x0 - originX), (float) (top.z1 - originZ));
        corner(buffer, matrix, camera, top.x1, top.y, top.z1).setUv((float) (top.x1 - originX), (float) (top.z1 - originZ));
        corner(buffer, matrix, camera, top.x1, top.y, top.z0).setUv((float) (top.x1 - originX), (float) (top.z0 - originZ));
    }

    private static void plain(BufferBuilder buffer, Matrix4f matrix, Vec3 camera, Top top, GroundMark mark, int originX, int originZ,
                              float centerX, float centerZ, float first, float second, float fill, float angle) {
        int rows = Math.max(1, (int) Math.round((top.z1 - top.z0) * PLAIN_PIXELS));
        int columns = Math.max(1, (int) Math.round((top.x1 - top.x0) * PLAIN_PIXELS));
        double stepX = (top.x1 - top.x0) / columns;
        double stepZ = (top.z1 - top.z0) / rows;
        for (int row = 0; row < rows; row++) {
            double z0 = top.z0 + row * stepZ;
            int runStart = 0;
            int runColor = 0;
            for (int column = 0; column <= columns; column++) {
                int color = column == columns ? 0 : GroundMarkPaint.color(mark.shape(),
                        (float) (top.x0 + (column + 0.5D) * stepX - originX) - centerX,
                        (float) (z0 + stepZ * 0.5D - originZ) - centerZ,
                        first, second, fill, angle);
                if (color == runColor && column < columns) {
                    continue;
                }
                if (runColor != 0) {
                    double x0 = top.x0 + runStart * stepX;
                    double x1 = top.x0 + column * stepX;
                    corner(buffer, matrix, camera, x0, top.y, z0).setColor(runColor);
                    corner(buffer, matrix, camera, x0, top.y, z0 + stepZ).setColor(runColor);
                    corner(buffer, matrix, camera, x1, top.y, z0 + stepZ).setColor(runColor);
                    corner(buffer, matrix, camera, x1, top.y, z0).setColor(runColor);
                }
                runStart = column;
                runColor = color;
            }
        }
    }

    private static VertexConsumer corner(BufferBuilder buffer, Matrix4f matrix, Vec3 camera, double x, double y, double z) {
        return buffer.addVertex(matrix, (float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z));
    }

    private record Top(double x0, double z0, double x1, double z1, double y) {
    }

    private record Placed(GroundMark mark, boolean upsideDown, GroundMarkSource source) {
    }
}
