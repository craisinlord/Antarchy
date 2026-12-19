package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public final class AlphaJerryGoal extends Goal {
    private static final double HOVER = 4.2D;
    private static final double HOVER_LOADED = 3.8D;
    private static final double LOWEST_DROP = 1.8D;
    private static final double KEEPS_OFF = 2.8D;
    private static final double KEEPS_OFF_LOADED = 0.8D;
    private static final double DROP_RANGE = 6.0D;
    private static final double FASTEST = 0.42D;
    private static final double SLIDES = 0.8D;
    private static final double RISES = 0.08D;
    private static final int RISES_FOR = 34;
    private static final int CLAWS_TICKS = 15;
    private static final int CLAWS_AND_FALL = 25;
    private static final double FOLLOWS_FOR = 0.65D;
    private static final int WAITS_FOR_YOUNG = 120;
    private static final int LONGEST_FALL = 60;
    private static final int LOOKS_EVERY = 5;
    private static final double DROP_RADIUS = 1.05D;

    private final JerryEntity jerry;
    private LivingEntity target;
    private JerryTurns turns;
    private int ticks;
    private int waited;
    private int sinceLanding = RISES_FOR;
    private int clawsFor;
    private int looksAgain;
    private boolean alone;
    private boolean hit;
    private Vec3 aim = Vec3.ZERO;

    public AlphaJerryGoal(JerryEntity jerry) {
        this.jerry = jerry;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity found = this.jerry.getTarget();
        return this.jerry.getStage() == JerryEntity.Stage.ALPHA && this.jerry.move() != JerryMove.SWALLOW
                && (found != null && found.isAlive() || this.jerry.move() == JerryMove.DROP);
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public boolean isInterruptable() {
        return this.jerry.move() == JerryMove.NONE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.waited = 0;
        this.hit = false;
        this.jerry.setAggressive(true);
    }

    @Override
    public void stop() {
        if (this.turns != null) {
            this.turns.done(this.jerry);
        }
        this.target = null;
        this.jerry.setAggressive(false);
        if (this.jerry.move() != JerryMove.SWALLOW) {
            this.jerry.begin(JerryMove.NONE);
        }
    }

    @Override
    public void tick() {
        LivingEntity current = this.jerry.getTarget();
        if (current != null) {
            if (current != this.target) {
                this.looksAgain = 0;
            }
            this.target = current;
            this.turns = JerryTurns.against(current);
        }
        this.ticks++;
        this.sinceLanding++;
        switch (this.jerry.move()) {
            case CLAWS -> this.claws();
            case DROP -> this.drop();
            default -> this.hover();
        }
    }

    private void hover() {
        if (this.target == null) {
            return;
        }
        Vec3 way = this.jerry.toLocal(this.target.position().subtract(this.jerry.position()));
        double distance = way.horizontalDistance();
        boolean loaded = this.jerry.isVehicle();
        this.jerry.face(this.target.position());
        this.jerry.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
        this.waited++;
        if (!loaded && this.jerry.rested() && distance < DROP_RANGE && -way.y > LOWEST_DROP && this.helped()
                && this.jerry.getSensing().hasLineOfSight(this.target) && this.turns.claim(this.jerry, CLAWS_AND_FALL + 4)) {
            this.clawsFor = Math.max(CLAWS_TICKS, CLAWS_AND_FALL - JerryThrow.fallTicks(-way.y));
            this.waited = 0;
            this.ticks = 0;
            this.aim = this.target.position();
            this.jerry.begin(JerryMove.CLAWS);
            this.jerry.playAttack(1.0F, 0.75F);
            return;
        }
        double off = loaded ? KEEPS_OFF_LOADED : KEEPS_OFF;
        double share = distance < 0.1D ? 0.0D : 1.0D - Math.min(1.0D, off / distance);
        this.fly(new Vec3(way.x * share, way.y + this.height(loaded ? HOVER_LOADED : HOVER), way.z * share),
                this.sinceLanding < RISES_FOR ? RISES : FASTEST);
    }

    private boolean helped() {
        if (this.turns.anyStuck(this.target) || this.waited > WAITS_FOR_YOUNG) {
            return true;
        }
        if (this.jerry.tickCount >= this.looksAgain) {
            this.looksAgain = this.jerry.tickCount + LOOKS_EVERY;
            this.alone = this.jerry.level().getEntitiesOfClass(JerryEntity.class, this.jerry.getBoundingBox().inflate(12.0D),
                    other -> other.isAlive() && !other.isAdultStage() && other.getTarget() == this.target).isEmpty();
        }
        return this.alone;
    }

    private double height(double wanted) {
        Vec3 from = this.target.position().add(this.jerry.toWorld(new Vec3(0.0D, 1.0D, 0.0D)));
        Vec3 top = from.add(this.jerry.toWorld(new Vec3(0.0D, wanted + this.jerry.getBbHeight(), 0.0D)));
        Vec3 ceiling = this.jerry.level().clip(new ClipContext(from, top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.jerry)).getLocation();
        return Math.min(wanted, 0.8D + ceiling.distanceTo(from) - this.jerry.getBbHeight());
    }

    private void fly(Vec3 way, double fastestRise) {
        Vec3 wanted = way.scale(0.14D);
        double level = wanted.horizontalDistance();
        double share = level > FASTEST ? FASTEST / level : 1.0D;
        double bob = Math.sin(this.jerry.tickCount * 0.11D) * 0.012D;
        this.jerry.setDeltaMovement(this.jerry.getDeltaMovement().lerp(
                new Vec3(wanted.x * share, Math.max(-FASTEST, Math.min(fastestRise, wanted.y)) + bob, wanted.z * share), 0.22D));
    }

    private void claws() {
        if (this.target == null) {
            this.letGo();
            return;
        }
        if (this.ticks < this.clawsFor * FOLLOWS_FOR) {
            double height = this.jerry.toLocal(this.jerry.position().subtract(this.target.position())).y;
            this.aim = this.turns.ahead(this.jerry, this.target, this.clawsFor - this.ticks + JerryThrow.fallTicks(height));
            this.jerry.face(this.target.position());
        }
        Vec3 way = this.jerry.toLocal(this.aim.subtract(this.jerry.position()));
        double distance = way.horizontalDistance();
        double share = distance < 0.01D ? 0.0D : Math.min(SLIDES, distance * 0.4D) / distance;
        this.jerry.setDeltaMovement(way.x * share, 0.0D, way.z * share);
        if (this.ticks >= this.clawsFor) {
            this.letGo();
        }
    }

    private void letGo() {
        this.jerry.setDeltaMovement(Vec3.ZERO);
        this.jerry.begin(JerryMove.DROP);
    }

    private void drop() {
        if (this.jerry.moveTicks() <= 1) {
            this.ticks = 0;
            this.hit = false;
        }
        boolean landed = this.jerry.moveTicks() > 1 && this.jerry.onGround();
        if (!this.hit && (landed || this.target != null && this.jerry.getBoundingBox().intersects(this.target.getBoundingBox()))) {
            this.hit = this.jerry.hitAround(this.jerry.position(), DROP_RADIUS, this.target);
        }
        if (landed || this.ticks > LONGEST_FALL || this.jerry.isInWater()) {
            this.jerry.thud(0.9F, 0.7F);
            this.sinceLanding = 0;
            if (this.turns != null) {
                this.turns.done(this.jerry);
            }
            this.jerry.rest(50 + this.jerry.getRandom().nextInt(30));
            this.jerry.begin(JerryMove.NONE);
        }
    }
}
