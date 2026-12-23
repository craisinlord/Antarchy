package com.craisinlord.antarchy.content.entity.antzilla;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class LaserAttack extends AntzillaAttack {
    private static final double SWEEP = Math.toRadians(50.0D);
    private static final double FIRE_LENGTH = 3.6D;
    private static final double LENGTH = 48.0D;
    private static final double WIDTH = 1.4D;
    private static final int DAMAGE_EVERY = 4;
    static final double MOUTH_AHEAD = 8.8D;
    static final double MOUTH_UP = 6.3D;
    private static final double LASER_DISTANCE = 18.0D;
    private static final double NECK_AHEAD = 5.0D;
    private static final double MOUTH_REACH = MOUTH_AHEAD - NECK_AHEAD;
    private static final double AIM_DISTANCE = 24.0D;
    private static final double AIM_HEIGHT = 1.0D;
    private static final double CLOSEST_AIM = 10.0D;
    private static final double PITCH_FOLLOW = Math.toRadians(1.5D);
    private static final double STUTTER_RANGE = 96.0D;
    private static final double READ_BEFORE = 0.5D;
    private static final double STILL = Math.toRadians(2.0D);
    private static final double CROSS_HALF = Math.toRadians(60.0D);
    private static final double SWING = Math.toRadians(50.0D);
    private static final double SWING_TURNS = 0.875D;
    private static final double RAKE_BEYOND = 14.0D;
    private static final double RAKE_BEND = Math.toRadians(10.0D);
    private static final double RAKE_SPARE = 16.0D;

    private final boolean slow;
    private final double fires;
    private final Pattern pattern;
    private double side = 1.0D;
    private double aim;
    private double bearingBefore;
    private double rakeFrom;
    private double length = LENGTH;
    private final Set<AntzillaRibEntity> blocked = new HashSet<>();
    @Nullable
    private List<AntzillaRibEntity> ribs;
    private double from;
    private double turn;
    private double pitch;
    @Nullable
    private LivingEntity aimedAt;

    LaserAttack(AntzillaFight fight, Pattern pattern) {
        super(fight);
        this.pattern = pattern;
        this.slow = !this.boss.partWhole(AntzillaPart.SPIKES);
        this.fires = this.slow ? 5.55D : 4.5D;
    }

    @Override
    protected AntzillaAction action() {
        return this.slow ? AntzillaAction.LASER_SLOW : AntzillaAction.LASER;
    }

    @Override
    protected void script() {
        this.boss.mendHead();
        LivingEntity far = this.fight.farthest(LASER_DISTANCE);
        if (far == null && this.fight.feeding().charged(AntzillaCharge.JAWS)) {
            far = this.fight.target();
        }
        Vec3 here = this.ground();
        double aim = far == null ? this.boss.facingAngle() : AntzillaFight.angleTo(here, far.position());
        this.aimedAt = far;
        this.boss.aimAt(far);
        this.pitch = this.pitchToward(far, this.mouth());
        double side = this.fight.random().nextBoolean() ? 1.0D : -1.0D;
        this.side = side;
        this.aim = aim;
        this.from = aim - SWEEP * side;
        this.turn = SWEEP * 2.0D * side;
        this.face(aim);
        if (this.pattern != Pattern.SWEEP) {
            this.track();
            this.at(this.fires - READ_BEFORE, () -> this.bearingBefore = this.bearing());
            this.at(this.fires, this::lockPattern);
        }
        for (double whine = 0.3D; whine < this.fires - 0.5D; whine += 0.5D) {
            float pitch = 0.5F + (float) (whine / this.fires) * 1.2F;
            this.at(whine, () -> this.sound(AntzillaSounds.WHINE.get(), 2.5F, pitch));
        }
        this.at(this.fires, () -> {
            this.hold();
            this.sound(AntzillaSounds.BEAM.get(), 4.0F, 1.0F);
            this.sound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 0.7F);
            this.boss.shake(0.25F, this.span(FIRE_LENGTH));
        });
        this.at(this.fires + FIRE_LENGTH, this::stopBeam);
    }

    @Nullable
    @Override
    protected LivingEntity quarry() {
        return this.aimedAt != null && this.aimedAt.isAlive() ? this.aimedAt : super.quarry();
    }

    private double bearing() {
        LivingEntity target = this.aimedAt;
        Vec3 neck = AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), 0.0D, NECK_AHEAD);
        return target == null ? this.aim : AntzillaFight.angleTo(neck, target.position());
    }

    private void lockPattern() {
        this.aim = this.bearing();
        double moved = AntzillaFight.turnBetween(this.bearingBefore, this.aim);
        if (Math.abs(moved) > STILL) {
            this.side = Math.signum(moved);
        }
        if (this.pattern == Pattern.RAKE && this.aimedAt != null) {
            Vec3 neck = AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), 0.0D, NECK_AHEAD);
            double distance = this.aimedAt.position().subtract(neck).horizontalDistance();
            this.rakeFrom = distance + RAKE_BEYOND;
            this.length = Math.max(LENGTH, this.rakeFrom + RAKE_SPARE);
        }
    }

    private double angleAt(double part) {
        return switch (this.pattern) {
            case SWEEP -> this.from + this.turn * part;
            case CROSS -> this.aim + this.side * CROSS_HALF * (1.0D - 2.0D * part);
            case PENDULUM -> this.aim + this.side * SWING * Math.cos(Math.PI * 2.0D * SWING_TURNS * part);
            case RAKE -> this.aim + this.side * RAKE_BEND * Math.sin(Math.PI * part);
        };
    }

    private Vec3 mouth() {
        return AntzillaFight.local(this.boss.position(), this.boss.facingAngle(), 0.0D, MOUTH_AHEAD).add(0.0D, MOUTH_UP, 0.0D);
    }

    private Vec3 mouth(double angle) {
        return this.boss.position().add(mouth(this.boss.facingAngle(), angle));
    }

    static Vec3 mouth(double facing, double angle) {
        Vec3 neck = AntzillaFight.off(Vec3.ZERO, facing, NECK_AHEAD);
        return AntzillaFight.off(neck, angle, MOUTH_REACH).add(0.0D, MOUTH_UP, 0.0D);
    }

    @Override
    protected void everyTick(long now) {
        double time = this.time();
        if (time < this.fires || time > this.fires + FIRE_LENGTH) {
            return;
        }
        double part = Math.min(1.0D, (time - this.fires) / FIRE_LENGTH);
        double angle = this.angleAt(part);
        Vec3 mouth = this.mouth(angle);
        if (this.pattern == Pattern.RAKE) {
            double ground = Mth.lerp(part, this.rakeFrom, CLOSEST_AIM);
            double height = (this.aimedAt == null ? this.boss.getY() : this.aimedAt.getY()) + AIM_HEIGHT;
            this.pitch = Math.atan2(mouth.y - height, Math.max(CLOSEST_AIM, ground));
        } else if (this.aimedAt != null && this.aimedAt.isAlive()) {
            double wanted = this.pitchToward(this.aimedAt, mouth);
            this.pitch += Math.clamp(wanted - this.pitch, -PITCH_FOLLOW, PITCH_FOLLOW);
        }
        Vec3 direction = direction(angle, this.pitch);
        double length = this.reach(mouth, direction);
        this.boss.showBeam((float) angle, (float) length, (float) this.pitch);
        if (now % DAMAGE_EVERY == 0) {
            this.burn(mouth, direction, length);
        }
    }

    private double pitchToward(@Nullable LivingEntity far, Vec3 mouth) {
        double distance = AIM_DISTANCE;
        double height = this.boss.getY() + AIM_HEIGHT;
        if (far != null) {
            distance = Math.max(CLOSEST_AIM, Math.hypot(far.getX() - mouth.x, far.getZ() - mouth.z));
            height = far.getY() + AIM_HEIGHT;
        }
        return Math.atan2(mouth.y - height, distance);
    }

    static Vec3 direction(double angle, double pitch) {
        double level = Math.cos(pitch);
        return new Vec3(Math.sin(angle) * level, -Math.sin(pitch), Math.cos(angle) * level);
    }

    private double reach(Vec3 mouth, Vec3 direction) {
        Vec3 end = mouth.add(direction.scale(this.length));
        BlockHitResult wall = this.fight.level().clip(new ClipContext(mouth, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.boss));
        if (wall.getType() == HitResult.Type.MISS) {
            return this.length;
        }
        if (this.ribs == null) {
            this.ribs = this.boss.ribs();
        }
        for (AntzillaRibEntity rib : this.ribs) {
            if (!rib.isRemoved() && rib.standing() && rib.owns(wall.getBlockPos())) {
                this.blocked.add(rib);
                break;
            }
        }
        return wall.getLocation().distanceTo(mouth);
    }

    private void burn(Vec3 mouth, Vec3 direction, double length) {
        Vec3 end = mouth.add(direction.scale(length));
        AABB box = new AABB(mouth, end).inflate(WIDTH + 1.0D);
        for (LivingEntity victim : this.fight.level().getEntitiesOfClass(LivingEntity.class, box, this.boss::canTargetEntity)) {
            Vec3 center = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
            double along = center.subtract(mouth).dot(direction);
            if (along < 0.0D || along > length) {
                continue;
            }
            Vec3 nearest = mouth.add(direction.scale(along));
            double across = Math.hypot(center.x - nearest.x, center.z - nearest.z);
            double height = Math.abs(center.y - nearest.y);
            if (across < WIDTH + victim.getBbWidth() * 0.5D && height < WIDTH + victim.getBbHeight() * 0.5D) {
                this.fight.hit(victim, AntzillaStrike.Kind.LASER, mouth);
            }
        }
    }

    private void stopBeam() {
        this.boss.hideBeam();
        for (AntzillaRibEntity rib : this.blocked) {
            rib.crumble();
        }
        this.blocked.clear();
    }

    @Override
    void partHit(String hitPart, float amount) {
        if ("head".equals(hitPart) && this.time() < this.fires) {
            this.sound(AntzillaSounds.CRACK.get(), 2.0F, 0.95F + this.fight.random().nextFloat() * 0.15F);
            this.stutter();
        }
    }

    private void stutter() {
        this.boss.cutSound(AntzillaSounds.WHINE.get(), STUTTER_RANGE);
        float pitch = 0.5F + (float) (this.time() / this.fires) * 0.8F;
        double back = this.time() + 0.15D;
        if (back < this.fires - 0.5D) {
            this.at(back, () -> this.sound(AntzillaSounds.WHINE.get(), 2.5F, pitch));
        }
    }

    @Override
    void partBroken(AntzillaPart part) {
        if (part == AntzillaPart.HEAD && this.time() < this.fires) {
            this.fight.startNext(new MisfireAttack(this.fight));
            this.finishNow();
        }
    }

    @Override
    protected void stop() {
        this.boss.aimAt(null);
        this.stopBeam();
        this.fight.feeding().spend(AntzillaCharge.JAWS);
    }

    static final class MisfireAttack extends AntzillaAttack {
        MisfireAttack(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.MISFIRE;
        }

        @Override
        protected void script() {
            this.hold();
            Vec3 head = this.boss.position().add(AntzillaFight.off(Vec3.ZERO, this.boss.facingAngle(), MOUTH_AHEAD)).add(0.0D, MOUTH_UP, 0.0D);
            this.sound(AntzillaSounds.MISFIRE.get(), 4.0F, 1.0F);
            this.boss.shake(1.0F, 12);
            this.fight.effects().broken(head);
            this.at(1.3D, () -> {
                this.boss.shake(0.8F, 8);
                this.sound(AntzillaSounds.THUMP.get(), 3.0F, 0.8F);
                this.fight.effects().slam(this.ground(), 8.0D);
            });
        }
    }

    enum Pattern {
        SWEEP,
        CROSS,
        PENDULUM,
        RAKE
    }
}
