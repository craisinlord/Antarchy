package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FireballRain extends QueenHeadAttack {
    static final double FLIGHT = 1.5D;
    static final double ARC = 8.0D;
    static final double RADIUS = 2.5D;
    private static final double SPACING = 0.12D;
    private static final double SCATTER = 6.0D;
    private static final int BALLS = 5;
    private static final float SIZE = 1.1F;
    private static final double REACH = 50.0D;

    FireballRain(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return QueenMove.WHIP;
    }

    @Override
    boolean fits() {
        return super.fits() && this.target.distanceTo(this.boss) < REACH;
    }

    @Override
    protected void script() {
        this.shoot(0.0D);
        this.at(QueenMove.WHIP, () -> {
            Vec3 aim = this.aim();
            List<Vec3> spots = new ArrayList<>();
            spots.add(aim);
            for (int i = 1; i < BALLS; i++) {
                double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
                double distance = RADIUS * 1.6D + this.fight.random().nextDouble() * SCATTER;
                Vec3 spot = aim.add(QueenFight.heading(angle).scale(distance));
                if (this.fight.onFloor(spot)) {
                    spots.add(this.ground(spot));
                }
            }
            List<GroundMark> marks = new ArrayList<>();
            for (int i = 0; i < spots.size(); i++) {
                double launch = QueenMove.WHIP + i * SPACING;
                marks.add(this.circle(spots.get(i), RADIUS, launch, launch + FLIGHT, 0.1D));
            }
            while (!marks.isEmpty() && !this.fight.staysFair(marks)) {
                marks.removeLast();
            }
            for (int i = 0; i < marks.size(); i++) {
                double launch = QueenMove.WHIP + i * SPACING;
                GroundMark mark = marks.get(i);
                this.at(launch, () -> lob(this, this.mouth(this.head), mark));
            }
        });
        this.until(QueenMove.WHIP + BALLS * SPACING + FLIGHT + 0.3D);
    }

    static void lob(QueenAttack attack, Vec3 from, GroundMark mark) {
        QueenFight fight = attack.fight;
        long now = fight.now();
        Vec3 land = mark.center().add(0.0D, 0.5D * fight.up(), 0.0D);
        QueenFireballEntity ball = attack.prop(QueenFireballEntity.launch(fight.level(), fight.boss(),
                MotionPath.from(now, from).arc(mark.strike() - now, land, MotionPath.Ease.LINEAR, ARC * fight.up()).build(), SIZE));
        ball.setDeflectable(false);
        attack.strike(mark, QueenHit.RAIN, () -> {
            ball.burst();
            fight.effects().burst(land, RADIUS);
        }).shown();
        fight.effects().sound(SoundEvents.BLAZE_SHOOT, from, 2.0F, 0.6F);
    }
}
