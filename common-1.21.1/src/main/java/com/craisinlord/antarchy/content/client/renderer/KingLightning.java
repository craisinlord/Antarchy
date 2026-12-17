package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Jagged lightning: a white core in a coloured glow, with forks. It jumps to a new shape every tick. */
final class KingLightning {
    private static final double PIECE = 1.5D;
    private static final int MOST_PIECES = 22;
    private static final double FORKS = 0.22D;
    private static final int FORK_PIECES = 3;
    private static final double LOWEST = 0.1D;
    private static final float[] CORE = {1.0F, 0.99F, 0.95F};
    private static final float[] GOLD = {1.0F, 0.72F, 0.2F};
    private static final float[] FIRE = {1.0F, 0.42F, 0.12F};
    private static final float[] ICE = {0.35F, 0.75F, 1.0F};

    private final List<Rod> rods = new ArrayList<>();
    private final double floor;
    private final int tick;
    private int drawn;

    private record Rod(Vec3 a, Vec3 b, double wide, boolean fork) {
    }

    KingLightning(double time, double floor) {
        this.tick = Mth.floor(time % 24000.0D) * 7;
        this.floor = floor + LOWEST;
    }

    static float[] glow(KingHead head, boolean glimmer) {
        return glimmer || head == KingHead.ICE ? ICE : head == KingHead.FIRE ? FIRE : GOLD;
    }

    static double random(double seed) {
        return Mth.frac(Math.sin(seed * 127.1D + 311.7D) * 43758.5453D);
    }

    /** Whether something that flickers is there in this tick. */
    boolean flickers(int seed, double share) {
        return random(this.tick * 3.1D + seed * 17.0D) < share;
    }

    void zap(Vec3 a, Vec3 b, double wide, double wild, double forks, int shape) {
        int pieces = Mth.clamp((int) Math.round(a.distanceTo(b) / PIECE), 3, MOST_PIECES);
        double seed = this.tick + shape * 31.0D;
        Vec3 last = a;
        for (int i = 1; i <= pieces; i++) {
            Vec3 next = a.lerp(b, (double) i / pieces);
            if (i < pieces) {
                next = this.bent(next, seed + i * 3.0D, wild, 0.7D);
            }
            this.rods.add(new Rod(last, next, wide, false));
            if (i < pieces && random(seed + i * 13.0D) < FORKS * forks) {
                Vec3 from = next;
                for (int k = 0; k < FORK_PIECES; k++) {
                    Vec3 to = this.bent(from.add(0.0D, -wild * 0.35D, 0.0D), seed + i * 41.0D + k * 5.0D, wild * 1.2D, 0.4D);
                    this.rods.add(new Rod(from, to, wide * 0.5D, true));
                    from = to;
                }
            }
            last = next;
        }
    }

    private Vec3 bent(Vec3 at, double seed, double wild, double up) {
        Vec3 bent = at.add((random(seed) * 2.0D - 1.0D) * wild, (random(seed + 0.37D) * 2.0D - 1.0D) * wild * up, (random(seed + 0.71D) * 2.0D - 1.0D) * wild);
        return bent.y < this.floor ? new Vec3(bent.x, this.floor, bent.z) : bent;
    }

    /** Draws everything added since the last time. The core goes first, because the glow around it hides what is drawn behind it. */
    void draw(PoseStack.Pose pose, MultiBufferSource buffers, float[] glow, float strength) {
        if (strength <= 0.01F || this.drawn == this.rods.size()) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        List<Rod> fresh = this.rods.subList(this.drawn, this.rods.size());
        for (Rod rod : fresh) {
            rod(buffer, pose.pose(), rod, 0.3D, CORE, 0.95F * strength);
        }
        for (Rod rod : fresh) {
            rod(buffer, pose.pose(), rod, 0.75D, glow, 0.5F * strength);
        }
        for (Rod rod : fresh) {
            if (!rod.fork()) {
                rod(buffer, pose.pose(), rod, 2.1D, glow, 0.13F * strength);
            }
        }
        this.drawn = this.rods.size();
    }

    private static void rod(VertexConsumer buffer, Matrix4f pose, Rod rod, double half, float[] colour, float alpha) {
        Vec3 way = rod.b().subtract(rod.a());
        if (way.lengthSqr() < 1.0E-6D) {
            return;
        }
        double size = rod.wide() * half;
        way = way.normalize();
        Vec3 side = way.cross(Math.abs(way.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D)).normalize();
        Vec3 over = way.cross(side).scale(size);
        side = side.scale(size);
        Vec3[] corners = {side.add(over), side.subtract(over), side.scale(-1.0D).subtract(over), over.subtract(side)};
        Vec3 end = rod.b().add(way.scale(size * 0.5D));
        for (int i = 0; i < 4; i++) {
            Vec3 p = corners[i];
            Vec3 q = corners[(i + 1) % 4];
            corner(buffer, pose, rod.a().add(p), colour, alpha);
            corner(buffer, pose, end.add(p), colour, alpha);
            corner(buffer, pose, end.add(q), colour, alpha);
            corner(buffer, pose, rod.a().add(q), colour, alpha);
        }
    }

    private static void corner(VertexConsumer buffer, Matrix4f pose, Vec3 at, float[] colour, float alpha) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour[0], colour[1], colour[2], alpha);
    }
}
