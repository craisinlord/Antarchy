package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class TossAttack extends EmperorAttack {
    private static final double[] FLINGS = {1.5D, 1.95D, 2.4D, 2.85D};
    private static final double[][] SPOTS = {{0.0D, 0.0D}, {4.6D, -1.0D}, {-5.0D, 1.4D}, {1.8D, 3.6D}};
    private static final double[] DARTS = {5.4D, 6.2D, 7.0D, 7.8D};
    private static final double FLIGHT = 1.4D;
    private static final double RADIUS = 1.5D;

    private final List<ScorpionEntity> thrown = new ArrayList<>();

    TossAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.SCORPION_TOSS;
    }

    @Override
    protected void script() {
        this.face(this.aim(this.ground()));
        for (int i = 0; i < FLINGS.length; i++) {
            int number = i;
            float pitch = 0.7F + i * 0.08F;
            this.at(this.commit(FLINGS[i], SMALL_STING_PEAK_SECONDS / pitch), () -> {
                if (this.rider() != null) {
                    this.sound(AntarchySoundEvents.SCORPION_ATTACK.get(), 1.5F, pitch);
                }
            });
            this.at(FLINGS[i], () -> this.fling(number));
            this.at(DARTS[i] - 1.15D, () -> this.send(number));
        }
        this.jab(5.0D, 6.6D);
        this.jab(6.7D, 8.3D);
    }

    @Nullable
    private ScorpionEntity rider() {
        for (ScorpionEntity scorpion : this.small.available()) {
            if (scorpion.getVehicle() == this.boss) {
                return scorpion;
            }
        }
        return null;
    }

    private void fling(int number) {
        ScorpionEntity next = this.rider();
        if (next == null) {
            return;
        }
        Vec3 from = this.ground();
        double angle = this.aim(from);
        Vec3 spot = this.openNear(EmperorFight.local(this.fight.spotOf(this.fight.target()), angle, SPOTS[number][0], SPOTS[number][1]), 3.0D);
        if (spot == null) {
            return;
        }
        this.face(angle);
        double land = FLINGS[number] + FLIGHT;
        EmperorStrike strike = new EmperorStrike(this.circle(spot, RADIUS, FLINGS[number], land, 0.0D), EmperorStrike.Kind.TOSS, null);
        if (this.fight.staysFair(strike.mark)) {
            this.fight.strike(strike);
        }
        this.small.leap(next, spot, this.tick(land), 4.5D, true);
        this.thrown.add(next);
        this.boss.shake(0.15F, 4);
    }

    private void send(int number) {
        if (number < this.thrown.size()) {
            this.dart(this.thrown.get(number), DARTS[number], 1.15D, 7.0D, 0.22D);
        }
    }
}
