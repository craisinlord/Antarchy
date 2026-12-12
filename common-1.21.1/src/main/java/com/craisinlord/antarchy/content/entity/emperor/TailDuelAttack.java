package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class TailDuelAttack extends EmperorAttack {
    static final double REACH = 8.2D;
    private static final double FASTER = 1.3D;
    private static final double SWEEP_START = 4.1D;
    private static final double SWEEP_END = 4.8D;
    private static final double SWEEP_TELL = 1.4D;
    private static final double[] TRIPLE = {6.5D, 7.4D, 8.3D};
    private static final double[] DARTS = {6.95D, 7.85D};
    private static final double[][] DART_SPOTS = {{8.4D, 5.6D}, {-7.4D, -4.6D}};

    TailDuelAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.TAIL_DUEL;
    }

    @Override
    protected double speed() {
        return super.speed() * FASTER;
    }

    @Override
    protected void script() {
        this.jab(0.4D, 2.0D);
        this.at(SWEEP_START - SWEEP_TELL, this::windUp);
        this.at(SWEEP_START, () -> {
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ATTACK.get(), 2.0F, 0.55F);
            this.boss.shake(0.2F, 8);
        });
        this.at(4.95D, () -> {
            this.track();
            this.boss.rattle();
        });
        for (int i = 0; i < TRIPLE.length; i++) {
            this.jab(i == 0 ? 4.95D : TRIPLE[i - 1] + 0.02D, TRIPLE[i]);
        }
        this.at(4.9D, this::sendHelpers);
    }

    private void windUp() {
        this.hold();
        Vec3 center = this.ground();
        GroundMark mark = GroundMark.sweep(center, REACH, this.boss.facingAngle() + Math.PI, this.fight.now(), this.tick(SWEEP_START),
                (int) (this.tick(SWEEP_END) - this.tick(SWEEP_START)));
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_AMBIENT.get(), 2.0F, 0.6F);
        this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.SWEEP, null));
    }

    private void sendHelpers() {
        List<ScorpionEntity> helpers = this.small.available();
        double angle = this.boss.facingAngle();
        for (int i = 0; i < Math.min(DARTS.length, helpers.size()); i++) {
            Vec3 spot = this.openNear(EmperorFight.local(this.ground(), angle, DART_SPOTS[i][0], DART_SPOTS[i][1]), 5.0D);
            if (spot == null) {
                continue;
            }
            ScorpionEntity helper = helpers.get(i);
            this.small.leap(helper, spot, this.tick(5.6D), 3.0D, false);
            this.dart(helper, DARTS[i], 1.15D, 8.5D, 0.3D);
        }
    }
}
