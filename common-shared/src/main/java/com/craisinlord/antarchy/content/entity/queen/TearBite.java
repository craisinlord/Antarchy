package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class TearBite extends QueenHeadAttack {
    private static final double TELL = 1.2D;
    private static final double TEAR_OFFSET = 2.8D;
    private static final double TEAR_RISE = 1.6D;
    private static final double JAW_RADIUS = 1.8D;
    private static final double MOUTH_TEAR_AHEAD = 2.5D;

    TearBite(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    protected void script() {
        Vec3 led = this.aim().add(this.fight.habits().lead(this.target, this.span(TELL), this.fight.chooser().taught()));
        Vec3 aim = this.onFloor(led) ? this.ground(led) : this.aim();
        Vec3 mouth = this.mouth(this.head);
        double side = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        Vec3 toward = QueenFight.flat(this.boss.position(), aim);
        Vec3 across = new Vec3(-toward.z, 0.0D, toward.x).scale(side);
        Vec3 exit = aim.add(across.scale(TEAR_OFFSET)).add(0.0D, TEAR_RISE * this.up(), 0.0D);
        int life = this.span(TELL + 0.5D);
        double rake = TELL - QueenMove.TEAR_SNAP + QueenMove.TEAR_RAKE;
        this.at(rake, () -> this.prop(QueenTearEntity.open(this.fight.level(), mouth.add(this.fight.forward().scale(MOUTH_TEAR_AHEAD)),
                QueenFight.angleTo(this.boss.position(), aim), QueenTearEntity.Size.SMALL, this.span(TELL + 0.5D - rake))));
        this.prop(QueenTearEntity.open(this.fight.level(), exit, QueenFight.angleTo(exit, aim), QueenTearEntity.Size.SMALL, life));
        this.prop(QueenJawsEntity.snap(this.fight.level(), aim, QueenFight.angleTo(exit, aim), this.tick(TELL)));
        this.move(QueenMove.TEAR_BITE, TELL - QueenMove.TEAR_SNAP);
        this.strike(this.circle(aim, JAW_RADIUS, 0.0D, TELL, 0.1D), QueenHit.JAWS, () ->
                this.sound(AntarchySoundEvents.NIGHTMARE_BITE.get(), aim, 2.5F, 1.0F));
        this.until(TELL + 0.5D);
    }
}
