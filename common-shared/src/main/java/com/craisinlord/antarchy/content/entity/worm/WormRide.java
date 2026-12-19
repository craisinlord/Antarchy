package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.entity.WormHookProjectileEntity;
import com.craisinlord.antarchy.content.util.WormTow;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class WormRide {
    private static final int BOLT = 160;
    private static final int COAST = 15;
    private static final int STUCK = 30;
    private static final double CRAWL_HEAD = 1.75D;
    private static final double LOOK = 5.0D;
    private static final double STEP_UP = 1.1D;
    private static final double STEP_DOWN = 2.5D;
    private static final float SWERVE = 9.0F;

    private final WormHunt hunt;
    private final WormEntity worm;
    @Nullable
    private WormHookProjectileEntity hook;
    private int left;
    private int stuck;
    private float bend;

    WormRide(WormHunt hunt, WormEntity worm) {
        this.hunt = hunt;
        this.worm = worm;
    }

    public boolean hook(WormHookProjectileEntity by) {
        WormAct act = this.worm.act();
        if (this.hook != null || act == WormAct.BURIED || act == WormAct.RUN || !this.worm.isAlive()
                || this.worm.isPassenger() || this.worm.getGrowthStage() == WormEntity.GrowthStage.SMALL) {
            return false;
        }
        this.hook = by;
        this.hunt.sound(AntarchySoundEvents.MOLEWORM_HURT.get(), 1.2F, 0.85F);
        return true;
    }

    public boolean isRunning() {
        return this.worm.act() == WormAct.RUN;
    }

    public Vec3 knot() {
        boolean above = this.worm.act().isAbove();
        float[] row = this.worm.isLarge() ? this.hunt.row() : null;
        if (row == null) {
            return this.hunt.forward(this.worm.position(), above ? -0.8D : 0.0D).add(0.0D, 0.5D, 0.0D);
        }
        int point = above ? 0 : 4;
        return this.hunt.forward(this.worm.position(), row[point]).add(0.0D, row[point + 1] + 0.2D, 0.0D);
    }

    boolean tick() {
        if (this.hook != null && !this.hook.isAlive()) {
            this.hook = null;
            this.left = Math.min(this.left, COAST);
        }
        if (this.isRunning()) {
            this.run();
            return true;
        }
        return this.hook != null && this.start();
    }

    void drop() {
        if (this.hook != null) {
            this.hook.removeHook();
            this.hook = null;
        }
    }

    private boolean start() {
        int clock = this.worm.actTicks();
        switch (this.worm.act()) {
            case SURFACE -> this.bolt(0.0D);
            case TOPPLE -> {
                if (clock < 18) {
                    return false;
                }
                this.bolt(this.hunt.row()[6] - CRAWL_HEAD);
            }
            case RETREAT -> {
                if (clock > 8) {
                    return false;
                }
                this.bolt(this.hunt.row()[6] - CRAWL_HEAD);
            }
            case POP -> {
                if (clock < 24) {
                    return false;
                }
                this.bolt(0.0D);
            }
            case BURIED -> {
                if (!this.worm.isLarge()) {
                    this.worm.setAct(WormAct.RISE);
                } else if (!this.hunt.climbOut(this.worm.getYRot())) {
                    this.drop();
                    return false;
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void bolt(double ahead) {
        Vec3 out = this.hunt.stand(this.hunt.forward(this.worm.position(), ahead));
        if (out != null) {
            this.worm.setPos(out);
        }
        this.left = BOLT;
        this.stuck = 0;
        this.bend = 0.0F;
        this.hunt.noise = null;
        this.hunt.stop();
        this.worm.setTarget(null);
        this.worm.setOnGround(true);
        this.worm.setAct(WormAct.RUN);
    }

    private void run() {
        this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, false);
        this.stuck = this.worm.horizontalCollision ? this.stuck + 1 : 0;
        if (--this.left <= 0 || this.stuck > STUCK || this.worm.isInWater() || this.worm.isInLava()) {
            this.finish();
            return;
        }
        float yaw = this.worm.getYRot() + this.steer();
        this.worm.face(yaw);
        Vec3 way = WormHunt.direction(yaw).scale(WormTow.PACE);
        this.worm.setDeltaMovement(way.x, this.worm.getDeltaMovement().y, way.z);
        this.worm.laySlime();
        if (this.left % 24 == 0) {
            this.hunt.sound(AntarchySoundEvents.MOLEWORM_AMBIENT.get(), 1.0F, 1.1F);
        }
    }

    private float steer() {
        if (this.left % 25 == 0) {
            this.bend = (this.worm.getRandom().nextFloat() - 0.5F) * 9.0F;
        }
        float yaw = this.worm.getYRot();
        if (this.isOpen(yaw + this.bend * 3.0F)) {
            return this.bend;
        }
        float side = this.bend < 0.0F ? -1.0F : 1.0F;
        for (float turn = 20.0F; turn <= 180.0F; turn += 20.0F) {
            if (this.isOpen(yaw + turn * side)) {
                return SWERVE * side;
            }
            if (this.isOpen(yaw - turn * side)) {
                this.bend = -this.bend;
                return -SWERVE * side;
            }
        }
        return SWERVE * side;
    }

    private boolean isOpen(float yaw) {
        Vec3 way = WormHunt.direction(yaw);
        Vec3 side = new Vec3(-way.z, 0.0D, way.x).scale(0.6D);
        double y = this.worm.getY();
        for (double far = 1.0D; far <= LOOK; far++) {
            Vec3 at = this.worm.position().add(way.scale(far));
            Vec3 floor = WormLoam.ground(this.worm.level(), at.x, y, at.z);
            if (floor == null || floor.y - y > STEP_UP || y - floor.y > STEP_DOWN) {
                return false;
            }
            double up = floor.y + STEP_UP;
            if (!WormLoam.isClear(this.worm.level(), new Vec3(at.x + side.x, up, at.z + side.z))
                    || !WormLoam.isClear(this.worm.level(), new Vec3(at.x - side.x, up, at.z - side.z))) {
                return false;
            }
            y = floor.y;
        }
        return true;
    }

    private void finish() {
        this.drop();
        this.hunt.calm();
        Vec3 here = this.worm.onGround() ? this.hunt.loamHere() : null;
        if (here != null) {
            this.hunt.enter(here);
        } else {
            this.worm.setAct(WormAct.SURFACE);
        }
    }
}
