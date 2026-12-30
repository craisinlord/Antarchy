package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class GrabAttack extends AntzillaAttack {
    static final double SLAM = 5.55D;
    private static final double[] CLICKS = {0.25D, 0.5D};
    private static final double LOCK = 0.6D;
    private static final double HIT = 1.7D;
    private static final double HALF = 2.6D;
    private static final double LENGTH = 16.0D;
    private static final double HELD_BELOW = 0.9D;
    private static final double PLAYER_SLACK = 3.0D;
    private static final float FREE_SHARE = 0.025F;
    private static final float TOO_WIDE = 4.0F;
    private static final int GROWL_TICKS = 18;

    @Nullable
    private LivingEntity held;
    private float clawDamage;

    GrabAttack(AntzillaFight fight) {
        super(fight);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.GRAB;
    }

    @Override
    protected void script() {
        this.track();
        for (double click : CLICKS) {
            this.at(click, () -> this.sound(AntzillaSounds.CLICK.get(), 2.5F, 1.0F));
        }
        this.at(LOCK, this::lunge);
        this.at(HIT + 0.05D, this::caughtOrMissed);
    }

    static boolean canLift(@Nullable LivingEntity victim) {
        return victim != null && victim.getBbWidth() < TOO_WIDE;
    }

    private void lunge() {
        Vec3 from = this.local(0.0D, 3.0D);
        double angle = this.aim(from);
        this.face(angle);
        GroundMark mark = this.lane(from, angle, HALF, LENGTH, LOCK, HIT, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.GRAB, null).unmarked().onHit(victim -> {
            if (this.held == null && canLift(victim)) {
                this.held = victim;
                this.boss.hold(victim);
            }
        }));
    }

    private void caughtOrMissed() {
        this.hold();
        if (this.held == null) {
            return;
        }
        this.show(AntzillaAction.GRAB_CAUGHT);
        this.until(AntzillaAction.GRAB_CAUGHT.length());
        this.sound(AntzillaSounds.ROAR.get(), 1.5F, 1.1F);
        this.at(SLAM, this::slam);
    }

    @Override
    protected void everyTick(long now) {
        LivingEntity victim = this.held;
        if (victim == null) {
            return;
        }
        if (!victim.isAlive() || !this.boss.canTargetEntity(victim)) {
            this.held = null;
            this.boss.hold(null);
            return;
        }
        if (now % GROWL_TICKS == 0) {
            this.sound(AntzillaSounds.GROWL.get(), 2.5F, 0.95F + this.fight.random().nextFloat() * 0.1F);
        }
        Vec3 claw = this.claw(this.time());
        Vec3 at = new Vec3(claw.x, Math.max(this.boss.getY(), claw.y - HELD_BELOW), claw.z);
        if (!(victim instanceof Player) || victim.position().distanceTo(at) > PLAYER_SLACK) {
            victim.teleportTo(at.x, at.y, at.z);
        }
        victim.setDeltaMovement(Vec3.ZERO);
        victim.resetFallDistance();
    }

    private void slam() {
        LivingEntity victim = this.held;
        this.held = null;
        this.boss.hold(null);
        if (victim == null || victim.level() != this.boss.level()) {
            return;
        }
        Vec3 down = this.fight.onFloor(this.claw(SLAM));
        victim.teleportTo(down.x, down.y + 0.1D, down.z);
        this.fight.hit(victim, AntzillaStrike.Kind.GRAB_SLAM, this.boss.position());
        this.boss.shake(0.5F, 10);
        this.sound(AntzillaSounds.THUMP.get(), 3.0F, 0.9F);
        this.fight.effects().slam(down, 3.0D);
    }

    private Vec3 claw(double time) {
        Vec3 offset = AntzillaPose.caughtClaw(time);
        Vec3 flat = AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), offset.z, offset.x);
        return new Vec3(flat.x, this.boss.getY() + offset.y, flat.z);
    }

    @Override
    void partHit(String hitPart, float amount) {
        if (this.held == null || AntzillaPart.hitBy(hitPart) != AntzillaPart.RIGHT_CLAW) {
            return;
        }
        this.clawDamage += amount;
        if (this.clawDamage >= this.boss.getMaxHealth() * FREE_SHARE) {
            this.release();
            this.sound(AntzillaSounds.CRACK.get(), 2.5F, 1.0F);
            this.finishNow();
        }
    }

    private void release() {
        LivingEntity victim = this.held;
        this.held = null;
        this.boss.hold(null);
        if (victim != null) {
            victim.setDeltaMovement(0.0D, 0.2D, 0.0D);
            EntityMotionSync.mark(victim);
        }
    }

    @Override
    protected void stop() {
        this.release();
    }
}
