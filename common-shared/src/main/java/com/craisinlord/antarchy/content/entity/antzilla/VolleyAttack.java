package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class VolleyAttack extends AntzillaAttack {
    static final double ARMS_UP = 4.3D;
    static final double BIG_SHOT = 5.2D;
    private static final double[] SHOTS = {1.1D, 1.6D, 2.1D, 2.6D, 3.1D, 3.6D};
    private static final double FLIGHT = 0.95D;
    private static final double FIRST_FLIGHT = 1.1D;
    private static final int PACE_TICKS = 5;
    private static final double MOST_LEAD = 4.0D;
    private static final double SHOT_RADIUS = 2.0D;
    private static final double ACID_RADIUS = 2.5D;
    private static final double ACID_SECONDS = 3.0D;
    private static final int FIRST_LEADING_SHOT = 3;
    private static final double BIG_RADIUS = 6.0D;
    private static final double BIG_SHOW = 4.5D;
    private static final double BIG_LANDS = 6.4D;
    private static final double SMALL_ENDS = 4.8D;
    private static final double STOPPED_ENDS = 0.6D;
    private static final double TURN_TO_CHARGE = 3.9D;
    private static final double STRAFE = 6.0D;
    private static final float STOP_SHARE = 0.03F;
    private static final double TIP_AHEAD = 9.6D;
    private static final double TIP_UP = 10.8D;
    private static final double TIP_RIGHT = 2.3D;
    private static final double BIG_AHEAD = 8.2D;
    private static final double BIG_UP = 12.7D;

    private final boolean endsInCharge;
    private final boolean acid;
    @Nullable
    private AntzillaStrike bigShot;
    private float chestDamage;
    private boolean stopped;
    private final Vec3[] paces = new Vec3[PACE_TICKS + 1];
    private int paced;

    VolleyAttack(AntzillaFight fight, boolean endsInCharge) {
        super(fight);
        this.endsInCharge = endsInCharge;
        this.acid = fight.feeding().keeps(AntzillaCharge.CLAWS);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.VOLLEY;
    }

    @Override
    protected void script() {
        this.track();
        this.at(0.8D, this::strafe);
        for (int i = 0; i < SHOTS.length; i++) {
            AntzillaPart claw = i % 2 == 0 ? AntzillaPart.LEFT_CLAW : AntzillaPart.RIGHT_CLAW;
            double fired = SHOTS[i];
            float pitch = claw == AntzillaPart.LEFT_CLAW ? 1.2F : 0.9F;
            double flight = i == 0 ? FIRST_FLIGHT : FLIGHT;
            boolean leads = claw == AntzillaPart.RIGHT_CLAW && i >= FIRST_LEADING_SHOT;
            this.at(fired, () -> this.shoot(claw, leads, fired, flight, pitch));
        }
        if (this.endsInCharge) {
            this.at(TURN_TO_CHARGE, () -> {
                this.fight.startNext(new ChargeAttack(this.fight, false, 1.0D));
                this.finishNow();
            });
        } else if (!this.fight.feeding().feasting() && this.boss.hasClaw(AntzillaPart.LEFT_CLAW) && this.boss.hasClaw(AntzillaPart.RIGHT_CLAW)) {
            this.at(BIG_SHOW, this::markBigShot);
            this.at(BIG_SHOT, this::fireBigShot);
        } else {
            this.until(SMALL_ENDS);
        }
    }

    private void strafe() {
        Vec3 here = this.ground();
        double facing = this.boss.facingAngle();
        double side = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        double sideways = facing + side * Math.PI * 0.5D;
        if (this.fight.ground().reach(here, sideways, STRAFE, this.boss.home(), this.boss.courtRadius()) < STRAFE * 0.5D) {
            sideways = facing - side * Math.PI * 0.5D;
        }
        this.glide(0.8D, 3.8D, this.fight.advance(here, sideways, STRAFE), MotionPath.Ease.SMOOTH);
    }

    private Vec3 clawTip(AntzillaPart claw) {
        double right = claw == AntzillaPart.RIGHT_CLAW ? TIP_RIGHT : -TIP_RIGHT;
        return AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), right, TIP_AHEAD).add(0.0D, TIP_UP, 0.0D);
    }

    @Override
    protected void everyTick(long now) {
        LivingEntity quarry = this.quarry();
        if (quarry != null) {
            this.paces[this.paced++ % this.paces.length] = quarry.position();
        }
    }

    private Vec3 aimed(LivingEntity quarry, boolean leads, double flight) {
        Vec3 now = quarry.position();
        if (!leads || this.paced <= PACE_TICKS) {
            return now;
        }
        Vec3 before = this.paces[(this.paced - 1 - PACE_TICKS) % this.paces.length];
        Vec3 lead = new Vec3(now.x - before.x, 0.0D, now.z - before.z).scale(flight * AntzillaFight.TICKS / PACE_TICKS);
        if (lead.length() > MOST_LEAD) {
            lead = lead.normalize().scale(MOST_LEAD);
        }
        return now.add(lead);
    }

    private void shoot(AntzillaPart claw, boolean leads, double fired, double flight, float pitch) {
        Vec3 tip = this.clawTip(claw);
        if (!this.boss.hasClaw(claw)) {
            this.sound(AntzillaSounds.FIZZ.get(), 1.5F, 1.0F);
            this.fight.effects().send(AntzillaEffects.smoke(), tip, 10, 0.4D, 0.4D, 0.02D);
            return;
        }
        LivingEntity quarry = this.quarry();
        if (quarry == null) {
            return;
        }
        Vec3 landing = this.fight.onFloor(this.aimed(quarry, leads, flight));
        this.sound(AntzillaSounds.POP.get(), 2.0F, pitch);
        this.fight.effects().star(tip, 1.8D);
        this.fight.addProp(AntzillaMissileEntity.shot(this.fight.level(), AntzillaMissileEntity.Kind.SHOT, tip, landing, this.span(flight)));
        double radius = this.acid ? ACID_RADIUS : SHOT_RADIUS;
        GroundMark mark = this.circle(landing, radius, fired, fired + flight, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.SHOT, () -> {
            this.fight.effects().blast(landing, radius);
            if (this.acid) {
                this.fight.effects().acidSplash(landing);
                this.fight.strays().pool(landing, radius, this.tick(fired + flight), ACID_SECONDS);
            }
        }).unmarked());
    }

    private void markBigShot() {
        LivingEntity quarry = this.quarry();
        if (quarry == null || this.stopped) {
            return;
        }
        this.sound(AntzillaSounds.INHALE.get(), 2.5F, 1.0F);
        Vec3 landing = this.fight.onFloor(quarry.position());
        GroundMark mark = this.circle(landing, BIG_RADIUS, BIG_SHOW, BIG_LANDS, 0.0D);
        this.bigShot = new AntzillaStrike(mark, AntzillaStrike.Kind.BIG_SHOT, () -> {
            this.boss.shake(0.4F, 10);
            this.sound(AntzillaSounds.LAND.get(), 3.0F, 0.85F);
            this.fight.effects().blast(landing, BIG_RADIUS);
        });
        this.fight.strike(this.bigShot);
    }

    private void fireBigShot() {
        if (this.bigShot == null || this.stopped) {
            return;
        }
        this.sound(AntzillaSounds.POP.get(), 3.0F, 0.5F);
        Vec3 from = AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), 0.0D, BIG_AHEAD).add(0.0D, BIG_UP, 0.0D);
        this.fight.effects().star(from, 4.0D);
        this.fight.addProp(AntzillaMissileEntity.shot(this.fight.level(), AntzillaMissileEntity.Kind.BIG_SHOT, from, this.bigShot.mark.center(),
                this.span(BIG_LANDS - BIG_SHOT)));
    }

    @Override
    void partHit(String hitPart, float amount) {
        if (this.stopped || !"chest".equals(hitPart) || this.boss.openingNow() != AntzillaAction.Opening.CHEST) {
            return;
        }
        this.chestDamage += amount;
        if (this.chestDamage >= this.boss.getMaxHealth() * STOP_SHARE) {
            this.stopped = true;
            this.until(this.time() + STOPPED_ENDS);
            AntzillaStrike shot = this.bigShot;
            this.fight.withdraw(strike -> strike == shot);
            this.sound(AntzillaSounds.FIZZ.get(), 2.5F, 0.9F);
            this.fight.effects().send(AntzillaEffects.smoke(), this.boss.position().add(0.0D, 9.0D, 0.0D), 30, 1.5D, 1.0D, 0.03D);
        }
    }
}
