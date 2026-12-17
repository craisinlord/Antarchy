package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class KingDefeat {
    public static final int LOOT_TICK_AFTER_LANDING = 22;
    public static final int AFTER_LANDING = 70;
    private static final int FALLS = 24;
    private static final double GRAVITY = 0.08D;
    private static final int MOST_DROP = 320;
    private static final double INSIDE = 8.0D;

    private final KingFight fight;
    @Nullable
    private Vec3 landing;
    @Nullable
    private Vec3 onBough;
    private int landsAt = Integer.MAX_VALUE;
    private int falls = FALLS;

    KingDefeat(KingFight fight) {
        this.fight = fight;
    }

    public void begin(boolean down) {
        KingEntity boss = this.fight.boss();
        long now = this.fight.now();
        for (KingTrack track : KingTrack.ALL) {
            boss.endMove(track);
        }
        boss.stopPath();
        this.fight.tearOff(KingHead.CROWN);
        boss.startMove(KingTrack.CROWN, KingMove.DEFEAT, now, 1.0F);
        boss.setStriding(false);
        boss.open(KingOpening.NONE, 0L);
        this.fight.effects().lastLight();
        this.fight.effects().sound(AntarchySoundEvents.KING_DEATH.get(), boss.position(), 5.0F, 1.0F);
        this.landsAt = Integer.MAX_VALUE;
        this.landing = null;
        this.onBough = this.fight.place().onTree() ? boss.footing(this.fight.place().inside(boss.position(), INSIDE)) : null;
        this.falls = down ? 0 : FALLS;
    }

    public void tick(int deathTime) {
        KingEntity boss = this.fight.boss();
        if (deathTime >= this.falls && this.landing == null) {
            Vec3 from = boss.position();
            this.landing = this.onBough != null ? this.onBough : this.floorUnder(from);
            double drop = from.distanceTo(this.landing);
            int ticks = Math.max(4, (int) Math.round(Math.sqrt(2.0D * Math.max(0.0D, drop) / GRAVITY)));
            if (drop > 0.5D) {
                boss.followPath(MotionPath.from(this.fight.now(), from).to(ticks, this.landing, MotionPath.Ease.IN).build());
            }
            this.landsAt = deathTime + (drop > 0.5D ? ticks : 0);
        }
        if (deathTime == this.landsAt) {
            Vec3 at = this.landing != null ? this.landing : boss.position();
            boss.stopPath();
            boss.setPos(at.x, at.y, at.z);
            boss.setFlying(false);
            this.fight.effects().crash(at, 12.0D);
            this.fight.effects().shake(1.4F, 24);
            this.fight.effects().sound(SoundEvents.GENERIC_EXPLODE.value(), at, 5.0F, 0.45F);
        }
    }

    public boolean landed(int deathTime) {
        return deathTime >= this.landsAt;
    }

    public int landedAt() {
        return this.landsAt;
    }

    private Vec3 floorUnder(Vec3 from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int x = Mth.floor(from.x);
        int z = Mth.floor(from.z);
        int top = Mth.floor(from.y);
        var level = this.fight.level();
        for (int y = top; y > top - MOST_DROP && y > level.getMinBuildHeight(); y--) {
            var shape = level.getBlockState(pos.set(x, y, z)).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                return new Vec3(from.x, y + shape.max(Direction.Axis.Y), from.z);
            }
        }
        return from;
    }
}
