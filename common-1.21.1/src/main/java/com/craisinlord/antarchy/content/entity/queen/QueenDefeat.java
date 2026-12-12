package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenDefeat {
    public static final int LOOT_TICK = 70;
    public static final int LENGTH = 120;
    private static final int TEAR_SHUTS = 22;
    private static final int FALLS = 30;
    private static final int LANDS = 48;
    private static final double TEAR_BEHIND = 3.0D;

    private final QueenFight fight;
    @Nullable
    private QueenTearEntity tear;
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
        if (!boss.broken(QueenHead.CENTER)) {
            Vec3 neck = this.fight.neck(QueenHead.CENTER);
            Vec3 behind = neck.add(this.fight.forward().scale(-TEAR_BEHIND));
            this.tear = QueenTearEntity.open(this.fight.level(), behind, QueenFight.angleTo(behind, neck), QueenTearEntity.Size.DOOR, TEAR_SHUTS + 10);
            this.fight.orient(this.tear);
        }
        this.fight.effects().sound(AntarchySoundEvents.QUEEN_DEATH.get(), boss.position(), 5.0F, 1.0F);
    }

    public void tick(int deathTime) {
        QueenEntity boss = this.fight.boss();
        if (deathTime == TEAR_SHUTS && !boss.broken(QueenHead.CENTER)) {
            if (this.tear != null) {
                this.tear.shut();
            }
            this.fight.tearOff(QueenHead.CENTER);
        }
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

    public void end() {
        if (this.tear != null && !this.tear.isRemoved()) {
            this.tear.discard();
        }
    }
}
