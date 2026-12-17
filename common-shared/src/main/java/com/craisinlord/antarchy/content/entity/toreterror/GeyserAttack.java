package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class GeyserAttack extends ToreterrorAttack {
    private static final int[] STRIKES = {49, 75, 101};
    private static final int[] TELLS = {24, 19, 19};
    private static final double[][] ODD_RINGS = {{4.5D, 9.0D}, {13.5D, 18.0D}};
    private static final double[][] EVEN_RINGS = {{0.0D, 4.5D}, {9.0D, 13.5D}, {18.0D, 22.5D}};
    private static final double GEYSER_SPACING = 7.0D;
    private static final int MIN_GEYSERS = 3;
    private static final double CENTER_RADIUS = 2.7D;

    GeyserAttack(ToreterrorFight fight) {
        super(fight);
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.PUMP;
    }

    @Override
    protected void step(int tick) {
        if (tick == 0) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_HURT.get(), 2.5F, 0.6F);
        }
        if (tick == 18) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_CLANK.get(), 2.0F, 0.6F);
            this.fight.effects().dust(this.ground(), 1.8D);
            this.boss.shake(0.2F, 20);
        }
        if (between(tick, 6, 23)) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.fight.lookSpot()) + Math.PI, 14.0F);
        }
        for (int i = 0; i < STRIKES.length; i++) {
            if (tick == STRIKES[i] - TELLS[i]) {
                this.mark(i);
            }
            if (tick == STRIKES[i] - 20) {
                this.boss.sound(AntarchySoundEvents.TORETERROR_RUMBLE.get(), 2.5F, 1.0F + i * 0.12F);
            }
        }
        if (tick == 111) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_CLANK.get(), 2.0F, 0.7F);
        }
    }

    private void mark(int beat) {
        double[][] rings = beat == 1 ? EVEN_RINGS : ODD_RINGS;
        Vec3 center = this.ground();
        long strike = this.at(STRIKES[beat]);
        for (int i = 0; i < rings.length; i++) {
            double inner = rings[i][0];
            double outer = rings[i][1];
            boolean loud = i == 0;
            GroundMark mark = inner <= 0.0D ? GroundMark.circle(center, outer, this.fight.now(), strike)
                    : GroundMark.band(center, inner, outer, this.fight.now(), strike);
            this.fight.strike(new ToreterrorStrike(mark, ToreterrorStrike.Source.WATER, ToreterrorDamage.GEYSER.amount(),
                    0.4D, 0.0D, () -> this.erupt(center, inner, outer, beat, loud)));
        }
    }

    private void erupt(Vec3 center, double inner, double outer, int beat, boolean loud) {
        RandomSource random = this.fight.random();
        if (loud) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_SPLASH.get(), 2.8F, 0.75F + beat * 0.12F);
            this.boss.sound(AntarchySoundEvents.WATER_CANNON_FIRE.get(), 2.0F, 0.6F + beat * 0.1F);
            this.boss.shake(0.45F, 8);
        }
        double middle = inner <= 0.0D ? CENTER_RADIUS : (inner + outer) * 0.5D;
        int count = Math.max(MIN_GEYSERS, (int) Math.round(middle * Math.PI * 2.0D / GEYSER_SPACING));
        double turn = random.nextDouble() * Math.PI;
        for (int i = 0; i < count; i++) {
            double angle = turn + (i + random.nextDouble() * 0.3D) / count * Math.PI * 2.0D;
            double distance = middle + (random.nextDouble() - 0.5D) * (inner <= 0.0D ? 0.6D : 1.2D);
            this.geyser(center.x + Math.sin(angle) * distance, center.z + Math.cos(angle) * distance, loud && i == 0);
        }
    }

    private void geyser(double x, double z, boolean full) {
        if (this.fight.floor().open(x, z)) {
            this.fight.effects().geyser(this.fight.floor().onGround(x, z), full);
        }
    }
}
