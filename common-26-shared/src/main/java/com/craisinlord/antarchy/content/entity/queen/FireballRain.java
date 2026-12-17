package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FireballRain extends QueenHeadAttack {
    static final double FLIGHT = 1.5D;
    static final double ARC = 8.0D;
    static final double RADIUS = 2.5D;
    private static final double CRACK_SHARE = 0.12D;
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
        double shot = QueenMove.WHIP;
        this.move(QueenMove.SHOOT, 0.0D);
        this.at(shot, () -> throwAll(this, this.head, this.aim(), shot));
        this.until(shot + BALLS * SPACING + FLIGHT + 0.3D);
    }

    static void throwAll(QueenAttack attack, QueenHead head, Vec3 aim, double shot) {
        QueenFight fight = attack.fight;
        List<Vec3> spots = new ArrayList<>();
        spots.add(aim);
        for (int i = 1; i < BALLS; i++) {
            double angle = fight.random().nextDouble() * Math.PI * 2.0D;
            double distance = RADIUS * 1.6D + fight.random().nextDouble() * SCATTER;
            Vec3 spot = aim.add(QueenFight.heading(angle).scale(distance));
            if (attack.onFloor(spot)) {
                spots.add(attack.ground(spot));
            }
        }
        List<GroundMark> marks = new ArrayList<>();
        for (int i = 0; i < spots.size(); i++) {
            double launch = shot + i * SPACING;
            marks.add(attack.circle(spots.get(i), RADIUS, launch, launch + FLIGHT, 0.1D));
        }
        while (!marks.isEmpty() && !fight.staysFair(marks, attack.up())) {
            marks.removeLast();
        }
        for (int i = 0; i < marks.size(); i++) {
            GroundMark mark = marks.get(i);
            boolean burns = i == 0;
            attack.at(shot + i * SPACING, () -> lob(attack, attack.mouth(head), mark, burns));
        }
    }

    private static MotionPath arc(QueenFight fight, Vec3 from, Vec3 land, long ticks, double up) {
        Vec3 crack = fight.crackBetween(from, land, CRACK_SHARE) == null ? null : fight.crack(from);
        MotionPath.Builder path = MotionPath.from(fight.now(), from);
        if (crack == null) {
            return path.arc(ticks, land, MotionPath.Ease.LINEAR, ARC * up).build();
        }
        return path.to(ticks * CRACK_SHARE, crack, MotionPath.Ease.LINEAR).arc(ticks, land, MotionPath.Ease.LINEAR, ARC * up).build();
    }

    static void lob(QueenAttack attack, Vec3 from, GroundMark mark, boolean burns) {
        QueenFight fight = attack.fight;
        long now = fight.now();
        double up = attack.up();
        Vec3 land = mark.center().add(0.0D, 0.5D * up, 0.0D);
        QueenFireballEntity ball = attack.prop(QueenFireballEntity.launch(fight.level(), fight.boss(),
                arc(fight, from, land, mark.strike() - now, up), SIZE));
        ball.setDeflectable(false);
        attack.strike(mark, QueenHit.RAIN, () -> {
            ball.burst();
            fight.effects().burst(land, RADIUS);
            if (burns) {
                fight.burn(mark.center(), up);
            }
        });
        fight.effects().sound(BlockSounds.vanilla("entity.blaze.shoot"), from, 2.0F, 0.6F);
    }
}
