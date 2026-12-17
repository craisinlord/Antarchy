package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Pounce extends AlphaAttack {
    private static final double FARTHEST = 26.0D;
    private static final double RADIUS = 2.9D;
    private static final double SHADOW_STARTS = 1.2D;
    private static final double LEAP_HEIGHT = 22.0D;
    private static final double LOWEST_LEAP = 7.0D;
    private static final double BODY_HEIGHT = 12.3D;
    private static final float TURN = 16.0F;
    private static final int CROUCH = 20;
    private static final int LAUNCH = CROUCH + 6;
    private static final int RISE_TICKS = 12;
    private static final int LOCK = 44;
    private static final int TELL = 24;
    private static final int PLUNGE_LEAD = 12;
    private static final int FALL_TICKS = 6;

    private double height;
    @Nullable
    private GroundMark shadow;

    Pounce(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || !this.boss.hasLineOfSight(foe)
                || AlphaFight.flatDistance(foe.position(), this.boss.position()) > FARTHEST) {
            return false;
        }
        double most = BODY_HEIGHT + LEAP_HEIGHT;
        double open = Math.min(this.fight.headroom(this.boss.position(), most), this.fight.headroom(this.fight.footing(foe), most)) - BODY_HEIGHT;
        if (open < LOWEST_LEAP) {
            return false;
        }
        this.height = open;
        this.rock(0, CROUCH);
        this.act(CROUCH, MantisAction.LEAP);
        this.each(0, LOCK, tick -> this.fight.faceFoe(TURN));
        this.at(LAUNCH, this::leap);
        this.at(LAUNCH + 4, this::showShadow);
        this.each(LAUNCH + RISE_TICKS, LOCK, tick -> {
            LivingEntity under = this.fight.foe();
            if (tick % 2 == 0 && under != null) {
                this.hoverOver(this.fight.footing(under), 4);
            }
        });
        this.at(LOCK, this::lock);
        return true;
    }

    private void leap() {
        Vec3 from = this.boss.position();
        this.fight.effects().dust(from, 1.8D);
        this.boss.sound(MantisSounds.WING_BURST.get(), 2.5F, 1.0F);
        this.fight.glide(MotionPath.from(this.fight.now(), from).to(RISE_TICKS, from.add(0.0D, this.height, 0.0D), MotionPath.Ease.OUT).build());
    }

    private void showShadow() {
        LivingEntity foe = this.fight.foe();
        if (foe != null) {
            this.shadow = GroundMark.shadow(this.fight.footing(foe), SHADOW_STARTS, RADIUS, this.fight.now(), this.time(LOCK), foe.getId());
            this.fight.draw(this.shadow);
        }
    }

    private void hoverOver(Vec3 ground, int ticks) {
        this.fight.glide(MotionPath.from(this.fight.now(), this.boss.position())
                .to(ticks, ground.add(0.0D, this.height, 0.0D), MotionPath.Ease.LINEAR).build());
    }

    private void lock() {
        this.fight.erase(this.shadow);
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            this.endAt(this.tick());
            return;
        }
        this.fight.lookAgain();
        Vec3 center = this.fight.footing(foe);
        int tell = this.fight.fairTell(TELL, ticks -> new GroundMark[]{
                GroundMark.circle(center, RADIUS, this.fight.now(), this.fight.now() + ticks)});
        if (tell < 0) {
            this.endAt(this.tick() + 2);
            return;
        }
        int strike = this.tick() + tell;
        this.fight.circle(center, RADIUS, this.fight.now(), this.time(strike), this.fight.damage(1.0D), 0.9D).unmarked();
        this.fight.draw(GroundMark.shadow(center, RADIUS, RADIUS, this.fight.now(), this.time(strike), -1));
        this.boss.soundAt(center, MantisSounds.LOCK.get(), 1.6F, 0.9F);
        this.hoverOver(center, 6);
        this.act(strike - PLUNGE_LEAD, MantisAction.PLUNGE);
        this.at(strike - FALL_TICKS, () -> this.fight.glide(MotionPath.from(this.fight.now(), this.boss.position())
                .to(FALL_TICKS, center, MotionPath.Ease.IN).build()));
        this.at(strike, () -> {
            this.boss.stay();
            this.fight.effects().boom(center, 2.4D);
            this.fight.shake(center, 0.7F, 14);
        });
        this.at(strike + 2, () -> {
            LivingEntity near = this.fight.foe();
            if (near != null && AlphaFight.flatDistance(near.position(), this.boss.position()) < XCut.RANGE) {
                this.turnInto(new XCut(this.fight, XCut.Kind.QUICK));
            }
        });
        this.endAt(strike + 22);
    }
}
