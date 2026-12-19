package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenDefeat {
    public static final int LOOT_TICK = 70;
    public static final int LENGTH = 120;
    private static final double LOOT_HEIGHT = 1.5D;
    private static final int FALLS = 30;
    private static final int LANDS = 48;

    private final QueenFight fight;
    @Nullable
    private Vec3 landing;

    QueenDefeat(QueenFight fight) {
        this.fight = fight;
    }

    public void begin() {
        QueenEntity boss = this.fight.boss();
        long now = this.fight.now();
        for (QueenTrack track : QueenTrack.ALL) {
            boss.endMove(track);
        }
        boss.startMove(QueenTrack.BODY, QueenMove.DEFEAT, now, 1.0F);
        boss.setStriding(false);
        boss.showCut(null);
        boss.open(QueenOpening.NONE, 0L);
        this.fight.effects().sound(AntarchySoundEvents.QUEEN_DEATH.get(), boss.position(), 5.0F, 1.0F);
    }

    public Vec3 lootSpot() {
        QueenEntity boss = this.fight.boss();
        boolean under = boss.upsideDown();
        Vec3 rest = HeadRest.near(this.fight.level(), this.fight.ground(boss.position()), under);
        return rest.add(0.0D, LOOT_HEIGHT * (under ? -1.0D : 1.0D), 0.0D);
    }

    public void tick(int deathTime) {
        QueenEntity boss = this.fight.boss();
        if (deathTime == FALLS) {
            Vec3 from = boss.position();
            this.landing = this.fight.ground(from);
            if (from.distanceTo(this.landing) > 0.5D) {
                long now = this.fight.now();
                boss.followPath(MotionPath.from(now, from).to(LANDS - FALLS, this.landing, MotionPath.Ease.IN).build());
            }
        }
        if (deathTime == LANDS) {
            Vec3 at = this.landing != null ? this.landing : boss.position();
            boss.stopPath();
            this.fight.effects().crash(at, 12.0D);
            this.fight.effects().shake(1.4F, 24);
            this.fight.effects().sound(SoundEvents.GENERIC_EXPLODE.value(), at, 5.0F, 0.45F);
        }
    }
}
