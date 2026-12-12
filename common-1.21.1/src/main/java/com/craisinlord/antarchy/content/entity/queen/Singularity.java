package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.anthology.gravity.GravityApi;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Singularity extends QueenHeadAttack {
    private static final double TRAVEL = 1.2D;
    private static final double PULL = 4.0D;
    private static final double SHRINK = 2.6D;
    private static final double PULL_RANGE = 20.0D;
    private static final double PULL_SPEED = 2.4D;
    private static final int PULL_EVERY = 5;
    private static final double BURST = 8.0D;
    private static final double RISE = 2.0D;
    private static final float SIZE = 3.0F;
    private static final float SMALLEST = 0.8F;

    @Nullable
    private QueenShellEntity hole;
    private long pullFrom;
    private long pullUntil;

    Singularity(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return QueenMove.WHIP;
    }

    @Override
    protected void script() {
        this.shoot(0.0D);
        double released = QueenMove.WHIP;
        double burst = released + TRAVEL + PULL;
        this.at(released, () -> {
            Vec3 mouth = this.mouth(this.head);
            Vec3 spot = this.aim().add(0.0D, RISE * this.up(), 0.0D);
            QueenShellEntity hole = this.prop(QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.PULL, mouth, SIZE * 0.4F, this.boss));
            long now = this.fight.now();
            hole.follow(MotionPath.from(now, mouth).to(this.tick(released + TRAVEL) - now, spot, MotionPath.Ease.OUT).build());
            hole.resize(SIZE, now, this.tick(released + TRAVEL));
            this.at(burst - SHRINK, () -> hole.resize(SMALLEST, this.fight.now(), this.tick(burst)));
            this.hole = hole;
            this.pullFrom = this.tick(released + TRAVEL);
            this.pullUntil = this.tick(burst);
            this.strike(this.circle(spot, BURST, burst, burst, 0.1D), QueenHit.BURST, () -> {
                this.fight.effects().burst(spot, BURST);
                this.fight.effects().shake(0.8F, 12);
                this.sound(SoundEvents.GENERIC_EXPLODE.value(), spot, 4.0F, 0.6F);
                hole.pop();
            }).tall();
            this.sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, mouth, 2.0F, 0.5F);
        });
        this.until(burst + 0.2D);
    }

    @Override
    protected void everyTick(long now) {
        QueenShellEntity hole = this.hole;
        if (hole == null || hole.isRemoved() || now < this.pullFrom || now >= this.pullUntil || (now - this.pullFrom) % PULL_EVERY != 0) {
            return;
        }
        Vec3 center = hole.center();
        double step = PULL_SPEED * PULL_EVERY / QueenFight.TICKS * 0.5D;
        for (LivingEntity victim : this.fight.foes()) {
            Vec3 offset = center.subtract(victim.position());
            Vec3 flat = new Vec3(offset.x, 0.0D, offset.z);
            double distance = flat.length();
            if (distance > PULL_RANGE || distance < 1.0D) {
                continue;
            }
            Vec3 pull = flat.scale(step / distance);
            GravityApi.setWorldVelocity(victim, GravityApi.getWorldVelocity(victim).add(pull));
            victim.hurtMarked = true;
        }
    }
}
