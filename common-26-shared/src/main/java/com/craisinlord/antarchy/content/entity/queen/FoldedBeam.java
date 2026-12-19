package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FoldedBeam extends QueenHeadAttack {
    private static final double FIRE = 1.5D;
    private static final double HOLD = 0.35D;
    private static final double NEAR_TEAR = 3.5D;
    private static final double EXIT_DISTANCE = 7.0D;
    private static final double EXIT_RISE = 2.2D;
    private static final double PAST = 30.0D;
    private static final double LANE_HALF = 1.0D;
    private static final double ALIGNED = Math.cos(Math.toRadians(45.0D));
    private static final double SMALLEST_TURN = Math.toRadians(35.0D);
    private static final double LARGEST_TURN = Math.toRadians(110.0D);
    private static final double RING_NEAREST = 5.0D;
    private static final double RING_FURTHEST = 12.0D;
    private static final double STEP_IN = 1.6D;
    private static final int WAY_BACK_TICKS = 40;
    private static final int OPENING_TICKS = 60;
    private static final double BESIDE_HEAD = 2.0D;

    @Nullable
    private QueenTearEntity exit;
    private long backFrom;
    private long backUntil;

    FoldedBeam(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    protected void script() {
        Vec3 aim = this.aim();
        Vec3 near = this.mouth(this.head).add(this.fight.forward().scale(NEAR_TEAR));
        this.prop(QueenTearEntity.open(this.fight.level(), near, QueenFight.angleTo(this.boss.position(), near),
                QueenTearEntity.Size.NORMAL, this.span(FIRE + HOLD + 0.3D)));
        int dodge = this.fight.habits().lastDodge(this.target);
        Vec3 behind = dodge == 0 ? null : QueenHabits.across(this.boss.position(), aim).scale(-dodge);
        QueenTearEntity ringTear = this.ringTearNear(aim, behind);
        Vec3 from;
        if (ringTear != null) {
            from = ringTear.center();
            ringTear.glow(this.fight.now(), this.tick(FIRE + HOLD));
            this.exit = ringTear;
        } else {
            double angle;
            if (behind != null) {
                angle = QueenFight.angleTo(Vec3.ZERO, behind);
            } else {
                double turn = Mth.lerp(this.fight.random().nextDouble(), SMALLEST_TURN, LARGEST_TURN) * (this.fight.random().nextBoolean() ? 1.0D : -1.0D);
                angle = QueenFight.angleTo(aim, this.boss.position()) + turn;
            }
            from = this.ground(aim.add(QueenFight.heading(angle).scale(EXIT_DISTANCE))).add(0.0D, EXIT_RISE * this.up(), 0.0D);
            this.exit = this.prop(QueenTearEntity.open(this.fight.level(), from, QueenFight.angleTo(from, aim), QueenTearEntity.Size.NORMAL,
                    this.span(FIRE + HOLD) + WAY_BACK_TICKS + 10));
        }
        Vec3 toward = QueenFight.flat(from, aim);
        Vec3 end = aim.add(toward.scale(PAST)).add(0.0D, 0.6D * this.up(), 0.0D);
        if (!this.beam(from, end, LANE_HALF, 0.0D, FIRE, HOLD, this.head, QueenHit.FOLD)) {
            if (ringTear == null) {
                this.exit.shut();
            }
            this.until(0.3D);
            return;
        }
        this.exit.glow(this.fight.now(), this.tick(FIRE));
        QueenCagePlates plates = this.fight.plates();
        if (plates != null) {
            int plate = plates.cage().plateNear(from.x, from.z);
            if (plates.showing(plate) == null) {
                plates.show(plate, QueenCagePlates.Rune.TEAR, this.fight.now(), this.tick(FIRE + HOLD) + WAY_BACK_TICKS);
            }
        }
        this.sound(SoundEvents.BEACON_POWER_SELECT, from, 2.0F, 1.3F);
        this.move(QueenMove.PORTAL, FIRE - QueenMove.PORTAL_SHOT);
        this.at(FIRE, () -> this.sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), from, 2.0F, 1.2F));
        this.at(FIRE + HOLD, () -> {
            if (this.exit != null && !this.exit.isRemoved()) {
                this.backFrom = this.fight.now();
                this.backUntil = this.backFrom + WAY_BACK_TICKS;
                this.exit.gold(this.backFrom, this.backUntil);
            }
        });
        this.until(FIRE + HOLD + 0.1D);
    }

    @Nullable
    private QueenTearEntity ringTearNear(Vec3 aim, @Nullable Vec3 behind) {
        QueenTearEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (QueenTearEntity tear : this.fight.ring()) {
            if (this.fight.upAt(tear.center()) != this.up()) {
                continue;
            }
            double distance = tear.center().subtract(aim).horizontalDistance();
            if (behind != null && QueenFight.flat(aim, tear.center()).dot(behind) < ALIGNED) {
                continue;
            }
            if (distance >= RING_NEAREST && distance <= RING_FURTHEST && distance < bestDistance) {
                best = tear;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Override
    protected void stop() {
        super.stop();
        if (this.exit != null && this.backUntil > this.fight.now()) {
            this.release(this.exit);
            this.fight.watchWayBack(this.exit, this.head, this.backUntil);
        }
    }

    static void stepThrough(QueenFight fight, QueenTearEntity tear, QueenHead head) {
        Vec3 door = tear.center();
        for (Player player : fight.level().getEntitiesOfClass(Player.class, tear.getBoundingBox().inflate(STEP_IN))) {
            if (!fight.boss().canTargetEntity(player) || player.isPassenger() || player.getBoundingBox().getCenter().distanceTo(door) > STEP_IN) {
                continue;
            }
            Vec3 beside = fight.mouth(head).add(fight.forward().scale(-BESIDE_HEAD)).add(fight.right().scale(head.side() * BESIDE_HEAD));
            if (fight.cage() != null) {
                QueenCagePlates.putOnSide(player, fight.upAt(beside) < 0.0D);
            }
            player.teleportTo(beside.x, beside.y, beside.z);
            player.resetFallDistance();
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, OPENING_TICKS, 0, false, false, true));
            fight.boss().open(QueenOpening.of(head), fight.now() + OPENING_TICKS);
            fight.effects().sound(AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), beside, 2.0F, 1.0F);
            tear.shut();
            return;
        }
    }
}
