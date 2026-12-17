package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class QueenScreech {
    static final double SPEED = 26.0D;
    static final double BLOWS = 0.95D;
    static final double REACH = 29.0D;
    private static final double GROWN_AT = 21.6D;
    private static final double HIT_SHARE = 0.65D;
    private static final double NARROW = 0.95D;
    private static final double WIDE = 4.45D;

    private QueenScreech() {
    }

    static QueenStrike strike(QueenFight fight, Vec3 from, Vec3 way) {
        long start = fight.now();
        double side = fight.upAt(from);
        Vec3 floor = fight.ground(from, side);
        int lasts = Mth.ceil((REACH / SPEED + BLOWS) * QueenFight.TICKS);
        GroundMark mark = new GroundMark(GroundMark.Shape.CIRCLE, floor.x, floor.y, floor.z, 1.0F, 0.0F, 0.0F, start, start, lasts, 0.0F, -1);
        return new QueenStrike(mark, side, QueenHit.SCREECH, null).shaped(victim -> touches(from, way, victim, fight.now() - start));
    }

    private static boolean touches(Vec3 from, Vec3 way, LivingEntity victim, long age) {
        return within(from, way, victim.getBoundingBox().getCenter(), victim.getBbWidth() * 0.5D, age / (double) QueenFight.TICKS);
    }

    static boolean within(Vec3 from, Vec3 way, Vec3 at, double padding, double seconds) {
        Vec3 away = at.subtract(from);
        double along = away.dot(way);
        if (along < 0.0D || along > REACH || along > seconds * SPEED || along < (seconds - BLOWS) * SPEED) {
            return false;
        }
        double radius = Mth.lerp(Math.min(1.0D, along / GROWN_AT), NARROW, WIDE);
        return away.subtract(way.scale(along)).length() < radius * HIT_SHARE + padding;
    }
}
