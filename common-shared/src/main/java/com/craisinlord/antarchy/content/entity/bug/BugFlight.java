package com.craisinlord.antarchy.content.entity.bug;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BugFlight {
    static final double GRAVITY = 0.08D;
    private static final double TINY = 1.0E-4D;

    private Vec3 velocity = Vec3.ZERO;

    void launch(Vec3 velocity) {
        this.velocity = velocity;
    }

    static Vec3 aim(Vec3 from, Vec3 to, int ticks, int up) {
        Vec3 way = to.subtract(from).scale(1.0D / ticks);
        return way.add(0.0D, up * GRAVITY * (ticks - 1) * 0.5D, 0.0D);
    }

    static int fallTicks(double height) {
        return (int) Math.ceil(Math.sqrt(2.0D * Math.max(0.0D, height) / GRAVITY));
    }

    // side it hit, relative to the mob
    @Nullable
    Direction step(Mob mob, int up) {
        Vec3 before = mob.position();
        Vec3 wanted = this.velocity;
        mob.move(MoverType.SELF, wanted);
        Vec3 lost = wanted.subtract(mob.position().subtract(before));
        Direction hit = null;
        if (Math.abs(lost.y) > TINY) {
            hit = wanted.y * up < 0.0D ? Direction.DOWN : Direction.UP;
        } else if (Math.abs(lost.x) > TINY && Math.abs(lost.x) >= Math.abs(lost.z)) {
            hit = wanted.x > 0.0D ? Direction.EAST : Direction.WEST;
        } else if (Math.abs(lost.z) > TINY) {
            hit = wanted.z > 0.0D ? Direction.SOUTH : Direction.NORTH;
        }
        this.velocity = new Vec3(
                Math.abs(lost.x) > TINY ? 0.0D : wanted.x,
                (Math.abs(lost.y) > TINY ? 0.0D : wanted.y) - up * GRAVITY,
                Math.abs(lost.z) > TINY ? 0.0D : wanted.z);
        if (mob.isInWater()) {
            this.velocity = this.velocity.scale(0.8D);
        }
        mob.fallDistance = 0.0F;
        return hit;
    }

    static double flat(Vec3 a, Vec3 b) {
        double x = a.x - b.x;
        double z = a.z - b.z;
        return Math.sqrt(x * x + z * z);
    }

    static Vec3 flatWay(Vec3 from, Vec3 to) {
        Vec3 way = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        return way.lengthSqr() < 1.0E-6D ? Vec3.ZERO : way.normalize();
    }

    static float yawTo(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    static Vec3 facing(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
    }

    static void face(Mob mob, Vec3 way, float most) {
        if (way.x * way.x + way.z * way.z < 1.0E-6D) {
            return;
        }
        float turn = Mth.wrapDegrees(yawTo(way) - mob.getYRot());
        float yaw = mob.getYRot() + Math.max(-most, Math.min(most, turn));
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setXRot(0.0F);
    }

    static AABB box(Vec3 feet, double halfWidth, double height) {
        return new AABB(feet.x - halfWidth, feet.y, feet.z - halfWidth, feet.x + halfWidth, feet.y + height, feet.z + halfWidth);
    }
}
