package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class StompWaltzAttack extends AntzillaAttack {
    private static final double[] STOMPS = {1.42D, 2.72D};
    private static final double[] SIDES = {-8.4D, 8.4D};
    private static final double STOMP_TELL = 1.35D;
    private static final double STOMP_AHEAD = 8.2D;
    private static final double STOMP_RADIUS = 4.0D;
    private static final double STEP = 2.0D;
    private static final double BELLY = 4.95D;
    private static final double BELLY_TELL = 2.9D;
    private static final double BELLY_RADIUS = 13.0D;
    private static final double RING_SPEED = 11.0D;
    private static final double STOMP_RING = 26.0D;
    private static final double BELLY_RING = 34.0D;
    private static final double OPENS = 5.6D;

    private final List<AntzillaStrike> throwers = new ArrayList<>();
    private final List<GroundMark> rings = new ArrayList<>();

    StompWaltzAttack(AntzillaFight fight) {
        super(fight);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.STOMPS;
    }

    @Override
    protected void script() {
        this.track();
        for (int i = 0; i < STOMPS.length; i++) {
            double hit = STOMPS[i];
            double side = SIDES[i];
            this.at(hit - STOMP_TELL, () -> this.stomp(hit, side));
        }
        this.at(BELLY - BELLY_TELL, this::belly);
        this.at(OPENS - 0.05D, () -> {
            if (this.throwers.stream().anyMatch(AntzillaStrike::hitSomeone)) {
                this.boss.shutOpening();
            }
        });
    }

    private void stomp(double hit, double side) {
        Vec3 here = this.ground();
        double angle = this.aim(here);
        this.face(angle);
        Vec3 stepped = this.fight.advance(here, angle, STEP);
        this.glide(hit - 1.1D, hit, stepped, MotionPath.Ease.SMOOTH);
        Vec3 foot = this.fight.onFloor(AntzillaFight.local(stepped, angle, side, STOMP_AHEAD));
        GroundMark mark = this.circle(foot, STOMP_RADIUS, hit - STOMP_TELL, hit, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.STOMP, () -> this.landed(foot, 0.5F)).unmarked());
        this.shockwave(foot, hit, STOMP_RING);
    }

    private void belly() {
        this.sound(AntzillaSounds.ROAR, 2.0F, 1.3F);
        Vec3 center = this.ground();
        GroundMark mark = this.circle(center, BELLY_RADIUS, BELLY - BELLY_TELL, BELLY, 0.0D);
        AntzillaStrike slam = new AntzillaStrike(mark, AntzillaStrike.Kind.BELLY, () -> this.landed(center, 1.0F));
        this.throwers.add(slam);
        this.fight.strike(slam);
        this.shockwave(center, BELLY, BELLY_RING);
    }

    private void shockwave(Vec3 center, double start, double reach) {
        GroundMark ring = this.ring(center, reach, start, RING_SPEED);
        AntzillaStrike wave = new AntzillaStrike(ring, AntzillaStrike.Kind.RING, null);
        this.throwers.add(wave);
        this.rings.add(ring);
        this.fight.strike(wave);
    }

    private void landed(Vec3 at, float strength) {
        this.sound(AntzillaSounds.THUMP, 3.0F, 0.9F - strength * 0.3F);
        this.boss.shake(0.5F * strength + 0.3F, 8);
        this.fight.effects().slam(at, 3.0D + strength * 4.0D);
    }

    @Override
    protected void everyTick(long now) {
        if (now % 4 != 0) {
            return;
        }
        for (GroundMark ring : this.rings) {
            if (ring.live(now)) {
                this.fight.effects().ring(ring.center(), ring.front(now));
            }
        }
    }
}
