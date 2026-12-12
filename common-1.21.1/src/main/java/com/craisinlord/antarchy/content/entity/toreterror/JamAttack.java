package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.world.phys.Vec3;

final class JamAttack extends ToreterrorAttack {
    private static final double BARREL_FORWARD = 3.15D;
    private static final double BARREL_UP = 3.06D;
    private static final int BLOW = 14;
    private static final int THROWN_BACK_TICKS = 22;
    private static final double THROWN_BACK = 1.2D;
    private static final double THROWN_UP = 1.6D;

    JamAttack(ToreterrorFight fight) {
        super(fight);
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.JAMMED;
    }

    @Override
    protected void step(int tick) {
        if (tick == 0) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_CLANK.get(), 3.0F, 0.5F);
            this.boss.sound(AntarchySoundEvents.TORETERROR_RUMBLE.get(), 2.5F, 1.5F);
            this.fight.effects().puff(this.barrel(), 0.6D, 3);
        }
        if (tick == BLOW) {
            Vec3 from = this.ground();
            Vec3 back = from.subtract(this.boss.facing().scale(THROWN_BACK));
            Vec3 landing = this.fight.floor().open(back.x, back.z) ? this.fight.floor().onGround(back.x, back.z) : from;
            this.boss.followPath(MotionPath.from(this.fight.now(), from)
                    .arc(THROWN_BACK_TICKS - BLOW, landing, MotionPath.Ease.LINEAR, THROWN_UP).build(), landing);
            this.fight.effects().barrelBlast(this.barrel());
            this.boss.sound(AntarchySoundEvents.TORETERROR_CRASH.get(), 3.0F, 1.1F);
            this.boss.shake(0.9F, 12);
        }
        if (tick == THROWN_BACK_TICKS) {
            this.fight.effects().burst(this.ground(), 1.6D);
            this.boss.sound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 2.0F, 0.9F);
        }
    }

    private Vec3 barrel() {
        return this.boss.position().add(this.boss.facing().scale(BARREL_FORWARD)).add(0.0D, BARREL_UP, 0.0D);
    }
}
