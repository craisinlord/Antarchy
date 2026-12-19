package com.craisinlord.antarchy.content.entity.rolly;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.cavaryn.PackBug;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class RollyRoll {
    public static final int MOST_SCRAPS = 8;
    private static final double PUNT = 9.0D;
    private static final double SPRINT_PUNT = 14.0D;
    private static final double TICKS = 20.0D;
    private static final double GRAVITY = 0.08D;
    private static final double FRICTION = 2.0D;
    private static final double DRAG = 0.35D;
    private static final double BOUNCE = 0.85D;
    private static final double CLIMB_COST = 22.0D;
    private static final double SMALLEST_STEP = 0.2D;
    private static final double LANDING_PUSH = 0.13D;
    private static final double MOST_HOP = 1.0D;
    private static final double LANDING_HOP = 0.28D;
    private static final double SOFT_LANDING = 3.0D;
    private static final double KEEPS_AFTER_HIT = 0.85D;
    private static final double PASSES_ON = 0.92D;
    private static final double SLOWEST_STRIKE = 2.0D;
    private static final double DAMAGE_SPEED = 4.0D;
    private static final double SIDEWAYS = 0.8D;
    private static final double PUSH = 0.7D;
    private static final double STEER = 0.3D;
    private static final double AT_REST = 0.35D;
    private static final double TINY = 1.0E-4D;
    private static final double USUAL_PACE = 2.2D;
    private static final double USUAL_KNOCKBACK = 0.8D;
    private static final int KEEP_TICKS = 3;
    private static final int LINGER_TICKS = 40;
    private static final int DOWN_TICKS = 30;
    private static final int SOUND_TICKS = 25;

    private final TamableAnimal mob;
    private final RollyBall ball;
    private final RollySpin spin = new RollySpin();
    private final Set<Integer> struck = new HashSet<>();

    private int ticks;
    private int keep;
    private int linger;
    private int rest;
    private int soundWait;
    private int scraps;
    private boolean parked;
    private boolean comingBack;
    private boolean punted;
    private boolean provoked;
    private boolean striking;
    private boolean busy;
    private boolean joyriding;
    private Player punter;
    private int scatterIn = -1;
    private Vec3 threat;
    private Vec3 drive;
    private double driveSpeed;
    private double settle;
    private Path path;
    private int repath;
    private boolean blocked;

    public <T extends TamableAnimal & RollyBall> RollyRoll(T mob) {
        this.mob = mob;
        this.ball = mob;
    }

    public RollySpin spin() {
        return this.spin;
    }

    public boolean isCurled() {
        return this.ball.rollState() != RollyState.WALKING;
    }

    boolean isReady() {
        RollyState state = this.ball.rollState();
        return state == RollyState.BALL || state == RollyState.WINDING;
    }

    public double speed() {
        return this.mob.getDeltaMovement().horizontalDistance() * TICKS;
    }

    static double pace(double speed) {
        return speed * AntarchySettings.rollyPollyRollSpeedMultiplier() / USUAL_PACE;
    }

    public int scraps() {
        return this.scraps;
    }

    public void setScraps(int scraps) {
        this.scraps = Math.max(0, Math.min(MOST_SCRAPS, scraps));
    }

    public boolean isHungry() {
        return this.scraps < MOST_SCRAPS;
    }

    public boolean isParked() {
        return this.parked;
    }

    public void loadParked(boolean wasParked) {
        this.parked = wasParked;
        if (wasParked) {
            this.ball.setRollState(RollyState.BALL);
            this.ball.setShellArmor(true);
            this.keep = 20;
        }
    }

    public void togglePark() {
        this.parked = !this.parked;
        this.comingBack = false;
        this.provoked = false;
        this.linger = 0;
        this.mob.setTarget(null);
        this.mob.getNavigation().stop();
        if (this.parked) {
            this.curl();
        } else {
            this.keep = 0;
        }
    }

    boolean isComingBack() {
        return this.comingBack;
    }

    void setComingBack(boolean back) {
        this.comingBack = back;
    }

    boolean isProvoked() {
        return this.provoked;
    }

    void calmDown() {
        this.provoked = false;
        this.linger = LINGER_TICKS / 2;
        this.comingBack = this.parked;
        this.wind(false);
    }

    void setBusy(boolean busy) {
        this.busy = busy;
    }

    boolean isBusy() {
        return this.busy;
    }

    boolean isJoyriding() {
        return this.joyriding;
    }

    void setJoyriding(boolean joyriding) {
        this.joyriding = joyriding;
    }

    boolean isLingering() {
        return this.linger > 0;
    }

    boolean takePunt() {
        boolean was = this.punted;
        this.punted = false;
        return was;
    }

    boolean isScattering() {
        return this.scatterIn >= 0;
    }

    Vec3 threat() {
        return this.threat;
    }

    boolean countDownScatter() {
        if (this.scatterIn > 0) {
            this.scatterIn--;
        }
        return this.scatterIn == 0;
    }

    void stopScatter() {
        this.scatterIn = -1;
        this.threat = null;
    }

    public void settleDown() {
        this.stopScatter();
        this.linger = 0;
        this.keep = 0;
    }

    boolean isBlocked() {
        return this.blocked;
    }

    private void begin(RollyState state) {
        this.ticks = 0;
        this.ball.setRollState(state);
    }

    void curl() {
        this.keep = KEEP_TICKS;
        RollyState state = this.ball.rollState();
        if (state == RollyState.WALKING) {
            this.mob.getNavigation().stop();
            this.begin(RollyState.CURLING);
            this.ball.setShellArmor(true);
            this.mob.playSound(AntarchySoundEvents.ROLLY_POLLY_WHEEL_MODE.get(), 0.8F, this.mob.getVoicePitch());
        } else if (state == RollyState.SETTLING) {
            this.begin(RollyState.BALL);
        }
    }

    void wind(boolean winding) {
        if (winding && this.ball.rollState() == RollyState.BALL) {
            this.begin(RollyState.WINDING);
        } else if (!winding && this.ball.rollState() == RollyState.WINDING) {
            this.begin(RollyState.BALL);
        }
    }

    void launch(Vec3 direction, double speed, boolean strikes, Player by) {
        this.begin(RollyState.BALL);
        this.keep = KEEP_TICKS;
        this.drive = null;
        this.struck.clear();
        this.striking = strikes;
        this.punter = by;
        Vec3 push = direction.scale(speed / TICKS);
        this.mob.setDeltaMovement(push.x, Math.max(0.0D, this.mob.getDeltaMovement().y), push.z);
        EntityMotionSync.mark(this.mob);
    }

    void hop(double height, double seconds) {
        double ticks = Math.max(4.0D, seconds * TICKS);
        Vec3 motion = this.mob.getDeltaMovement();
        this.mob.setDeltaMovement(motion.x, Math.min(MOST_HOP, (height / ticks + GRAVITY * ticks / 2.0D) * 1.06D), motion.z);
        EntityMotionSync.mark(this.mob);
    }

    public boolean takesPunt(Entity by) {
        if (!(by instanceof Player player) || !this.isCurled() || this.mob.isTame() && !this.mob.isOwnedBy(player)) {
            return false;
        }
        if (!this.mob.level().isClientSide() && this.ball.rollState().isBall()) {
            this.punt(player);
        }
        return true;
    }

    private void punt(Player player) {
        Vec3 way = RollyGround.flat(RollyGround.toLocal(this.mob, player.getLookAngle()));
        if (way == Vec3.ZERO) {
            way = RollyGround.facing(this.mob.getYRot());
        }
        boolean hard = player.isSprinting();
        this.stopScatter();
        this.launch(way, pace(hard ? SPRINT_PUNT : PUNT), true, player);
        this.sentOff();
        this.mob.playSound(hard ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.8F);
        this.mob.playSound(AntarchySoundEvents.ROLLY_POLLY_ROLL.get(), 1.0F, hard ? 1.2F : 1.0F);
        this.dust(hard ? 14 : 8);
    }

    private void sentOff() {
        this.linger = LINGER_TICKS;
        this.punted = true;
        this.comingBack = this.parked;
    }

    public void startle(LivingEntity by) {
        for (TamableAnimal other : this.mob.level().getEntitiesOfClass(TamableAnimal.class, this.mob.getBoundingBox().inflate(12.0D, 6.0D, 12.0D),
                other -> other instanceof RollyBall && !other.isTame() && other.isAlive())) {
            RollyRoll roll = ((RollyBall) other).roll();
            if (!roll.isScattering()) {
                roll.scatterIn = other == this.mob ? 0 : 3 + (int) (other.distanceTo(this.mob) * 1.5F) + other.getRandom().nextInt(4);
                roll.threat = by.position();
            }
        }
    }

    void drive(Vec3 direction, double speed) {
        this.drive = direction;
        this.driveSpeed = speed;
    }

    void brake() {
        this.drive(Vec3.ZERO, 0.0D);
    }

    boolean driveTo(Vec3 spot, double speed, double stopAt) {
        Vec3 to = RollyGround.toLocal(this.mob, spot.subtract(this.mob.position()));
        double distance = to.horizontalDistance() - stopAt;
        if (distance <= 0.0D && Math.abs(to.y) < 2.0D) {
            this.path = null;
            this.brake();
            return true;
        }
        if (--this.repath <= 0) {
            this.repath = 10;
            Path found = this.mob.getNavigation().createPath(BlockPos.containing(spot), 0);
            if (found != null || this.mob.onGround()) {
                this.path = found;
            }
        }
        Vec3 way = to;
        while (this.path != null && !this.path.isDone()) {
            Vec3 node = RollyGround.toLocal(this.mob, this.path.getNextEntityPos(this.mob).subtract(this.mob.position()));
            if (node.horizontalDistance() > 0.7D) {
                way = node;
                break;
            }
            this.path.advance();
        }
        this.drive(RollyGround.flat(way), Math.min(speed, Math.sqrt(2.0D * PUSH * TICKS * 0.6D * Math.max(0.05D, distance)) + 0.4D));
        return false;
    }

    void face(Vec3 direction, float most) {
        if (direction.horizontalDistanceSqr() < TINY) {
            return;
        }
        float wanted = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float turn = Mth.wrapDegrees(wanted - this.mob.getYRot());
        this.turnTo(this.mob.getYRot() + Math.max(-most, Math.min(most, turn)));
    }

    private void turnTo(float yaw) {
        this.mob.setYRot(yaw);
        this.mob.setYBodyRot(yaw);
        this.mob.setYHeadRot(yaw);
        this.mob.setXRot(0.0F);
    }

    public float stepHeight() {
        if (this.drive != null) {
            return 1.0F;
        }
        double speed = this.speed();
        return (float) Math.max(SMALLEST_STEP, Math.min(1.0D, (speed * speed - 1.0D) / CLIMB_COST));
    }

    public boolean isRollingFast() {
        return this.isCurled() && this.speed() > 1.5D;
    }

    public void tick() {
        RollyState state = this.ball.rollState();
        this.spin.tick(this.mob, state);
        if (this.mob.level().isClientSide()) {
            return;
        }
        this.ticks++;
        if (state.ticks() > 0 && this.ticks >= state.ticks()) {
            switch (state) {
                case CURLING -> this.begin(RollyState.BALL);
                case SETTLING -> {
                    this.begin(RollyState.UNCURLING);
                    this.ball.setShellArmor(false);
                    this.mob.playSound(AntarchySoundEvents.ROLLY_POLLY_NORMAL_MODE.get(), 0.8F, this.mob.getVoicePitch());
                }
                default -> this.begin(RollyState.WALKING);
            }
        }
        this.keep = Math.max(0, this.keep - 1);
        boolean still = this.speed() < 0.8D && (this.mob.onGround() || this.mob.isInWater());
        this.rest = still && this.isReady() ? this.rest + 1 : 0;
        if (still && this.linger > 0) {
            this.linger--;
        }
        if (this.speed() < 1.5D && this.ball.rollState() == RollyState.BALL && this.ticks > 2) {
            this.striking = false;
            this.punter = null;
        }
        if (this.keep <= 0 && this.linger <= 0 && this.rest > 5) {
            this.settle = this.spin.toUpright() * RollySpin.radius(this.mob);
            this.begin(RollyState.SETTLING);
        }
        this.spareFarmland();
        this.rumble();
    }

    private void spareFarmland() {
        if (this.mob.fallDistance > 0.0F && this.mob.fallDistance < 3.0F) {
            BlockPos pos = this.mob.blockPosition();
            for (int i = 0; i < 4; i++) {
                if (this.mob.level().getBlockState(pos.below(i)).is(Blocks.FARMLAND)) {
                    this.mob.fallDistance = 0.0F;
                    return;
                }
            }
        }
    }

    private void rumble() {
        double speed = this.speed();
        this.soundWait = Math.max(0, this.soundWait - 1);
        if (this.ball.rollState() == RollyState.BALL && this.mob.onGround() && speed > 1.5D && this.soundWait <= 0) {
            this.soundWait = SOUND_TICKS;
            this.mob.playSound(AntarchySoundEvents.ROLLY_POLLY_ROLL.get(), (float) Math.min(0.9D, 0.3D + speed * 0.06D), (float) Math.min(1.3D, 0.75D + speed * 0.04D));
        }
    }

    public void travel() {
        RollyState state = this.ball.rollState();
        Vec3 motion = this.mob.getDeltaMovement();
        boolean grounded = this.mob.onGround();
        boolean wet = this.mob.isInWater() || this.mob.isInLava();
        boolean driven = this.drive != null && state == RollyState.BALL;
        Vec3 flat = new Vec3(motion.x, 0.0D, motion.z);
        switch (state) {
            case BALL -> {
                if (driven && (grounded || wet)) {
                    flat = this.steer(flat);
                } else if (grounded) {
                    flat = slowed(flat);
                }
            }
            case SETTLING -> {
                double f = (this.ticks + 0.5D) / RollyState.SETTLING.ticks();
                flat = RollyGround.facing(this.mob.getYRot()).scale(this.settle * 6.0D * f * (1.0D - f) / RollyState.SETTLING.ticks());
            }
            default -> flat = flat.scale(grounded ? 0.5D : 0.98D);
        }
        double fall = motion.y;
        if (wet) {
            flat = flat.scale(0.9D);
            fall = fall * 0.8D - (this.mob.isNoGravity() ? 0.0D : GRAVITY / 4.0D);
        } else if (!this.mob.isNoGravity()) {
            fall = (fall - GRAVITY) * 0.98D;
        }
        Vec3 before = this.mob.position();
        this.mob.move(MoverType.SELF, new Vec3(flat.x, fall, flat.z));
        Vec3 moved = RollyGround.toLocal(this.mob, this.mob.position().subtract(before));
        double x = flat.x;
        double z = flat.z;
        double y = Math.abs(fall - moved.y) > TINY ? 0.0D : fall;
        boolean hitX = Math.abs(x - moved.x) > TINY;
        boolean hitZ = Math.abs(z - moved.z) > TINY;
        this.blocked = hitX || hitZ;
        if (this.blocked) {
            double hard = Math.max(hitX ? Math.abs(x) : 0.0D, hitZ ? Math.abs(z) : 0.0D) * TICKS;
            double keeps = driven ? 0.0D : -BOUNCE;
            x = hitX ? x * keeps : x;
            z = hitZ ? z * keeps : z;
            if (!driven && hard > 1.5D) {
                this.knock(hard);
            }
        } else if (!driven && grounded && moved.y > 0.02D && fall <= 0.0D) {
            double speed = Math.sqrt(x * x + z * z) * TICKS;
            double left = Math.sqrt(Math.max(0.0D, speed * speed - CLIMB_COST * moved.y)) / Math.max(TINY, speed);
            x *= left;
            z *= left;
        }
        double drop = -fall * TICKS;
        if (!grounded && this.mob.onGround() && drop > SOFT_LANDING && !wet) {
            double speed = Math.sqrt(x * x + z * z) * TICKS;
            if (speed > 0.1D && state == RollyState.BALL) {
                double more = (speed + LANDING_PUSH * drop) / speed;
                x *= more;
                z *= more;
            }
            y = drop * LANDING_HOP / TICKS;
            this.knock(drop);
        }
        this.mob.setDeltaMovement(x, y, z);
        this.drive = null;
        if (state == RollyState.BALL) {
            this.lineUpAxle(x, z);
            this.hits();
        }
    }

    private static Vec3 slowed(Vec3 flat) {
        double speed = flat.length() * TICKS;
        double left = speed - (FRICTION + DRAG * speed) / TICKS;
        return left < AT_REST ? Vec3.ZERO : flat.scale(left / speed);
    }

    private Vec3 steer(Vec3 flat) {
        double speed = flat.length() * TICKS;
        double next = speed + Math.max(-PUSH, Math.min(PUSH, this.driveSpeed - speed));
        if (this.drive == Vec3.ZERO) {
            return speed < AT_REST ? Vec3.ZERO : flat.scale(Math.max(0.0D, next) / speed);
        }
        double wanted = Math.atan2(this.drive.z, this.drive.x);
        double angle = speed < 1.5D ? wanted : Math.atan2(flat.z, flat.x);
        double turn = Math.IEEEremainder(wanted - angle, Math.PI * 2.0D);
        if (Math.abs(turn) > 2.2D) {
            return flat.scale(Math.max(0.0D, speed - PUSH * 1.5D) / speed);
        }
        angle += Math.max(-STEER, Math.min(STEER, turn));
        return new Vec3(Math.cos(angle), 0.0D, Math.sin(angle)).scale(next / TICKS);
    }

    private void lineUpAxle(double x, double z) {
        if ((x * x + z * z) * TICKS * TICKS < 0.25D) {
            return;
        }
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-x, z)) - this.mob.getYRot());
        if (Math.abs(turn) > 90.0F) {
            turn = Mth.wrapDegrees(turn + 180.0F);
        }
        this.turnTo(this.mob.getYRot() + Math.max(-40.0F, Math.min(40.0F, turn)));
    }

    private void hits() {
        if (this.speed() < 0.8D) {
            return;
        }
        for (LivingEntity other : this.mob.level().getEntitiesOfClass(LivingEntity.class, this.mob.getBoundingBox().inflate(0.15D, 0.1D, 0.15D),
                other -> other != this.mob && other.isAlive())) {
            Vec3 to = RollyGround.flat(RollyGround.toLocal(this.mob, other.position().subtract(this.mob.position())));
            if (other instanceof RollyBall next) {
                if (next.rollState().isBall()) {
                    this.passOn(next.roll(), to);
                }
            } else if (this.striking && this.speed() > SLOWEST_STRIKE && this.mob.getDeltaMovement().dot(to) > 0.0D
                    && !this.struck.contains(other.getId()) && this.isWorthHitting(other)) {
                this.strike(other, to);
            }
        }
    }

    private void passOn(RollyRoll next, Vec3 to) {
        Vec3 motion = this.mob.getDeltaMovement();
        Vec3 theirs = RollyGround.toLocal(this.mob, RollyGround.toWorld(next.mob, next.mob.getDeltaMovement()));
        double along = (motion.x - theirs.x) * to.x + (motion.z - theirs.z) * to.z;
        if (along * TICKS < 1.0D) {
            return;
        }
        double given = along * PASSES_ON;
        this.mob.setDeltaMovement(motion.x - to.x * given, motion.y, motion.z - to.z * given);
        Vec3 push = RollyGround.toLocal(next.mob, RollyGround.toWorld(this.mob, new Vec3(theirs.x + to.x * given, 0.0D, theirs.z + to.z * given)));
        next.launch(RollyGround.flat(push), push.horizontalDistance() * TICKS, this.striking, this.punter);
        next.sentOff();
        this.knock(along * TICKS);
    }

    private void strike(LivingEntity other, Vec3 to) {
        Vec3 motion = this.mob.getDeltaMovement();
        double speed = motion.horizontalDistance() * TICKS;
        float damage = (float) (this.mob.getAttributeValue(Attributes.ATTACK_DAMAGE) * speed / DAMAGE_SPEED) * (this.mob.isBaby() ? 0.5F : 1.0F);
        DamageSource source = this.mob.damageSources().mobAttack(this.mob);
        if (this.punter != null) {
            source = new DamageSource(source.typeHolder(), this.mob, this.punter);
        }
        if (!this.ball.strike(other, source, damage)) {
            return;
        }
        this.struck.add(other.getId());
        this.throwAside(other, to, RollyGround.flat(motion), speed);
        this.mob.setDeltaMovement(motion.x * KEEPS_AFTER_HIT, motion.y, motion.z * KEEPS_AFTER_HIT);
        this.mob.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.7F + this.mob.getRandom().nextFloat() * 0.2F);
        if (this.mob.isTame() && other.isAlive() && this.mob.getTarget() == null && this.mob.canAttack(other)) {
            this.provoked = true;
            this.mob.setTarget(other);
        }
    }

    private void throwAside(LivingEntity other, Vec3 to, Vec3 way, double speed) {
        double side = way.z * to.x - way.x * to.z < 0.0D ? 1.0D : -1.0D;
        Vec3 off = new Vec3(way.x - side * way.z * SIDEWAYS, 0.0D, way.z + side * way.x * SIDEWAYS).normalize().scale(speed / TICKS);
        double size = other.getBbWidth() * other.getBbWidth() * other.getBbHeight();
        double give = (1.0D - Math.min(1.0D, other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))) * Math.min(1.0D, 2.5D / size)
                * AntarchySettings.rollyPollyBowlingKnockback() / USUAL_KNOCKBACK;
        if (give < 0.05D) {
            return;
        }
        Vec3 thrown = RollyGround.toLocal(other, RollyGround.toWorld(this.mob, off)).scale(give);
        other.setDeltaMovement(thrown.x, (4.5D + 0.28D * speed) / TICKS * Math.min(1.0D, give), thrown.z);
        EntityMotionSync.mark(other);
        if (give > 0.4D && other.isAlive()) {
            if (other instanceof PackBug bug) {
                bug.bowledOver();
            }
            this.ball.slow(other, DOWN_TICKS);
        }
    }

    private boolean isWorthHitting(LivingEntity other) {
        if (other == this.mob.getTarget()) {
            return true;
        }
        if (other instanceof Player || other instanceof TamableAnimal pet && pet.isTame() || other instanceof PackBug bug && bug.servesPlayer()) {
            return false;
        }
        LivingEntity after = other instanceof Mob hunter ? hunter.getTarget() : null;
        if (after != null && (after == this.mob || after == this.punter || after == this.mob.getOwner())) {
            return true;
        }
        return other instanceof Enemy && (this.punter != null || !(other instanceof NeutralMob neutral) || neutral.isAngry());
    }

    private void knock(double speed) {
        this.mob.playSound(SoundEvents.RAVAGER_STEP, (float) Math.min(0.8D, 0.15D + speed * 0.05D), 1.3F);
        this.dust(Math.min(10, (int) speed));
    }

    void dust(int count) {
        if (!(this.mob.level() instanceof ServerLevel level) || !this.mob.onGround()) {
            return;
        }
        BlockState state = level.getBlockState(this.mob.getOnPos());
        if (state.getRenderShape() != RenderShape.INVISIBLE) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), this.mob.getX(), this.mob.getY(0.1D), this.mob.getZ(),
                    count, 0.3D, 0.05D, 0.3D, 0.1D);
        }
    }
}
