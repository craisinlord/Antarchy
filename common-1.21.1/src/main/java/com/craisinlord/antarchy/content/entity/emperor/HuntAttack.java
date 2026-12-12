package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class HuntAttack extends EmperorAttack {
    private static final double[] LINES = {4.2D, 5.4D, 6.6D, 7.8D};
    private static final double[] SPITS = {5.9D, 8.3D};
    private static final double TELL = 1.3D;
    private static final double WIDE = 9.0D;
    private static final double LENGTH = 15.0D;
    private static final double VENOM_HOLD = 2.4D;

    private final LivingEntity victim;
    private final List<ScorpionEntity> sent = new ArrayList<>();

    HuntAttack(EmperorFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.HUNT;
    }

    @Override
    protected void script() {
        this.face(EmperorFight.angleTo(this.ground(), this.prey().position()));
        this.at(1.15D, () -> {
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 1.4F, 1.15F);
            this.boss.shake(0.2F, 5);
        });
        for (int i = 0; i < LINES.length; i++) {
            int number = i;
            this.at(1.1D + i * 0.12D, () -> this.leapRound(number));
            this.at(LINES[i] - TELL - 0.5D, () -> this.lineUp(number));
            this.at(LINES[i] - TELL, () -> this.cross(number));
        }
        for (double land : SPITS) {
            this.at(land - 1.4D, () -> {
                double angle = EmperorFight.angleTo(this.ground(), this.prey().position());
                this.face(angle);
                SpitGlob.launch(this, this.fight.spotOf(this.prey()), angle, SpitAttack.POOL_RADIUS, land, 1.4D, 2.0D);
            });
        }
    }

    private LivingEntity prey() {
        if (this.boss.canTargetEntity(this.victim)) {
            return this.victim;
        }
        LivingEntity other = this.fight.target();
        return other == null ? this.victim : other;
    }

    private Vec3 flank(int number, double back) {
        Vec3 spot = this.fight.spotOf(this.prey());
        double angle = EmperorFight.angleTo(this.ground(), spot);
        double across = angle - Math.PI / 2.0D * (number % 2 == 0 ? -1.0D : 1.0D);
        Vec3 level = EmperorFight.off(spot, angle, back);
        return this.fight.onFloor(EmperorFight.off(level, across, this.fight.run(level, across, WIDE)));
    }

    private void leapRound(int number) {
        List<ScorpionEntity> helpers = this.small.available();
        helpers.removeAll(this.sent);
        if (helpers.isEmpty()) {
            return;
        }
        ScorpionEntity scorpion = helpers.getFirst();
        this.sent.add(scorpion);
        this.small.leap(scorpion, this.flank(number, number < 2 ? -1.6D : -4.0D), this.tick(2.5D + number * 0.12D), 4.0D, false);
    }

    private void lineUp(int number) {
        if (number < this.sent.size() && this.small.ready(this.sent.get(number))) {
            this.small.scuttle(this.sent.get(number), this.flank(number, 0.3D), this.fight.now(), this.tick(LINES[number] - TELL));
        }
    }

    private void cross(int number) {
        if (number >= this.sent.size() || !this.small.ready(this.sent.get(number))) {
            return;
        }
        ScorpionEntity scorpion = this.sent.get(number);
        double angle = EmperorFight.angleTo(scorpion.position(), this.prey().position());
        this.small.dart(scorpion, angle, LENGTH, this.tick(LINES[number]), this.span(0.5D), this.span(VENOM_HOLD), true, null);
    }
}
