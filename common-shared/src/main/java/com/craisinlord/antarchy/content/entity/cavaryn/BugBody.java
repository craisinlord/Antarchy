package com.craisinlord.antarchy.content.entity.cavaryn;

import com.craisinlord.anthology.legs.LegPlanter;
import com.craisinlord.anthology.legs.LegPose;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

public final class BugBody {
    private static final double WALK_CLIP_SPEED = 0.21D;
    private static final double LEGS_KEEP_UP = 0.4D;
    private static final float LEG_BLEND = 0.2F;
    private static final float NOSE_FOLLOWS = 0.8F;
    private static final float STEEPEST = 0.65F;
    private static final float LEAN_FOR_SPEED = 0.9F;
    private static final float MOST_LEAN = 0.35F;

    private final List<BugLegs.Leg> legs;
    private final LegPlanter planter;
    private BugMove move = BugMove.NONE;
    private int moveTicks;
    private float weight;
    private float weightO;
    private float nose;
    private float noseO;
    private float lean;
    private float leanO;
    private double speed;

    public BugBody(List<BugLegs.Leg> legs) {
        this.legs = legs;
        this.planter = new LegPlanter(BugLegs.rig(legs));
    }

    public void tick(Mob mob, BugMove current, boolean plantFeet) {
        this.moveTicks = current == this.move ? this.moveTicks + 1 : 0;
        this.move = current;
        double x = mob.getX() - mob.xo;
        double y = mob.getY() - mob.yo;
        double z = mob.getZ() - mob.zo;
        this.speed = Math.sqrt(x * x + z * z);
        this.weightO = this.weight;
        this.weight = Mth.approach(this.weight, plantFeet && this.speed < LEGS_KEEP_UP ? 1.0F : 0.0F, LEG_BLEND);
        if (this.weight <= 0.0F) {
            this.planter.reset();
        } else {
            this.planter.tick(mob, mob.yBodyRot);
        }
        this.lean(mob, x, y, z);
    }

    private void lean(Mob mob, double x, double y, double z) {
        float wantedNose = 0.0F;
        float wantedLean = 0.0F;
        if (this.move == BugMove.SWOOP || this.move == BugMove.PULL_OUT) {
            float climb = (float) Math.atan2(y, Math.max(0.05D, this.speed)) * NOSE_FOLLOWS;
            wantedNose = Math.max(-STEEPEST, Math.min(STEEPEST, climb));
        } else if (this.move == BugMove.NONE && !mob.onGround()) {
            double yaw = Math.toRadians(mob.yBodyRot);
            double forward = -x * Math.sin(yaw) + z * Math.cos(yaw);
            double right = -x * Math.cos(yaw) - z * Math.sin(yaw);
            wantedNose = capped(-forward);
            wantedLean = capped(-right);
        }
        this.noseO = this.nose;
        this.leanO = this.lean;
        this.nose += (wantedNose - this.nose) * 0.4F;
        this.lean += (wantedLean - this.lean) * 0.25F;
    }

    private static float capped(double speed) {
        return Math.max(-MOST_LEAN, Math.min(MOST_LEAN, (float) speed * LEAN_FOR_SPEED));
    }

    public float walkRate() {
        return (float) Math.max(0.5D, Math.min(2.2D, this.speed / WALK_CLIP_SPEED));
    }

    public boolean isMoving() {
        return this.speed > 0.02D;
    }

    public float legWeight(float partialTick) {
        return Mth.lerp(partialTick, this.weightO, this.weight);
    }

    public LegPose ankles(Mob mob, float partialTick) {
        return BugLegs.ankles(this.planter.pose(mob, Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot), partialTick), this.legs);
    }

    public float nose(float partialTick) {
        return Mth.lerp(partialTick, this.noseO, this.nose);
    }

    public float lean(float partialTick) {
        return Mth.lerp(partialTick, this.leanO, this.lean);
    }

    public float heldWings(float partialTick) {
        return this.move == BugMove.HUSH ? Math.min(1.0F, (this.moveTicks + partialTick) / 2.0F) : 0.0F;
    }
}
