package com.craisinlord.antarchy.content.boss;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class BossGeometry {
    private BossGeometry() {
    }

    public static double angleTo(Vec3 from, Vec3 to) {
        return Math.atan2(to.x - from.x, to.z - from.z);
    }

    public static Vec3 direction(double angle) {
        return new Vec3(Math.sin(angle), 0.0D, Math.cos(angle));
    }

    public static Vec3 off(Vec3 at, double angle, double distance) {
        return at.add(Math.sin(angle) * distance, 0.0D, Math.cos(angle) * distance);
    }

    public static Vec3 off(Vec3 from, double angle, double ahead, double side) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        return from.add(sin * ahead + cos * side, 0.0D, cos * ahead - sin * side);
    }

    public static double flatDistance(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    public static Vec3 awayFrom(GroundMark mark, LivingEntity victim, double forward) {
        Vec3 direction;
        if (mark.shape() == GroundMark.Shape.LANE) {
            double sin = Math.sin(mark.angle());
            double cos = Math.cos(mark.angle());
            double across = (victim.getX() - mark.x()) * cos - (victim.getZ() - mark.z()) * sin;
            double side = across < 0.0D ? -1.0D : 1.0D;
            direction = new Vec3(sin * forward + cos * side, 0.0D, cos * forward - sin * side);
        } else {
            direction = new Vec3(victim.getX() - mark.x(), 0.0D, victim.getZ() - mark.z());
        }
        return direction.lengthSqr() < 1.0E-4D ? Vec3.ZERO : direction.normalize();
    }
}
