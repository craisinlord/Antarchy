package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BodyDrop extends QueenBodyAttack {
    private static final double RISE = 13.0D;
    private static final double LIFTED = 0.8D;
    private static final double LOCK = 1.6D;
    private static final double HANG = 2.0D;
    private static final double LAND = 2.3D;
    private static final double RADIUS = 6.0D;
    private static final double REACH = 40.0D;
    private static final double SHADOW = 7.0D;

    BodyDrop(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    boolean fits() {
        return super.fits() && this.target.distanceTo(this.boss) < REACH;
    }

    @Override
    protected void script() {
        Vec3 start = this.boss.position();
        Vec3 lift = new Vec3(0.0D, RISE * this.up(), 0.0D);
        this.boss.setFlying(true);
        this.play(QueenTrack.BODY, QueenMove.GUST, 0.0D);
        this.glide(0.0D, LIFTED, start.add(lift), MotionPath.Ease.OUT);
        this.sound(AntarchySoundEvents.QUEEN_FLY_LOOP.get(), start, 3.0F, 1.0F);
        this.at(LIFTED, () -> this.glide(LIFTED, LOCK, this.fight.landing(this.aim()).add(lift), MotionPath.Ease.SMOOTH));
        this.at(LOCK, () -> {
            Vec3 landing = this.fight.landing(this.boss.position());
            GroundMark shadow = GroundMark.shadow(landing, SHADOW, SHADOW, this.fight.now(), this.tick(LAND), -1);
            this.fight.display(shadow);
            this.strike(this.circle(landing, RADIUS, LAND, LAND, 0.1D), QueenHit.DROP, () -> this.landed(landing)).tall();
            this.at(HANG, () -> this.glide(HANG, LAND, landing, MotionPath.Ease.IN));
            this.at(LAND - QueenMove.SLAM, () -> this.play(QueenTrack.BODY, QueenMove.STOMP, LAND - QueenMove.SLAM));
        });
        this.until(LAND + QueenMove.STOMP.length() - QueenMove.SLAM);
    }

    private void landed(Vec3 landing) {
        this.boss.setFlying(false);
        this.fight.effects().crash(landing, RADIUS);
        this.fight.effects().shake(1.2F, 14);
        this.sound(SoundEvents.GENERIC_EXPLODE.value(), landing, 4.0F, 0.5F);
    }
}
