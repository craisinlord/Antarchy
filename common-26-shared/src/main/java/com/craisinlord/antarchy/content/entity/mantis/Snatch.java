package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Snatch extends AlphaAttack {
    static final double CLAMP_AT = 6.6D;
    private static final double HALF_WIDTH = 1.9D;
    private static final double LENGTH = 17.5D;
    private static final double LAST_LENGTH = 16.0D;
    private static final double ROOM_NEEDED = 8.0D;
    private static final double FARTHEST = 19.0D;
    private static final double TALLEST_STEP = 2.4D;
    private static final double WIDEST_PREY = 3.3D;
    private static final double CLAW_SLACK = 1.4D;
    private static final float TURN = 14.0F;
    private static final int SHOW = 6;
    private static final int TELL = 24;
    private static final int DASH_TICKS = 7;
    private static final int SNAP = 6;
    private static final double SQUEEZE = 0.15D;
    private static final double SAME_SPOT = 0.3D;

    private final int lead;
    private final double length;
    private GroundMark lane;
    private Vec3 start = Vec3.ZERO;
    private double angle;
    private double room;
    private double dashed = Double.NEGATIVE_INFINITY;

    Snatch(AlphaFight fight, boolean starving) {
        super(fight);
        this.lead = starving ? 12 : 26;
        this.length = starving ? LAST_LENGTH : LENGTH;
    }

    @Override
    boolean prepare() {
        LivingEntity foe = this.fight.foe();
        if (foe == null || Math.abs(this.fight.rise(foe)) > TALLEST_STEP
                || AlphaFight.flatDistance(foe.position(), this.boss.position()) > FARTHEST
                || this.fight.floor().reach(this.boss.position(), AlphaFight.angleTo(this.boss.position(), foe.position()), ROOM_NEEDED) < ROOM_NEEDED - 1.6D) {
            return false;
        }
        int lock = SHOW + this.lead;
        int strike = lock + TELL;
        this.rock(0, lock);
        this.each(0, lock, tick -> this.fight.faceFoe(TURN));
        this.at(lock, () -> this.lock(foe, strike));
        return true;
    }

    private void lock(LivingEntity foe, int strike) {
        this.fight.lookAgain();
        this.start = this.boss.position();
        this.angle = AlphaFight.angleTo(this.start, foe.position());
        this.room = this.fight.floor().reach(this.start, this.angle, this.length + 1.0D - CLAMP_AT);
        Vec3 from = AlphaFight.off(this.start, this.angle, 1.0D, 0.0D);
        double shown = Math.min(this.length, this.room + CLAMP_AT);
        this.lane = this.fight.laneMark(from, this.angle, HALF_WIDTH, shown, this.fight.now(), this.time(strike), DASH_TICKS);
        if (!this.boss.canFight(foe) || !this.fight.staysFair(this.lane)) {
            this.endAt(this.tick() + 2);
            return;
        }
        this.lockedOn(MantisAction.GRAB);
        this.fight.face(this.angle, TURN);
        this.swingSound(strike + 1, MantisSounds.LUNGE.get(), 2.0F, 1.0F);
        this.at(strike, () -> {
            this.fight.effects().dust(this.start, 1.4D);
            this.fight.shake(this.start, 0.3F, 7);
            this.dash(DASH_TICKS);
        });
        this.each(strike + 1, strike + SNAP, tick -> this.dash(strike + DASH_TICKS - tick));
        this.at(strike + SNAP, this::snap);
        this.endAt(strike + 24);
    }

    private void dash(int ticks) {
        LivingEntity prey = this.firstInLane();
        double wanted = prey == null ? this.room
                : Math.min(this.room, this.lane.along(prey.getX(), prey.getZ()) + 1.0D - CLAMP_AT);
        if (wanted < 0.0D) {
            wanted = -this.fight.floor().reach(this.start, this.angle + Math.PI, -wanted);
        }
        if (Math.abs(wanted - this.dashed) > SAME_SPOT) {
            this.dashed = wanted;
            this.fight.slide(AlphaFight.off(this.start, this.angle, wanted, 0.0D), ticks, MotionPath.Ease.LINEAR);
        }
    }

    private void snap() {
        LivingEntity prey = this.firstInLane();
        Vec3 claws = AlphaFight.off(this.boss.position(), this.angle, CLAMP_AT, 0.0D);
        this.boss.sound(MantisSounds.SNAP.get(), 2.0F, 1.0F);
        this.fight.effects().dust(claws, 1.6D);
        if (prey == null || this.lane.along(prey.getX(), prey.getZ()) > this.lane.along(claws.x, claws.z) + CLAW_SLACK) {
            return;
        }
        this.fight.shake(claws, 0.6F, 8);
        if (prey instanceof Player) {
            this.fight.wound(prey, this.boss, this.fight.damage(SQUEEZE));
            if (prey.isAlive() && this.boss.grab(prey)) {
                this.turnInto(new CarryUp(this.fight, prey));
            }
        } else if (this.boss.grab(prey)) {
            this.turnInto(new Meal(this.fight, prey));
        }
    }

    @Nullable
    private LivingEntity firstInLane() {
        double reach = this.lane.reach() + 1.0D;
        AABB area = new AABB(this.lane.x() - reach, this.lane.y() - 2.5D, this.lane.z() - reach,
                this.lane.x() + reach, this.lane.y() + 3.0D, this.lane.z() + reach);
        LivingEntity first = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity other : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this::edible)) {
            double padding = other instanceof Player ? GroundMark.PLAYER_PADDING : Math.min(1.0D, other.getBbWidth() * 0.35D);
            double along = this.lane.along(other.getX(), other.getZ());
            if (along < nearest && this.lane.covers(other.getX(), other.getZ(), padding, this.lane.strike())) {
                nearest = along;
                first = other;
            }
        }
        return first;
    }

    private boolean edible(LivingEntity other) {
        return other != this.boss && other.getBbWidth() < WIDEST_PREY && other.getVehicle() != this.boss
                && (this.boss.canFight(other) || other instanceof MantisEntity && other.isAlive() && !other.isPassenger() && !other.hasCustomName());
    }
}
