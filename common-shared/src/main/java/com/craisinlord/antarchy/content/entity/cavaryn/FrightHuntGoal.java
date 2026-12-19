package com.craisinlord.antarchy.content.entity.cavaryn;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FrightHuntGoal<T extends Mob & PackBug> extends Goal {
    private static final int HUSH_TICKS = 14;
    private static final int AIM_UNTIL = 9;
    private static final int LONGEST_SWOOP = 24;
    private static final int PULL_OUT_TICKS = 18;
    private static final int CRASH_TICKS = 11;
    private static final int LONGEST_CRASH = 50;
    private static final int GROUNDED_TICKS = 90;
    private static final int GROUND_BITE_TICKS = 14;
    private static final int GROUND_BITE_HIT = 5;
    private static final int TAKE_OFF_TICKS = 26;
    private static final int LEAVES_GROUND = 10;
    private static final int PATIENCE = 50;
    private static final int LOST_TICKS = 12;
    private static final int RESPOT_TICKS = 14;
    private static final int BLOCKED_RESPOT_TICKS = 5;
    private static final double SWOOP_START = 0.5D;
    private static final double SWOOP_GAIN = 0.06D;
    private static final double SWOOP_TOP = 0.88D;
    private static final double SWOOP_BEND = Math.toRadians(1.6D);
    private static final double SWOOP_BENDS_UNTIL = 3.5D;
    private static final double LEAD_SHARE = 0.9D;
    private static final double SKULK_SPEED = 0.42D;
    private static final double WALK_SPEED = 0.19D;
    private static final double SEEN = Math.cos(Math.toRadians(50.0D));
    private static final double DIVE_MIN = 2.5D;
    private static final double DIVE_MAX = 12.0D;

    private final T bug;
    private LivingEntity target;
    private PackTurns pack;
    private int ticks;
    private int wait;
    private int biteWait;
    private int watched;
    private int lost;
    private int groundTime;
    private int landed;
    private boolean crashed;
    private int side = 1;
    private int respot;
    private Vec3 spot;
    private Vec3 aim = Vec3.ZERO;
    private Vec3 way = Vec3.ZERO;
    private boolean hit;
    private float lastHealth;

    public FrightHuntGoal(T bug) {
        this.bug = bug;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity found = this.bug.getTarget();
        return found != null && found.isAlive() && this.bug.canAttack(found);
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
        this.target = this.bug.getTarget();
        this.wait = 20 + this.bug.getRandom().nextInt(20);
        this.side = this.bug.getRandom().nextBoolean() ? 1 : -1;
        this.spot = null;
        this.lost = 0;
        this.watched = 0;
        this.lastHealth = this.bug.getHealth();
        this.bug.setAggressive(true);
        this.begin(this.bug.onGround() ? BugMove.TAKE_OFF : BugMove.NONE);
    }

    @Override
    public void stop() {
        if (this.pack != null) {
            this.pack.leave(this.bug);
        }
        BugMove last = this.bug.move();
        boolean down = this.bug.onGround() || last == BugMove.CRASH || last == BugMove.GROUNDED || last == BugMove.GROUND_BITE;
        this.bug.setNoGravity(!down);
        this.bug.setMove(BugMove.NONE);
        this.bug.setAggressive(false);
        this.bug.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity current = this.bug.getTarget();
        if (current != null) {
            this.target = current;
        }
        if (this.target == null) {
            return;
        }
        long now = this.bug.level().getGameTime();
        this.pack = PackTurns.against(this.target, now);
        this.pack.frightHere(this.bug, now);
        this.ticks++;
        this.wait = Math.max(0, this.wait - 1);
        this.biteWait = Math.max(0, this.biteWait - 1);
        boolean hurt = this.bug.getHealth() < this.lastHealth;
        this.lastHealth = this.bug.getHealth();
        if (hurt && this.bug.move() == BugMove.SWOOP) {
            this.shotDown();
        }
        boolean crashing = this.bug.move() == BugMove.CRASH;
        if (crashing && !this.crashed) {
            this.landed = 0;
            this.ticks = 0;
        }
        this.crashed = crashing;
        switch (this.bug.move()) {
            case HUSH -> this.hush();
            case SWOOP -> this.swoop();
            case PULL_OUT -> this.pullOut();
            case CRASH -> this.crash();
            case GROUNDED -> this.grounded();
            case GROUND_BITE -> this.groundBite();
            case TAKE_OFF -> this.takeOff();
            default -> this.skulk(now);
        }
    }

    private void shotDown() {
        this.bug.setNoGravity(false);
        Vec3 motion = this.bug.getDeltaMovement();
        this.bug.setDeltaMovement(motion.x * 0.6D, Math.min(0.0D, motion.y), motion.z * 0.6D);
        this.landed = 0;
        this.begin(BugMove.CRASH);
    }

    private void begin(BugMove move) {
        this.ticks = 0;
        this.bug.setMove(move);
    }

    private void skulk(long now) {
        this.bug.setNoGravity(true);
        boolean sees = this.bug.getSensing().hasLineOfSight(this.target);
        this.lost = sees ? 0 : this.lost + 1;
        double distance = this.bug.position().subtract(this.target.position()).horizontalDistance();
        this.face(this.target.position(), 18.0F);
        if (this.lost > LOST_TICKS || distance > DIVE_MAX + 6.0D) {
            this.spot = null;
            if (this.bug.tickCount % 8 == 0) {
                this.bug.getNavigation().moveTo(this.target.getX(), this.target.getY() + 1.5D, this.target.getZ(), 1.2D);
            }
            return;
        }
        this.bug.getNavigation().stop();
        boolean seen = sees && this.isSeen();
        this.watched = seen ? this.watched + 1 : Math.max(0, this.watched - 2);
        boolean opening = !seen || this.watched >= PATIENCE || this.pack.lungeComing() || this.pack.eggRunOn(now);
        if (opening && sees && this.wait <= 0 && distance > DIVE_MIN && distance < DIVE_MAX && this.clear(this.bug.getEyePosition(), this.chest())
                && this.pack.claimDive(this.bug, now, HUSH_TICKS + 16)) {
            this.watched = 0;
            this.hit = false;
            this.spot = null;
            this.begin(BugMove.HUSH);
            this.bug.playSound(AntarchySoundEvents.SKULKING_FRIGHT_HUSH.get(), 1.0F, 1.0F);
            return;
        }
        if (this.spot == null || --this.respot <= 0 || this.bug.horizontalCollision && this.respot <= RESPOT_TICKS - BLOCKED_RESPOT_TICKS || this.bug.position().distanceToSqr(this.spot) < 0.6D) {
            this.respot = RESPOT_TICKS;
            this.spot = this.pickSpot(seen && this.watched < PATIENCE);
        }
        this.steer(this.spot);
    }

    private boolean isSeen() {
        Vec3 to = this.bug.getBoundingBox().getCenter().subtract(this.target.getEyePosition());
        return to.lengthSqr() < 0.01D || to.normalize().dot(this.target.getViewVector(1.0F)) > SEEN;
    }

    private Vec3 pickSpot(boolean shy) {
        RandomSource random = this.bug.getRandom();
        Vec3 eye = this.target.getEyePosition();
        Vec3 view = this.target.getViewVector(1.0F);
        double ahead = Math.atan2(view.z, view.x);
        Vec3 off = this.bug.position().subtract(this.target.position());
        double own = Math.IEEEremainder(Math.atan2(off.z, off.x) - ahead, Math.PI * 2.0D);
        if (Math.abs(own) > 0.2D && Math.abs(own) < 2.8D) {
            this.side = own > 0.0D ? 1 : -1;
        }
        for (int i = 0; i < 12; i++) {
            double turn = Math.toRadians(shy ? 75.0D + random.nextInt(30) : 140.0D + random.nextInt(60)) * (i < 8 ? this.side : -this.side);
            double step = Math.IEEEremainder(turn - own, Math.PI * 2.0D);
            double angle = ahead + own + Math.max(-1.1D, Math.min(1.1D, step));
            double out = (shy ? 8.0D : 5.5D) - (i / 4) * 1.5D;
            double up = 3.2D - (i % 4) * 0.8D;
            Vec3 at = this.target.position().add(Math.cos(angle) * out, up, Math.sin(angle) * out);
            if (this.clear(eye, at.add(0.0D, 0.75D, 0.0D))
                    && this.bug.level().noCollision(this.bug, this.bug.getBoundingBox().move(at.subtract(this.bug.position())))) {
                return at;
            }
        }
        return this.bug.position().lerp(this.target.position().add(0.0D, 1.5D, 0.0D), 0.35D);
    }

    private void hush() {
        this.bug.getNavigation().stop();
        if (this.ticks <= AIM_UNTIL) {
            this.aim = this.pack.ahead(this.target, this.ticksToTarget() * LEAD_SHARE).add(0.0D, this.target.getBbHeight() * 0.4D, 0.0D);
        }
        this.face(this.aim, 20.0F);
        Vec3 motion = this.bug.getDeltaMovement();
        this.bug.setDeltaMovement(motion.x * 0.8D, -0.045D, motion.z * 0.8D);
        if (this.ticks >= HUSH_TICKS) {
            this.way = this.aim.subtract(this.bug.position()).normalize();
            this.begin(BugMove.SWOOP);
        }
    }

    private double ticksToTarget() {
        return this.bug.position().distanceTo(this.target.position()) / (SWOOP_TOP * 0.85D) + Math.max(0, HUSH_TICKS - this.ticks);
    }

    private void swoop() {
        Vec3 here = this.bug.position();
        Vec3 chase = this.target.position().add(0.0D, this.target.getBbHeight() * 0.4D, 0.0D).subtract(here);
        double left = chase.length();
        if (left > SWOOP_BENDS_UNTIL) {
            this.way = bend(this.way, chase.normalize());
        }
        this.bug.setDeltaMovement(this.way.scale(Math.min(SWOOP_TOP, SWOOP_START + this.ticks * SWOOP_GAIN)));
        this.face(here.add(this.way), 30.0F);
        if (this.ticks == 3) {
            this.bug.playSound(AntarchySoundEvents.SKULKING_FRIGHT_SNARL.get(), 1.2F, 1.2F);
        }
        this.tryHit();
        boolean past = chase.dot(this.way) < -0.6D;
        boolean blocked = this.ticks > 3 && (this.bug.horizontalCollision || this.bug.verticalCollision && left > 2.0D);
        if (past || blocked || this.ticks >= LONGEST_SWOOP) {
            this.begin(BugMove.PULL_OUT);
        }
    }

    private void pullOut() {
        if (this.ticks <= 2) {
            this.tryHit();
        }
        Vec3 motion = this.bug.getDeltaMovement();
        double lift = this.bug.getY() < this.target.getY() + 3.2D ? Math.min(0.3D, motion.y + 0.07D) : motion.y * 0.8D;
        this.bug.setDeltaMovement(motion.x, lift, motion.z);
        if (motion.horizontalDistanceSqr() > 0.01D) {
            this.face(this.bug.position().add(motion.x, 0.0D, motion.z), 20.0F);
        }
        if (this.ticks >= PULL_OUT_TICKS) {
            this.wait = 22 + this.bug.getRandom().nextInt(20);
            this.side = -this.side;
            this.begin(BugMove.NONE);
        }
    }

    private void crash() {
        this.bug.setNoGravity(false);
        this.landed = this.bug.onGround() ? this.landed + 1 : 0;
        if (this.landed >= CRASH_TICKS || this.ticks >= LONGEST_CRASH) {
            this.groundTime = GROUNDED_TICKS;
            this.begin(BugMove.GROUNDED);
        }
    }

    private void grounded() {
        this.bug.setNoGravity(false);
        this.bug.getNavigation().stop();
        this.groundTime--;
        this.face(this.target.position(), 14.0F);
        if (this.inReach()) {
            if (this.biteWait <= 0) {
                this.begin(BugMove.GROUND_BITE);
            }
            return;
        }
        if (this.groundTime <= 0) {
            this.begin(BugMove.TAKE_OFF);
            return;
        }
        Vec3 to = this.target.position().subtract(this.bug.position());
        double distance = Math.max(0.01D, to.horizontalDistance());
        this.bug.setDeltaMovement(to.x / distance * WALK_SPEED, this.bug.getDeltaMovement().y, to.z / distance * WALK_SPEED);
    }

    private void groundBite() {
        this.groundTime--;
        this.face(this.target.position(), 14.0F);
        if (this.ticks == GROUND_BITE_HIT && this.inReach()) {
            this.bug.bite(this.target);
        }
        if (this.ticks >= GROUND_BITE_TICKS) {
            this.biteWait = 10;
            this.begin(this.groundTime > 0 ? BugMove.GROUNDED : BugMove.TAKE_OFF);
        }
    }

    private void takeOff() {
        this.face(this.target.position(), 12.0F);
        this.bug.getNavigation().stop();
        if (this.ticks > LEAVES_GROUND) {
            this.bug.setNoGravity(true);
            Vec3 motion = this.bug.getDeltaMovement();
            this.bug.setDeltaMovement(motion.x * 0.8D, Math.min(0.24D, motion.y + 0.05D), motion.z * 0.8D);
        }
        if (this.ticks >= TAKE_OFF_TICKS) {
            this.wait = Math.max(this.wait, 14);
            this.begin(BugMove.NONE);
        }
    }

    private void tryHit() {
        if (!this.hit && this.bug.getBoundingBox().inflate(0.3D).intersects(this.target.getBoundingBox())) {
            this.hit = true;
            this.bug.bite(this.target);
        }
    }

    private boolean inReach() {
        return this.bug.getBoundingBox().inflate(0.45D, 0.3D, 0.45D).intersects(this.target.getBoundingBox());
    }

    private Vec3 chest() {
        return this.target.position().add(0.0D, this.target.getBbHeight() * 0.5D, 0.0D);
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return this.bug.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.bug)).getType() == HitResult.Type.MISS;
    }

    private void steer(Vec3 to) {
        Vec3 gap = to.subtract(this.bug.position());
        double distance = gap.length();
        Vec3 wanted = distance < 0.05D ? Vec3.ZERO : gap.scale(Math.min(SKULK_SPEED, distance * 0.25D) / distance);
        this.bug.setDeltaMovement(this.bug.getDeltaMovement().lerp(wanted, 0.14D));
    }

    private static Vec3 bend(Vec3 from, Vec3 to) {
        double angle = Math.acos(Math.max(-1.0D, Math.min(1.0D, from.dot(to))));
        if (angle < 1.0E-4D) {
            return to;
        }
        Vec3 mixed = from.lerp(to, Math.min(1.0D, SWOOP_BEND / angle));
        return mixed.lengthSqr() < 1.0E-6D ? from : mixed.normalize();
    }

    private void face(Vec3 spot, float most) {
        double x = spot.x - this.bug.getX();
        double z = spot.z - this.bug.getZ();
        if (x * x + z * z < 1.0E-4D) {
            return;
        }
        float wanted = (float) Math.toDegrees(Math.atan2(z, x)) - 90.0F;
        float yaw = Mth.approachDegrees(this.bug.getYRot(), wanted, most);
        this.bug.setYRot(yaw);
        this.bug.setYBodyRot(yaw);
        this.bug.setYHeadRot(yaw);
    }
}
