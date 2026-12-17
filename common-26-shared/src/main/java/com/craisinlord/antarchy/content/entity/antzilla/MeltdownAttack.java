package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class MeltdownAttack extends AntzillaAttack {
    static final double RADIUS = 31.0D;
    private static final double BLAST = 7.0D;
    private static final double CHARGES = 0.8D;

    private Vec3 center;

    MeltdownAttack(AntzillaFight fight) {
        super(fight);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.MELTDOWN;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.hold();
        Vec3 center = this.ground();
        GroundMark mark = this.circle(center, RADIUS, 0.0D, BLAST, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.MELTDOWN, null));
        this.boss.shake(0.2F, this.span(BLAST));
        double beat = 0.0D;
        double gap = 0.9D;
        while (beat < BLAST - 0.2D) {
            float pitch = 0.8F + (float) (beat / BLAST) * 0.6F;
            this.at(beat, () -> this.sound(AntzillaSounds.HEARTBEAT.get(), 4.0F, pitch));
            beat += gap;
            gap = Math.max(0.25D, gap * 0.85D);
        }
        this.center = center;
        this.at(CHARGES, () -> this.fight.effects().meltdownCharge(this.boss, center));
    }

    private void explode() {
        this.sound(AntzillaSounds.MELTDOWN.get(), 8.0F, 1.0F);
        this.sound(SoundEvents.GENERIC_EXPLODE.value(), 8.0F, 0.5F);
        this.sound(SoundEvents.WARDEN_SONIC_BOOM, 6.0F, 0.6F);
        this.boss.shake(2.0F, 40);
        this.fight.effects().meltdown(this.center, RADIUS);
    }

    @Override
    protected void stop() {
        if (this.ranToEnd()) {
            this.explode();
            this.boss.meltdownOver();
        } else {
            this.fight.effects().meltdownCutOff(this.boss);
            this.boss.meltdownCutOff();
        }
    }
}
