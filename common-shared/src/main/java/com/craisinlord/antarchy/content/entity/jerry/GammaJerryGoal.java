package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public final class GammaJerryGoal extends Goal {
    private static final double PACE = 0.9D;
    private static final double CLOSE_ENOUGH = 3.2D;
    private static final int SNAP_WARNING = 15;
    private static final int SNAP_AIMS = 11;
    private static final int SNAP_TICKS = 8;
    private static final double SNAP_RANGE = 4.7D;
    private static final double SNAP_STOPS = 1.0D;
    private static final double SNAP_AHEAD = 0.85D;
    private static final double SNAP_RADIUS = 1.15D;
    private static final double SNAP_LEAD = 4.0D;
    private static final int POUNCE_WARNING = 19;
    private static final int POUNCE_TICKS = 16;
    private static final double POUNCE_MIN = 5.2D;
    private static final double POUNCE_RANGE = 10.0D;
    private static final double POUNCE_RADIUS = 1.7D;
    private static final double POUNCE_FARTHEST = 13.0D;
    private static final double POUNCE_LEAD = 15.0D;
    private static final double POUNCE_CLIMB = 4.0D;
    private static final double POUNCE_FALL = -7.0D;
    private static final int SHAKE_WARNING = 18;
    private static final int BETWEEN_ARROWS = 3;
    private static final int LONGEST_FLIGHT = 60;

    private final JerryEntity jerry;
    private LivingEntity target;
    private JerryTurns turns;
    private int ticks;
    private int repath;
    private boolean hit;
    private Vec3 aim = Vec3.ZERO;

    public GammaJerryGoal(JerryEntity jerry) {
        this.jerry = jerry;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity found = this.jerry.getTarget();
        return this.jerry.getStage() == JerryEntity.Stage.GAMMA && found != null && found.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.repath = 0;
        this.ticks = 0;
        this.jerry.setAggressive(true);
    }

    @Override
    public void stop() {
        if (this.turns != null) {
            this.turns.done(this.jerry);
        }
        this.jerry.setAggressive(false);
        this.jerry.getNavigation().stop();
        this.jerry.begin(JerryMove.NONE);
    }

    @Override
    public void tick() {
        this.target = this.jerry.getTarget();
        if (this.target == null) {
            return;
        }
        this.turns = JerryTurns.against(this.target);
        this.ticks++;
        switch (this.jerry.move()) {
            case SNAP_TELL -> this.snapTell();
            case SNAP -> this.snap();
            case POUNCE_TELL -> this.pounceTell();
            case POUNCE -> this.pounce();
            case SHAKE -> this.shake();
            default -> this.hunt();
        }
    }

    private void begin(JerryMove move) {
        this.ticks = 0;
        this.hit = false;
        this.jerry.begin(move);
    }

    private void hunt() {
        Vec3 way = this.jerry.toLocal(this.target.position().subtract(this.jerry.position()));
        double distance = way.horizontalDistance();
        boolean ready = this.jerry.onGround() && this.jerry.getSensing().hasLineOfSight(this.target);
        this.jerry.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
        if (ready && this.jerry.wantsToThrowBack() && this.turns.claim(this.jerry, SHAKE_WARNING + 12)) {
            this.jerry.getNavigation().stop();
            this.jerry.playHurt(1.0F, 0.7F);
            this.begin(JerryMove.SHAKE);
            return;
        }
        if (ready && this.jerry.rested()) {
            if (distance < SNAP_RANGE && Math.abs(way.y) < 2.0D && this.turns.claim(this.jerry, SNAP_WARNING + SNAP_TICKS)) {
                this.jerry.getNavigation().stop();
                this.jerry.playAttack(1.0F, 0.85F);
                this.begin(JerryMove.SNAP_TELL);
                return;
            }
            if (distance > POUNCE_MIN && distance < POUNCE_RANGE && way.y < POUNCE_CLIMB && way.y > POUNCE_FALL
                    && this.turns.claim(this.jerry, POUNCE_WARNING + POUNCE_TICKS + 4)) {
                this.jerry.getNavigation().stop();
                this.jerry.playIdle(1.0F, 0.7F);
                this.begin(JerryMove.POUNCE_TELL);
                return;
            }
        }
        if (ready && distance < CLOSE_ENOUGH) {
            this.jerry.getNavigation().stop();
            this.jerry.face(this.target.position());
            this.repath = 0;
        } else if (--this.repath <= 0) {
            this.repath = 8;
            this.jerry.getNavigation().moveTo(this.target, PACE);
        }
    }

    private void snapTell() {
        if (this.ticks <= SNAP_AIMS) {
            this.aim = this.turns.ahead(this.jerry, this.target, SNAP_LEAD);
        }
        this.jerry.face(this.aim);
        if (this.ticks < SNAP_WARNING) {
            return;
        }
        Vec3 way = this.jerry.toLocal(this.aim.subtract(this.jerry.position()));
        double distance = Math.max(0.01D, way.horizontalDistance());
        this.jump(way, distance, Math.max(0.5D, Math.min(SNAP_RANGE, distance) - SNAP_STOPS), Math.max(-2.0D, Math.min(1.5D, way.y)), SNAP_TICKS);
        this.begin(JerryMove.SNAP);
    }

    private void snap() {
        if (!this.hit && this.ticks >= 2) {
            this.hit = this.jerry.hitAround(this.jerry.inFront(SNAP_AHEAD), SNAP_RADIUS, this.target);
        }
        if (this.ticks >= SNAP_TICKS && this.jerry.onGround() || this.ticks > LONGEST_FLIGHT || this.jerry.isInWater()) {
            this.jerry.playSound(SoundEvents.GENERIC_SMALL_FALL, 0.8F, 0.8F);
            this.finish(16 + this.jerry.getRandom().nextInt(12));
        }
    }

    private void pounceTell() {
        this.jerry.face(this.target.position());
        if (this.ticks < POUNCE_WARNING) {
            return;
        }
        Vec3 way = this.jerry.toLocal(this.turns.ahead(this.jerry, this.target, POUNCE_LEAD).subtract(this.jerry.position()));
        double distance = Math.max(0.01D, way.horizontalDistance());
        this.jump(way, distance, Math.min(distance, POUNCE_FARTHEST), Math.max(POUNCE_FALL, Math.min(POUNCE_CLIMB, way.y)), POUNCE_TICKS);
        this.jerry.playSound(SoundEvents.SLIME_JUMP, 0.9F, 0.6F);
        this.begin(JerryMove.POUNCE);
    }

    private void pounce() {
        boolean landed = this.ticks > 3 && this.jerry.onGround();
        if (landed) {
            this.jerry.hitAround(this.jerry.position(), POUNCE_RADIUS, this.target);
        }
        if (landed || this.ticks > LONGEST_FLIGHT || this.jerry.isInWater()) {
            this.jerry.thud(1.0F, 0.55F);
            this.finish(24 + this.jerry.getRandom().nextInt(16));
        }
    }

    private void shake() {
        if (this.ticks < SHAKE_WARNING) {
            this.aim = this.target.position().add(this.jerry.toWorld(new Vec3(0.0D, this.target.getBbHeight() * 0.55D, 0.0D)));
            this.jerry.face(this.aim);
            return;
        }
        if ((this.ticks - SHAKE_WARNING) % BETWEEN_ARROWS == 0 && !this.jerry.throwBack(this.aim)) {
            this.finish(16);
        }
    }

    private void jump(Vec3 way, double distance, double length, double climb, int flight) {
        JerryThrow.go(this.jerry, this.jerry.position().add(this.jerry.toWorld(
                new Vec3(way.x / distance * length, climb, way.z / distance * length))), flight);
    }

    private void finish(int rest) {
        this.turns.done(this.jerry);
        this.repath = 0;
        this.jerry.rest(rest);
        this.begin(JerryMove.NONE);
    }
}
