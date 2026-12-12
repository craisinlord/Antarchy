package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Snatch extends AlphaAttack {
    static final double CLAMP_AT = 5.36D;
    private static final double HALF_WIDTH = 1.9D;
    private static final double LENGTH = 17.5D;
    private static final double LAST_LENGTH = 16.0D;
    private static final double ROOM_NEEDED = 8.0D;
    private static final double FARTHEST = 19.0D;
    private static final double TALLEST_STEP = 2.4D;
    private static final double WIDEST_PREY = 3.3D;
    private static final double PRIZE_RADIUS = 1.7D;
    private static final double CLAW_SLACK = 1.4D;
    private static final float TURN = 14.0F;
    private static final int SWAY_TICKS = 56;
    private static final int SHOW = 6;
    private static final int TELL = 24;
    private static final int DASH_TICKS = 7;
    private static final int SNAP = 6;
    private static final double SQUEEZE = 0.15D;
    private static final double SAME_SPOT = 0.3D;

    private final int lead;
    private final double length;
    @Nullable
    private GroundMark aim;
    @Nullable
    private GroundMark lane;
    @Nullable
    private GroundMark prize;
    private int prizeId = -1;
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
        this.act(0, MantisAction.SWAY, SWAY_TICKS - strike);
        this.at(SHOW, () -> {
            this.aim = GroundMark.aimLane(foe.getId(), HALF_WIDTH, this.length, 0.0D, false, this.time(SHOW), this.time(lock));
            this.fight.draw(this.aim);
        });
        this.each(0, lock, tick -> {
            this.fight.faceFoe(TURN);
            if (tick % 16 == 4) {
                this.boss.sound(SoundEvents.BONE_BLOCK_HIT, 1.4F, 1.7F);
            }
        });
        this.each(SHOW + 1, lock, tick -> {
            if (this.aim != null) {
                this.ring(this.first(this.aim.aimed(this.boss.position(), foe.position())), this.time(strike));
            }
        });
        this.at(lock, () -> this.lock(foe, strike));
        return true;
    }

    private void lock(LivingEntity foe, int strike) {
        this.fight.erase(this.aim);
        this.fight.lookAgain();
        this.start = this.boss.position();
        this.angle = AlphaFight.angleTo(this.start, foe.position());
        this.room = this.fight.floor().reach(this.start, this.angle, this.length + 1.0D - CLAMP_AT);
        Vec3 from = AlphaFight.off(this.start, this.angle, 1.0D, 0.0D);
        double shown = Math.min(this.length, this.room + CLAMP_AT);
        this.lane = this.fight.laneMark(from, this.angle, HALF_WIDTH, shown, this.fight.now(), this.time(strike), DASH_TICKS);
        if (!this.boss.canFight(foe) || !this.fight.staysFair(this.lane)) {
            this.fight.erase(this.prize);
            this.endAt(this.tick() + 2);
            return;
        }
        this.fight.draw(this.lane);
        this.fight.effects().lock(foe.position());
        this.fight.face(this.angle, TURN);
        this.each(this.tick() + 1, strike, tick -> this.ring(this.first(this.lane), this.time(strike)));
        this.at(strike, () -> {
            this.boss.startAction(MantisAction.LUNGE, this.time(strike));
            this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 1.8F, 0.7F);
            this.fight.effects().dust(this.start, 1.4D);
            this.fight.shake(this.start, 0.3F, 7);
            this.dash(DASH_TICKS);
        });
        this.each(strike + 1, strike + SNAP, tick -> this.dash(strike + DASH_TICKS - tick));
        this.at(strike + SNAP, this::snap);
        this.endAt(strike + 20);
    }

    private void dash(int ticks) {
        LivingEntity prey = this.first(this.lane);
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
        this.fight.erase(this.prize);
        LivingEntity prey = this.first(this.lane);
        Vec3 claws = AlphaFight.off(this.boss.position(), this.angle, CLAMP_AT, 0.0D);
        this.boss.sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.8F, 0.7F);
        this.fight.effects().dust(claws, 1.6D);
        if (prey == null || this.lane.along(prey.getX(), prey.getZ()) > this.lane.along(claws.x, claws.z) + CLAW_SLACK) {
            return;
        }
        this.fight.shake(claws, 0.6F, 8);
        this.fight.erase(this.lane);
        if (prey instanceof Player) {
            prey.hurt(this.boss.damageSources().mobAttack(this.boss), this.fight.damage(SQUEEZE));
            if (prey.isAlive() && this.boss.grab(prey)) {
                this.turnInto(new CarryUp(this.fight, prey));
            }
        } else if (this.boss.grab(prey)) {
            this.turnInto(new Meal(this.fight, prey));
        }
    }

    private void ring(@Nullable LivingEntity prey, long until) {
        int id = prey == null || prey instanceof Player ? -1 : prey.getId();
        if (id == this.prizeId) {
            return;
        }
        this.fight.erase(this.prize);
        this.prizeId = id;
        this.prize = id < 0 ? null : GroundMark.prize(id, PRIZE_RADIUS, this.fight.now(), until);
        if (this.prize != null) {
            this.fight.draw(this.prize);
        }
    }

    @Nullable
    private LivingEntity first(GroundMark mark) {
        double reach = mark.reach() + 1.0D;
        AABB area = new AABB(mark.x() - reach, mark.y() - 2.5D, mark.z() - reach, mark.x() + reach, mark.y() + 3.0D, mark.z() + reach);
        LivingEntity first = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity other : this.fight.level().getEntitiesOfClass(LivingEntity.class, area, this::edible)) {
            double padding = other instanceof Player ? GroundMark.PLAYER_PADDING : Math.min(1.0D, other.getBbWidth() * 0.35D);
            double along = mark.along(other.getX(), other.getZ());
            if (along < nearest && mark.covers(other.getX(), other.getZ(), padding, mark.strike())) {
                nearest = along;
                first = other;
            }
        }
        return first;
    }

    private boolean edible(LivingEntity other) {
        return other != this.boss && other.getBbWidth() < WIDEST_PREY && other.getVehicle() != this.boss
                && (this.boss.canFight(other) || this.fight.colony().owns(other) && !other.isPassenger());
    }
}
