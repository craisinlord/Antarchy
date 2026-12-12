package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class HasteDash extends QueenBodyAttack {
    private static final double TELL = 1.86D;
    private static final double LOCK = 0.5D;
    private static final double SPEED = 34.0D;
    private static final double PAST = 12.0D;
    private static final double HALF_WIDTH = 5.0D;
    private static final float AURA = 15.0F;

    HasteDash(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
    }

    @Override
    @Nullable
    QueenHead.Law law() {
        return QueenHead.Law.TIME;
    }

    @Override
    double warning() {
        return 0.0D;
    }

    @Override
    protected void script() {
        QueenShellEntity aura = this.prop(QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.FAST, this.boss.position(), AURA, this.boss));
        aura.cling(this.boss, this.boss.getBbHeight() * 0.5D);
        this.sound(SoundEvents.BEACON_ACTIVATE, this.boss.position(), 3.0F, 1.6F);
        this.at(TELL - LOCK, () -> {
            Vec3 from = this.boss.position();
            Vec3 aim = this.aim();
            double angle = QueenFight.angleTo(from, aim);
            this.fight.face(aim);
            double length = this.fight.floor().reach(from, angle, from.subtract(aim).horizontalDistance() + PAST);
            Vec3 end = this.ground(from.add(QueenFight.heading(angle).scale(length)));
            double run = length / SPEED;
            this.at(TELL, () -> {
                this.boss.setStriding(true);
                this.boss.followPath(MotionPath.from(this.fight.now(), from).to(this.span(run), end, MotionPath.Ease.LINEAR).build());
                this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), from, 3.0F, 1.4F);
            });
            this.strike(this.front(from, end, HALF_WIDTH, TELL, TELL, run), QueenHit.DASH, null).tall();
            this.until(TELL + run + 0.4D);
        });
        this.until(TELL + 3.0D);
    }
}
