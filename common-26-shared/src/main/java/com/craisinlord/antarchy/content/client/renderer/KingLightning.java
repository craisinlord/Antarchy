package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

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

    boolean flickers(int seed, double share) {
        return random(this.tick * 3.1D + seed * 17.0D) < share;
    }

    void zap(Vec3 a, Vec3 b, double wide, double wild, double forks, int shape) {
        int pieces = Math.clamp((int) Math.round(a.distanceTo(b) / PIECE), 3, MOST_PIECES);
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

    void submit(PoseStack poseStack, SubmitNodeCollector collector, float[] glow, float strength) {
        if (strength > 0.01F && !this.rods.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> this.draw(pose.pose(), buffer, glow, strength));
        }
    }

    private void draw(Matrix4f pose, VertexConsumer buffer, float[] glow, float strength) {
        for (Rod rod : this.rods) {
            rod(buffer, pose, rod, 0.3D, CORE, 0.95F * strength);
        }
        for (Rod rod : this.rods) {
            rod(buffer, pose, rod, 0.75D, glow, 0.5F * strength);
        }
        for (Rod rod : this.rods) {
            if (!rod.fork()) {
                rod(buffer, pose, rod, 2.1D, glow, 0.13F * strength);
            }
        }
    }

    private static void rod(VertexConsumer buffer, Matrix4f pose, Rod rod, double half, float[] colour, float alpha) {
        double ax = rod.a().x;
        double ay = rod.a().y;
        double az = rod.a().z;
        double wx = rod.b().x - ax;
        double wy = rod.b().y - ay;
        double wz = rod.b().z - az;
        double length = wx * wx + wy * wy + wz * wz;
        if (length < 1.0E-6D) {
            return;
        }
        double size = rod.wide() * half;
        length = Math.sqrt(length);
        wx /= length;
        wy /= length;
        wz /= length;
        boolean upright = Math.abs(wy) > 0.9D;
        double sx = upright ? 0.0D : -wz;
        double sy = upright ? wz : 0.0D;
        double sz = upright ? -wy : wx;
        double sideLength = Math.sqrt(sx * sx + sy * sy + sz * sz);
        sx *= size / sideLength;
        sy *= size / sideLength;
        sz *= size / sideLength;
        double ox = (wy * sz - wz * sy);
        double oy = (wz * sx - wx * sz);
        double oz = (wx * sy - wy * sx);
        double[] cx = {sx + ox, sx - ox, -sx - ox, ox - sx};
        double[] cy = {sy + oy, sy - oy, -sy - oy, oy - sy};
        double[] cz = {sz + oz, sz - oz, -sz - oz, oz - sz};
        double ex = rod.b().x + wx * size * 0.5D;
        double ey = rod.b().y + wy * size * 0.5D;
        double ez = rod.b().z + wz * size * 0.5D;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            corner(buffer, pose, ax + cx[i], ay + cy[i], az + cz[i], colour, alpha);
            corner(buffer, pose, ex + cx[i], ey + cy[i], ez + cz[i], colour, alpha);
            corner(buffer, pose, ex + cx[j], ey + cy[j], ez + cz[j], colour, alpha);
            corner(buffer, pose, ax + cx[j], ay + cy[j], az + cz[j], colour, alpha);
        }
    }

    private static void corner(VertexConsumer buffer, Matrix4f pose, double x, double y, double z, float[] colour, float alpha) {
        buffer.addVertex(pose, (float) x, (float) y, (float) z).setColor(colour[0], colour[1], colour[2], alpha);
    }
}
