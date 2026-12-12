package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.ground.FightFloor;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class MortarAttack extends ToreterrorAttack {
    private static final int BOMBS = 16;
    private static final int FIRST_SHOT = 18;
    private static final int SHOT_INTERVAL = 5;
    private static final int MARK_DELAY = 20;
    private static final int LAND_DELAY = 44;
    private static final int BIG_SHOT = 107;
    private static final int BIG_MARK = 119;
    private static final int BIG_LAND = 151;
    private static final double BIG_RADIUS = 5.5D;
    private static final float SMALL_SCALE = 1.15F;
    private static final float BIG_SCALE = 2.6F;
    private static final double SMALL_RADIUS = 2.6D;
    private static final double RADIUS_SPREAD = 0.7D;
    private static final double OWN_FEET = 4.0D;
    private static final double NEAREST = 2.5D;
    private static final double SPREAD = 8.5D;
    private static final double GAP = 0.8D;
    private static final int BREAK_OFF_FROM = 37;
    private static final int BREAK_OFF_UNTIL = 100;
    private static final int COUNTER_FROM = 58;
    private static final int OVERLAP_TICKS = 20;
    private static final int TRIES = 10;
    private static final int ROOMY_CELLS = 260;
    private static final double MUZZLE_FORWARD = -1.6D;
    private static final double MUZZLE_UP = 4.9D;

    MortarAttack(ToreterrorFight fight) {
        super(fight);
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.MORTAR;
    }

    @Override
    boolean prepare() {
        return this.fight.floor().openCells() >= ROOMY_CELLS && this.fight.floor().openSky(this.boss.getX(), this.boss.getZ());
    }

    @Override
    boolean breaksOffAt(int tick) {
        return between(tick, BREAK_OFF_FROM, BREAK_OFF_UNTIL);
    }

    @Override
    boolean countersAt(int tick) {
        return between(tick, COUNTER_FROM, BREAK_OFF_UNTIL);
    }

    @Override
    protected void step(int tick) {
        int shot = tick - FIRST_SHOT;
        if (shot >= 0 && shot % SHOT_INTERVAL == 0 && shot / SHOT_INTERVAL < BOMBS) {
            BombDrop.fire(this.fight, this.muzzle(), SMALL_SCALE);
        }
        int marked = shot - MARK_DELAY;
        if (marked >= 0 && marked % SHOT_INTERVAL == 0 && marked / SHOT_INTERVAL < BOMBS) {
            int index = marked / SHOT_INTERVAL;
            this.markSmall(index % 2 == 0, index % 4 == 0, tick);
            if (this.boss.stage() > 1 || index % 2 == 1) {
                this.markSmall(false, false, tick);
            }
        }
        if (tick == 84) {
            this.boss.sound(AntarchySoundEvents.TORETERROR_LOAD.get(), 3.0F, 0.8F);
        }
        if (tick == BIG_SHOT) {
            BombDrop.fire(this.fight, this.muzzle(), BIG_SCALE);
            this.boss.shake(0.4F, 8);
        }
        if (tick == BIG_MARK) {
            this.markBig();
        }
        if (between(tick, 0, 12) || between(tick, 120, 137)) {
            this.boss.turnTo(ToreterrorFight.angleTo(this.boss.position(), this.fight.lookSpot()), 12.0F);
        }
    }

    private Vec3 muzzle() {
        return this.boss.position().add(this.boss.facing().scale(MUZZLE_FORWARD)).add(0.0D, MUZZLE_UP, 0.0D);
    }

    private void markSmall(boolean aimed, boolean ahead, int tick) {
        LivingEntity foe = this.fight.aim();
        Vec3 around = foe != null ? foe.position() : this.fight.aimSpot();
        double radius = SMALL_RADIUS + this.fight.random().nextDouble() * RADIUS_SPREAD;
        long strike = this.at(tick + LAND_DELAY - MARK_DELAY);
        for (int i = 0; i < TRIES; i++) {
            Vec3 spot = !aimed || i > 0 ? this.randomSpot(around) : ahead && foe != null ? this.fight.leadSpot(foe, LAND_DELAY - MARK_DELAY) : around;
            GroundMark mark = this.circle(spot, radius, strike);
            if (mark != null) {
                BombDrop.land(this.fight, mark, SMALL_SCALE);
                return;
            }
        }
    }

    private Vec3 randomSpot(Vec3 around) {
        double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
        double distance = NEAREST + this.fight.random().nextDouble() * SPREAD;
        return around.add(ToreterrorFight.direction(angle).scale(distance));
    }

    @Nullable
    private GroundMark circle(Vec3 wanted, double radius, long strike) {
        FightFloor floor = this.fight.floor();
        double fromBoss = Math.sqrt(Mth.square(wanted.x - this.boss.getX()) + Mth.square(wanted.z - this.boss.getZ()));
        if (fromBoss < radius + OWN_FEET || !floor.open(wanted.x, wanted.z) || !floor.openSky(wanted.x, wanted.z)) {
            return null;
        }
        for (GroundMark other : this.fight.marks()) {
            if (Math.abs(other.strike() - strike) < OVERLAP_TICKS
                    && Math.sqrt(Mth.square(wanted.x - other.x()) + Mth.square(wanted.z - other.z())) < radius + other.first() + GAP) {
                return null;
            }
        }
        GroundMark mark = GroundMark.circle(floor.onGround(wanted.x, wanted.z), radius, this.fight.now(), strike);
        return this.fight.staysFair(mark) ? mark : null;
    }

    private void markBig() {
        Vec3 target = this.fight.aimSpot();
        double angle = ToreterrorFight.angleTo(this.boss.position(), target);
        double distance = Math.max(BIG_RADIUS + OWN_FEET, target.subtract(this.boss.position()).horizontalDistance());
        for (int i = 0; i < TRIES; i++) {
            double turn = (i + 1) / 2 * 0.35D * (i % 2 == 0 ? 1.0D : -1.0D);
            Vec3 wanted = this.boss.position().add(ToreterrorFight.direction(angle + turn).scale(distance));
            Vec3 spot = this.fight.floor().onGround(wanted.x, wanted.z);
            GroundMark mark = GroundMark.circle(spot, BIG_RADIUS, this.fight.now(), this.at(BIG_LAND));
            if (this.fight.floor().open(spot.x, spot.z) && this.fight.staysFair(mark)) {
                BombDrop.land(this.fight, mark, BIG_SCALE);
                return;
            }
        }
    }
}
