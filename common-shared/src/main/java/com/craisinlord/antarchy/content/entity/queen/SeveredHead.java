package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SeveredHead {
    private static final int CUT = 24;
    private static final int RAGE = CUT + 5;
    private static final int OVER = RAGE + Mth.ceil(QueenMove.ROAR.length() * QueenFight.TICKS);
    private static final int[] BEATS = {0, 8, 14, 19, 22};
    private static final int TEAR_OPENS = 8;
    private static final float THRASH_SPEED = 1.5F;

    private final QueenFight fight;
    private final QueenEntity boss;
    private final QueenHead head;
    private final long began;
    @Nullable
    private QueenTearEntity tear;
    private boolean cut;
    private boolean raged;

    SeveredHead(QueenFight fight, QueenHead head) {
        this.fight = fight;
        this.boss = fight.boss();
        this.head = head;
        this.began = fight.now();
        this.boss.startMove(QueenTrack.of(head), QueenMove.WRING, this.began, THRASH_SPEED);
        this.fight.effects().charge(head, fight.neckNow(head));
        this.fight.effects().sound(AntarchySoundEvents.QUEEN_HURT.get(), fight.neckNow(head), 5.0F, 0.6F);
        this.fight.effects().shake(0.4F, CUT);
    }

    boolean tick(long now) {
        long age = now - this.began;
        if (age < CUT) {
            this.give(age);
        } else if (!this.cut) {
            this.cut();
        }
        if (age >= RAGE && !this.raged) {
            this.raged = true;
            if (!this.fight.busy(QueenTrack.BODY)) {
                this.boss.startMove(QueenTrack.BODY, QueenMove.ROAR, now, 1.0F);
            }
            this.fight.effects().sound(AntarchySoundEvents.QUEEN_ROAR.get(), this.boss.position(), 6.0F, 0.7F);
            this.fight.effects().shake(0.9F, 36);
        }
        return age >= OVER;
    }

    private void give(long age) {
        Vec3 neck = this.fight.neckNow(this.head);
        for (int beat : BEATS) {
            if (age == beat) {
                this.fight.effects().sound(SoundEvents.WARDEN_HEARTBEAT, neck, 4.0F, 0.6F + 0.03F * beat);
            }
        }
        if (age % 2L == 0L) {
            this.fight.effects().puff(ParticleTypes.CRIT, neck, 4 + (int) age, 0.8D, 0.3D + age * 0.03D);
            this.fight.effects().puff(ParticleTypes.LARGE_SMOKE, neck, 2 + (int) age / 6, 0.6D, 0.03D);
        }
        if (age == TEAR_OPENS && this.head.law() == QueenHead.Law.SPACE) {
            Vec3 ahead = neck.add(this.fight.forward());
            this.tear = QueenTearEntity.open(this.fight.level(), neck, QueenFight.angleTo(neck, ahead), QueenTearEntity.Size.DOOR, CUT + 20);
            this.fight.leave(this.tear, null);
        }
    }

    private void cut() {
        this.cut = true;
        if (this.tear != null) {
            this.tear.shut();
        }
        if (this.boss.broken(this.head)) {
            this.fight.sever(this.head);
        } else {
            this.boss.letGo(this.head);
        }
    }

    void finish() {
        if (!this.cut) {
            this.cut();
        }
    }
}
