package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class Arrival extends AlphaAttack {
    private static final double DIVE_HEIGHT = 26.0D;
    private static final double LOWEST_DIVE = 9.0D;
    private static final double BODY_HEIGHT = 12.3D;
    private static final double RADIUS = 3.6D;
    private static final int DIVE_FROM = 14;
    private static final int LANDS = 36;
    private static final int PLUNGE_LEAD = 12;
    private static final int THREAT_AFTER = 20;
    private static final int[] STAMPS = {3, 7};
    private static final int SCREAM_AT = 44;
    private static final int THREAT_TICKS = 76;

    private final boolean fresh;

    Arrival(AlphaFight fight, boolean fresh) {
        super(fight);
        this.fresh = fresh;
    }

    @Override
    boolean prepare() {
        Vec3 ground = this.boss.position();
        double height = this.fresh ? this.fight.headroom(ground, DIVE_HEIGHT + BODY_HEIGHT) - BODY_HEIGHT : 0.0D;
        this.at(0, () -> this.fight.colony().gather());
        if (height < LOWEST_DIVE) {
            this.threaten(0);
            return true;
        }
        Vec3 high = ground.add(0.0D, height, 0.0D);
        this.act(0, MantisAction.DIVE);
        this.at(0, () -> {
            this.boss.appear(high);
            this.fight.glide(MotionPath.from(this.fight.now(), high).to(DIVE_FROM, high, MotionPath.Ease.LINEAR)
                    .to(LANDS, ground, MotionPath.Ease.IN).build());
            this.fight.circle(ground, RADIUS, this.fight.now(), this.time(LANDS), this.fight.damage(0.9D), 1.0D).unmarked();
            this.fight.draw(GroundMark.shadow(ground, RADIUS, 0.5D, this.fight.now(), this.time(LANDS), -1));
        });
        this.each(0, LANDS, tick -> {
            this.fight.faceFoe(8.0F);
            if (tick > DIVE_FROM && tick % 4 == 0) {
                this.fight.effects().wash(ground);
            }
        });
        this.act(LANDS - PLUNGE_LEAD, MantisAction.PLUNGE);
        this.at(LANDS, () -> {
            this.boss.stay();
            this.fight.effects().boom(ground, 3.2D);
            this.fight.shake(ground, 1.1F, 18);
        });
        this.threaten(LANDS + THREAT_AFTER);
        return true;
    }

    private void threaten(int from) {
        this.act(from, MantisAction.THREAT);
        this.stamps(from, STAMPS);
        this.each(from, from + SCREAM_AT, tick -> this.fight.faceFoe(12.0F));
        this.at(from + SCREAM_AT, () -> {
            this.boss.voice(MantisSounds.SCREAM.get(), 3.5F, 30);
            this.fight.effects().ring(this.boss.position(), 5.0D);
            this.fight.shake(this.boss.position(), 0.5F, 24);
        });
        this.at(from + THREAT_TICKS - 1, this.boss::wake);
        this.endAt(from + THREAT_TICKS);
    }
}
