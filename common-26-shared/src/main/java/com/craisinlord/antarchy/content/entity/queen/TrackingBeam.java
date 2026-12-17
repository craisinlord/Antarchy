package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class TrackingBeam {
    private static final int LOCK_TICKS = 12;
    private static final double HIT_SHARE = 0.85D;
    private static final double LONGEST = 60.0D;
    private static final double INTO_FLOOR = 0.3D;
    private static final double SWING_FROM = 32.0D;
    private static final double SWING_PAST = -7.0D;
    private static final double RAKE_FROM = -10.0D;
    private static final double RAKE_PAST = 9.0D;
    private static final double RAKE_NEAREST = 4.0D;

    final QueenHead head;
    private final QueenAttack attack;
    private final long fires;
    private final long until;
    private final double radius;
    private final QueenHit hit;
    private final QueenBeamEntity beam;
    private Vec3 spot;
    private Vec3 from;
    private Vec3 to;
    private boolean fired;

    TrackingBeam(QueenAttack attack, QueenHead head, long fires, long until, double radius, QueenHit hit) {
        this.attack = attack;
        this.head = head;
        this.fires = fires;
        this.until = until;
        this.radius = radius;
        this.hit = hit;
        this.spot = attack.aim();
        this.from = attack.fight.throat(head);
        this.to = this.from;
        this.beam = attack.prop(QueenBeamEntity.charge(attack.fight.level(), this.from, this.from, head, (float) radius, fires, until));
    }

    Vec3 spot() {
        return this.spot;
    }

    boolean tick(long now) {
        if (now > this.until) {
            return true;
        }
        QueenFight fight = this.attack.fight;
        LivingEntity target = this.attack.target;
        if (now < this.fires - LOCK_TICKS && target != null && target.isAlive() && fight.upOf(target) == this.attack.up()) {
            this.spot = this.attack.aim();
        }
        Vec3 point = this.point(Math.clamp((double) (now - this.fires) / Math.max(1L, this.until - this.fires), 0.0D, 1.0D));
        this.attack.pointHead(this.head, point);
        this.from = fight.throat(this.head);
        if (now < this.fires) {
            this.beam.aim(this.from, this.from);
            return false;
        }
        Vec3 way = fight.direction(QueenPose.headWay(fight.boss(), this.head, now));
        double high = (this.from.y - point.y) * this.attack.up() + INTO_FLOOR;
        double falls = -way.y * this.attack.up();
        this.to = this.from.add(way.scale(falls <= high / LONGEST ? LONGEST : high / falls));
        this.beam.aim(this.from, this.to);
        if (!this.fired) {
            this.fire(now);
        }
        return false;
    }

    private Vec3 point(double part) {
        Vec3 pivot = this.attack.fight.boss().position();
        Vec3 toward = QueenFight.flat(pivot, this.spot);
        double away = this.spot.subtract(pivot).horizontalDistance();
        if (this.head == QueenHead.CENTER) {
            double along = Math.max(RAKE_NEAREST, away + Mth.lerp(part, RAKE_FROM, RAKE_PAST));
            return this.spot.add(toward.scale(along - away));
        }
        Vec3 across = new Vec3(-toward.z, 0.0D, toward.x);
        double side = Math.signum(across.dot(this.attack.fight.right())) * this.head.side();
        double angle = Math.toRadians(Mth.lerp(part, SWING_FROM, SWING_PAST));
        Vec3 way = toward.scale(Math.cos(angle)).add(across.scale(Math.sin(angle) * side));
        return this.spot.add(way.subtract(toward).scale(away));
    }

    private void fire(long now) {
        this.fired = true;
        QueenFight fight = this.attack.fight;
        Vec3 floor = this.attack.ground(this.spot);
        GroundMark mark = new GroundMark(GroundMark.Shape.CIRCLE, floor.x, floor.y, floor.z, (float) this.radius, 0.0F, 0.0F, now, now,
                (int) (this.until - now), 0.0F, -1);
        this.attack.strike(mark, this.hit, null).shaped(this::touches);
        fight.effects().sound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), this.from, 3.0F, 0.9F + this.head.ordinal() * 0.08F);
    }

    private boolean touches(LivingEntity victim) {
        AABB body = victim.getBoundingBox().inflate(this.radius * HIT_SHARE);
        return body.contains(this.from) || body.clip(this.from, this.to).isPresent();
    }
}
