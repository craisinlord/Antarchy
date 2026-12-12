package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class ColonyCall extends AlphaAttack {
    private static final double PULSE_RADIUS = 8.0D;
    private static final double PULSE_DAMAGE = 0.5D;
    private static final int SCREAM_AT = 11;
    private static final int PULSE_AT = 44;
    private static final int LENGTH = 64;
    private static final int FIGHT_TICKS = 180;

    private final boolean pulses;

    ColonyCall(AlphaFight fight, boolean pulses) {
        super(fight);
        this.pulses = pulses;
    }

    @Override
    boolean prepare() {
        this.act(0, MantisAction.THREAT);
        this.each(0, 10, tick -> this.fight.faceFoe(12.0F));
        this.at(SCREAM_AT, () -> {
            this.boss.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 3.0F, 0.5F);
            this.fight.effects().ring(this.boss.position(), 6.0D);
            this.fight.shake(this.boss.position(), 0.5F, 34);
            this.fight.colony().call();
        });
        this.at(SCREAM_AT + 14, () -> this.boss.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 2.4F, 0.65F));
        if (this.pulses) {
            this.at(2, this::pulse);
        }
        this.at(LENGTH - 1, () -> this.fight.colony().letFight(FIGHT_TICKS));
        this.endAt(LENGTH);
        return true;
    }

    private void pulse() {
        Vec3 at = this.boss.position();
        GroundMark mark = GroundMark.circle(at, PULSE_RADIUS, this.fight.now(), this.time(PULSE_AT));
        this.fight.strike(mark, this.fight.damage(PULSE_DAMAGE), 1.6D, null);
        this.at(PULSE_AT, () -> {
            GlimmerEchoes.ring(this.fight.level(), at, PULSE_RADIUS, 48);
            this.boss.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.7F);
        });
    }
}
