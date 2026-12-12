package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Swat extends AlphaAttack {
    private static final double RANGE = 5.2D;
    private static final double ARC = 1.0D;
    private static final int HIT = 8;
    private static final int LENGTH = 28;

    Swat(AlphaFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        MantisEntity inTheWay = this.inTheWay();
        if (inTheWay == null) {
            return false;
        }
        this.act(0, MantisAction.SWAT);
        this.each(0, HIT, tick -> this.fight.face(AlphaFight.angleTo(this.boss.position(), inTheWay.position()), 22.0F));
        this.at(HIT, () -> {
            Vec3 at = this.boss.position();
            double angle = AlphaFight.angleTo(at, inTheWay.position());
            this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.4F, 0.8F);
            this.fight.effects().sweep(at, angle, 4.0D, 2);
            if (inTheWay.follower().free()) {
                this.fight.colony().knockAside(inTheWay, angle + (this.fight.random().nextBoolean() ? 0.9D : -0.9D));
            }
        });
        this.endAt(LENGTH);
        return true;
    }

    @Nullable
    private MantisEntity inTheWay() {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            return null;
        }
        Vec3 at = this.boss.position();
        double toward = AlphaFight.angleTo(at, foe.position());
        for (MantisEntity mantis : this.fight.colony().members()) {
            double off = Math.abs(Math.IEEEremainder(AlphaFight.angleTo(at, mantis.position()) - toward, Math.PI * 2.0D));
            if (mantis.follower().free() && off < ARC && AlphaFight.flatDistance(at, mantis.position()) < RANGE) {
                return mantis;
            }
        }
        return null;
    }
}
