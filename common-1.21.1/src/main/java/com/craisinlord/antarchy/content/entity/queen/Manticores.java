package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.Comparator;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Manticores extends QueenHeadAttack {
    private static final double BESIDE = 9.0D;
    private static final double RISE = 1.5D;
    private static final int TEAR_LIFE_TICKS = 240;
    private static final int MOST_AT_ONCE = 2;
    private static final double RING_REACH = 14.0D;

    Manticores(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.room() > 0;
    }

    private int room() {
        int alive = ManticoreEntity.countSummonedBy(this.fight.level(), this.boss.getUUID());
        return Math.min(MOST_AT_ONCE, this.boss.manticoreCap() - alive);
    }

    @Override
    protected void script() {
        LivingEntity furthest = this.fight.foes().stream()
                .max(Comparator.comparingDouble(foe -> foe.distanceToSqr(this.boss)))
                .orElse(this.target);
        Vec3 aim = this.ground(furthest.position());
        Vec3 ringDoor = this.ringDoorNear(aim);
        double side;
        if (ringDoor != null) {
            side = QueenFight.flat(aim, ringDoor).dot(this.across(aim)) >= 0.0D ? 1.0D : -1.0D;
        } else {
            side = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        }
        Vec3 first = ringDoor != null ? ringDoor : this.doorBeside(aim, side);
        Vec3 second = this.doorBeside(aim, -side);
        int room = this.room();
        DimensionalTearEntity one = this.open(first, aim, (room + 1) / 2);
        DimensionalTearEntity two = this.open(second, aim, room / 2);
        one.linkTo(two);
        two.linkTo(one);
        this.fight.level().addFreshEntity(one);
        this.fight.level().addFreshEntity(two);
        this.shoot(0.0D);
        this.until(QueenMove.SHOOT.length());
    }

    private DimensionalTearEntity open(Vec3 door, Vec3 aim, int count) {
        float yaw = (float) -Math.toDegrees(QueenFight.angleTo(door, aim));
        DimensionalTearEntity tear = DimensionalTearEntity.createQueenManticoreTear(this.fight.level(), door, yaw, TEAR_LIFE_TICKS,
                this.boss.getUUID(), count);
        GlimmerEchoes.markSummon(this.boss, tear);
        return tear;
    }

    @Nullable
    private Vec3 ringDoorNear(Vec3 aim) {
        for (QueenTearEntity ringTear : this.fight.ring()) {
            if (ringTear.center().subtract(aim).horizontalDistance() < RING_REACH) {
                return ringTear.center();
            }
        }
        return null;
    }

    private Vec3 across(Vec3 aim) {
        Vec3 toward = QueenFight.flat(this.boss.position(), aim);
        return new Vec3(-toward.z, 0.0D, toward.x);
    }

    private Vec3 doorBeside(Vec3 aim, double side) {
        Vec3 across = this.across(aim);
        Vec3 spot = aim.add(across.scale(BESIDE * side));
        if (!this.fight.onFloor(spot)) {
            spot = aim.add(across.scale(BESIDE * 0.5D * side));
        }
        return this.ground(spot).add(0.0D, RISE * this.up(), 0.0D);
    }
}
