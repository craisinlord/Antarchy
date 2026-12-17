package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.world.phys.Vec3;

final class Landing extends AlphaAttack {
    private static final double FALL_SPEED = 0.45D;
    static final int TOUCH_LEAD = 5;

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
        this.act(0, MantisAction.HOVER);
        this.act(ticks - TOUCH_LEAD, MantisAction.TOUCH_DOWN);
        this.at(ticks, () -> {
            this.boss.stay();
            this.fight.effects().dust(ground, 1.6D);
            this.boss.sound(MantisSounds.STAMP.get(), 1.8F, 0.95F);
        });
        this.endAt(ticks + 16);
        return true;
    }
}
