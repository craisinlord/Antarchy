package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Volley extends QueenAttack {
    private static final double FIRE = 1.0D;
    private static final double PULL_PACE = 0.75D;
    private static final double HOLD = 0.45D;
    private static final double SPREAD = 7.0D;
    private static final double REACH = 60.0D;
    private static final double LANE_HALF = 1.0D;
    private static final double LOW_ENOUGH = 3.4D;

    private final List<QueenHead> heads = new ArrayList<>();

    Volley(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target);
        for (QueenHead each : QueenHead.values()) {
            if (!this.boss.broken(each)) {
                this.heads.add(each);
            }
        }
    }

    @Override
    Set<QueenTrack> tracks() {
        Set<QueenTrack> tracks = EnumSet.noneOf(QueenTrack.class);
        for (QueenHead head : this.heads) {
            tracks.add(QueenTrack.of(head));
        }
        return tracks;
    }

    @Override
    protected double pace() {
        return PULL_PACE;
    }

    @Override
    double warning() {
        return FIRE - QueenMove.WHIP;
    }

    @Override
    boolean fits() {
        return super.fits() && !this.heads.isEmpty() && this.target.distanceTo(this.boss) < REACH;
    }

    @Override
    protected void script() {
        for (QueenHead head : this.heads) {
            this.play(QueenTrack.of(head), QueenMove.SHOOT, FIRE - QueenMove.WHIP);
        }
        this.at(FIRE - QueenMove.WHIP, () -> {
            Vec3 aim = this.aim();
            Vec3 toward = QueenFight.flat(this.boss.position(), aim);
            Vec3 across = new Vec3(-toward.z, 0.0D, toward.x);
            for (QueenHead head : this.heads) {
                Vec3 land = this.ground(aim.add(across.scale(SPREAD * head.side())));
                this.at(FIRE, () -> this.fire(head, land));
            }
        });
        this.until(FIRE + HOLD + 0.3D);
    }

    private void fire(QueenHead head, Vec3 land) {
        Vec3 mouth = this.mouth(head);
        double drop = Math.max(LOW_ENOUGH, (mouth.y - land.y) * this.up());
        Vec3 low = mouth.lerp(land, 1.0D - LOW_ENOUGH / drop);
        this.prop(QueenBeamEntity.fire(this.fight.level(), mouth, land, head, this.tick(FIRE + HOLD)));
        this.strike(this.lane(low, land.add(QueenFight.flat(mouth, land)), LANE_HALF, FIRE, FIRE, HOLD), QueenHit.BEAM, null);
        this.sound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), mouth, 3.0F, 0.9F + head.ordinal() * 0.08F);
    }

    @Override
    protected void stop() {
        for (QueenHead head : this.heads) {
            this.boss.endMove(QueenTrack.of(head));
        }
    }
}
