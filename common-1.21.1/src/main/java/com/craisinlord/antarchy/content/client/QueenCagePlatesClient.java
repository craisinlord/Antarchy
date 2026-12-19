package com.craisinlord.antarchy.content.client;

import net.minecraft.world.entity.Entity;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.network.QueenPlatesPayload;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCageLayout;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class QueenCagePlatesClient {
    private static final ResourceLocation GLOW_TEXTURE = Antarchy.id("textures/entity/temporal_bubble/frame.png");
    private static final QueenCagePlates.Rune[] RUNES = QueenCagePlates.Rune.values();
    private static final ResourceLocation[] TEXTURES = textures();
    private static final float FADE_TICKS = 9.0F;
    private static final float HALF_SIZE = 4.0F;
    private static final float LIFT = 0.03F;
    private static final float SPIN_PER_TICK = 0.02F;
    private static final double LIGHT_REACH = 15.0D;
    private static final float GLOW_UV = 0.06F;
    private static final float[] STAGE_LIGHT = {0.3F, 0.42F, 0.55F};
    private static WeakReference<Level> level = new WeakReference<>(null);
    private static WeakReference<Seen> seen = new WeakReference<>(null);
    private static final Map<Long, List<QueenCagePlates.Mark>> MARKS = new HashMap<>();

    private QueenCagePlatesClient() {
    }

    private record Seen(Level level, long tick, List<QueenEntity> queens) {
    }

    private static ResourceLocation[] textures() {
        ResourceLocation[] textures = new ResourceLocation[RUNES.length];
        for (QueenCagePlates.Rune rune : RUNES) {
            textures[rune.ordinal()] = Antarchy.id("textures/entity/queen_cage/rune_" + rune.name().toLowerCase(Locale.ROOT) + ".png");
        }
        return textures;
    }

    static ResourceLocation texture(QueenCagePlates.Rune rune) {
        return TEXTURES[rune.ordinal()];
    }

    public static void receive(Level from, QueenPlatesPayload payload) {
        if (level.get() != from) {
            MARKS.clear();
            level = new WeakReference<>(from);
        }
        List<QueenCagePlates.Mark> marks = new ArrayList<>(payload.marks().size() / 4);
        for (int index = 0; index + 3 < payload.marks().size(); index += 4) {
            int plate = payload.marks().get(index).intValue();
            int rune = payload.marks().get(index + 1).intValue();
            if (plate >= 0 && plate < QueenCagePlates.COUNT && rune >= 0 && rune < RUNES.length) {
                marks.add(new QueenCagePlates.Mark(plate, RUNES[rune], payload.marks().get(index + 2), payload.marks().get(index + 3)));
            }
        }
        long cageId = QueenCageLayout.custom(payload.centerX(), payload.centerZ()).id();
        if (marks.isEmpty()) {
            MARKS.remove(cageId);
        } else {
            MARKS.put(cageId, marks);
        }
    }

    static void render(List<QueenCageLayout> cages, Level current, Matrix4f pose, Vec3 eye, float partialTick) {
        double now = BossClock.renderTime(partialTick);
        if (level.get() == current) {
            MARKS.values().removeIf(marks -> {
                marks.removeIf(mark -> mark.until() <= now);
                return marks.isEmpty();
            });
        }
        List<QueenEntity> queens = queens(current);
        for (QueenCageLayout cage : cages) {
            light(cage, queens, pose, eye, partialTick);
            if (level.get() != current) {
                continue;
            }
            List<QueenCagePlates.Mark> marks = MARKS.getOrDefault(cage.id(), List.of());
            for (QueenCagePlates.Rune rune : RUNES) {
                BufferBuilder buffer = null;
                for (QueenCagePlates.Mark mark : marks) {
                    if (mark.rune() != rune) {
                        continue;
                    }
                    float alpha = alpha(mark, now);
                    if (alpha <= 0.0F) {
                        continue;
                    }
                    BlockPos center = cage.plateCenter(mark.plate());
                    if (current.getBlockState(center).isAir()) {
                        continue;
                    }
                    if (buffer == null) {
                        buffer = begin();
                    }
                    rune(buffer, pose, center, eye, alpha, rune == QueenCagePlates.Rune.TURN ? (float) ((now - mark.from()) * SPIN_PER_TICK) : 0.0F);
                }
                if (buffer != null) {
                    draw(buffer, TEXTURES[rune.ordinal()]);
                }
            }
        }
    }

    static float lit(QueenCageLayout cage, Level current, QueenCagePlates.Rune rune, float partialTick) {
        if (level.get() != current) {
            return 0.0F;
        }
        double now = BossClock.renderTime(partialTick);
        float most = 0.0F;
        for (QueenCagePlates.Mark mark : MARKS.getOrDefault(cage.id(), List.of())) {
            if (mark.rune() == rune) {
                most = Math.max(most, alpha(mark, now));
            }
        }
        return most;
    }

    private static float alpha(QueenCagePlates.Mark mark, double now) {
        return Mth.clamp((float) Math.min(now - mark.from(), mark.until() - now) / FADE_TICKS, 0.0F, 1.0F);
    }

    private static void rune(BufferBuilder buffer, Matrix4f pose, BlockPos center, Vec3 eye, float alpha, float spin) {
        float x = (float) (center.getX() - eye.x);
        float z = (float) (center.getZ() - eye.z);
        float cos = Mth.cos(spin) * HALF_SIZE;
        float sin = Mth.sin(spin) * HALF_SIZE;
        for (int side = -1; side <= 1; side += 2) {
            float y = (float) (side * (1.0D + LIFT) - eye.y);
            buffer.addVertex(pose, x - cos + sin, y, z - sin - cos).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            buffer.addVertex(pose, x - cos - sin, y, z - sin + cos).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            buffer.addVertex(pose, x + cos - sin, y, z + sin + cos).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
            buffer.addVertex(pose, x + cos + sin, y, z + sin - cos).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, alpha);
        }
    }

    private static List<QueenEntity> queens(Level current) {
        Seen known = seen.get();
        if (known == null || known.level() != current || known.tick() != current.getGameTime()) {
            List<QueenEntity> queens = new ArrayList<>();
            for (Entity entity : ((ClientLevel) current).entitiesForRendering()) {
                if (entity instanceof QueenEntity queen) {
                    queens.add(queen);
                }
            }
            known = new Seen(current, current.getGameTime(), queens);
            seen = new WeakReference<>(known);
        }
        return known.queens();
    }

    private static void light(QueenCageLayout cage, List<QueenEntity> queens, Matrix4f pose, Vec3 eye, float partialTick) {
        AABB area = new AABB(cage.centerX() - 48.0D, -40.0D, cage.centerZ() - 48.0D, cage.centerX() + 48.0D, 40.0D, cage.centerZ() + 48.0D);
        BufferBuilder buffer = null;
        for (QueenEntity queen : queens) {
            if (!queen.isAlive() || !area.intersects(queen.getBoundingBox())) {
                continue;
            }
            Vec3 at = queen.getPosition(partialTick);
            double side = queen.upsideDown() ? 1.0D : -1.0D;
            float strength = STAGE_LIGHT[Mth.clamp(queen.stage(), 1, STAGE_LIGHT.length) - 1];
            int minX = Math.max(cage.centerX() + cage.low(), Mth.ceil(at.x - LIGHT_REACH - 0.5D));
            int maxX = Math.min(cage.centerX() + cage.high(), Mth.floor(at.x + LIGHT_REACH - 0.5D));
            int minZ = Math.max(cage.centerZ() + cage.low(), Mth.ceil(at.z - LIGHT_REACH - 0.5D));
            int maxZ = Math.min(cage.centerZ() + cage.high(), Mth.floor(at.z + LIGHT_REACH - 0.5D));
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (!cage.isCrack(x, z)) {
                        continue;
                    }
                    double dx = x + 0.5D - at.x;
                    double dz = z + 0.5D - at.z;
                    double distanceSquared = dx * dx + dz * dz;
                    if (distanceSquared >= LIGHT_REACH * LIGHT_REACH) {
                        continue;
                    }
                    if (buffer == null) {
                        buffer = begin();
                    }
                    glow(buffer, pose, x, z, side, eye, strength * (float) (1.0D - Math.sqrt(distanceSquared) / LIGHT_REACH));
                }
            }
        }
        if (buffer != null) {
            draw(buffer, GLOW_TEXTURE);
        }
    }

    private static void glow(BufferBuilder buffer, Matrix4f pose, int blockX, int blockZ, double side, Vec3 eye, float alpha) {
        float x = (float) (blockX - eye.x);
        float y = (float) (side * (1.0D + LIFT) - eye.y);
        float z = (float) (blockZ - eye.z);
        buffer.addVertex(pose, x, y, z).setUv(0.0F, 0.0F).setColor(0.9F, 0.45F, 1.0F, alpha);
        buffer.addVertex(pose, x, y, z + 1.0F).setUv(0.0F, GLOW_UV).setColor(0.9F, 0.45F, 1.0F, alpha);
        buffer.addVertex(pose, x + 1.0F, y, z + 1.0F).setUv(GLOW_UV, GLOW_UV).setColor(0.9F, 0.45F, 1.0F, alpha);
        buffer.addVertex(pose, x + 1.0F, y, z).setUv(GLOW_UV, 0.0F).setColor(0.9F, 0.45F, 1.0F, alpha);
    }

    private static BufferBuilder begin() {
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static void draw(BufferBuilder buffer, ResourceLocation texture) {
        MeshData mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.setShaderTexture(0, texture);
            BufferUploader.drawWithShader(mesh);
        }
    }
}
