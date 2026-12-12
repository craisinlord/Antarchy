package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.world.phys.Vec3;

final class Landing extends AlphaAttack {
    private static final double FALL_SPEED = 0.45D;

    Landing(AlphaFight fight) {
        super(fight);
        this.prepare();
    }

    @Override
    boolean prepare() {
        Vec3 at = this.boss.position();
        Vec3 open = this.fight.floor().nearestOpen(at.x, at.z);
        Vec3 ground = open == null ? at : open;
        int ticks = Math.max(8, (int) Math.ceil((at.y - ground.y) / FALL_SPEED));
        this.at(0, () -> this.fight.glide(MotionPath.from(this.fight.now(), at).to(ticks, ground, MotionPath.Ease.SMOOTH).build()));
        this.act(ticks - 4, MantisAction.CUT_LAND);
        this.at(ticks, () -> {
            this.boss.stay();
            this.fight.effects().dust(ground, 1.6D);
        });
        this.endAt(ticks + 10);
        return true;
    }
}
