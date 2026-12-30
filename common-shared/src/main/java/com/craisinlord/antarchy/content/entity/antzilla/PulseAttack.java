package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class PulseAttack extends AntzillaAttack {
    static final double[] REACH = {12.0D, 18.0D, 24.0D};
    static final double FIRST = 2.6D;
    static final double GAP = 1.6D;
    private static final double SETTLES = 0.8D;
    private static final double[] GROWLS = {0.2D, 0.9D, 1.5D, 2.0D};

    private final int waves;
    private Vec3 center = Vec3.ZERO;

    PulseAttack(AntzillaFight fight, int waves) {
        super(fight);
        this.waves = Math.max(1, Math.min(REACH.length, waves));
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.PULSE;
    }

    @Override
    protected void script() {
        this.hold();
        this.center = this.ground();
        for (int i = 0; i < GROWLS.length; i++) {
            float pitch = 0.7F + i * 0.2F;
            this.at(GROWLS[i], () -> this.sound(AntzillaSounds.GROWL.get(), 4.0F, pitch));
        }
        this.boss.shake(0.15F, this.span(FIRST));
        this.warn(0, 0.0D);
        for (int i = 0; i < this.waves; i++) {
            int wave = i;
            this.at(bursts(wave), () -> this.burst(wave));
        }
        this.until(bursts(this.waves - 1) + SETTLES);
    }

    static double bursts(int wave) {
        return FIRST + GAP * wave;
    }

    private void warn(int wave, double from) {
        GroundMark mark = this.circle(this.center, REACH[wave], from, bursts(wave), 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.PULSE, null));
    }

    private void burst(int wave) {
        this.sound(AntzillaSounds.ROAR.get(), 5.0F, 1.25F - wave * 0.15F);
        this.sound(SoundEvents.WARDEN_SONIC_BOOM, 5.0F, 1.2F - wave * 0.2F);
        this.boss.shake(0.7F + wave * 0.3F, 14);
        this.fight.effects().pulse(this.center, REACH[wave]);
        if (wave + 1 < this.waves) {
            this.warn(wave + 1, bursts(wave));
        }
    }
}
