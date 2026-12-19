package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.legs.LegDefinition;
import com.craisinlord.anthology.legs.LegPlanter;
import com.craisinlord.anthology.legs.LegPose;
import com.craisinlord.anthology.legs.LegRig;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class JerryBody {
    private static final double STRIDE = 1.1D;
    private static final int STEP_TICKS = 4;
    private static final double STEP_HEIGHT = 0.55D;
    private static final LegRig RIG = LegRig.builder()
            .leg(leg("rightFront", 2.056D, 0.046D, 1.024D, 0))
            .leg(leg("rightBack", 1.864D, 0.057D, -0.992D, 1))
            .leg(leg("leftFront", -2.056D, 0.046D, 1.024D, 1))
            .leg(leg("leftBack", -1.864D, 0.057D, -0.992D, 0))
            .tilt(16.0F, 14.0F, 0.25F)
            .probe(1.4D, 1.6D)
            .build();
    private static final float SPRING = 0.32F;
    private static final float SETTLES = 0.34F;
    private static final float LEAN = (float) Math.toRadians(15.0D);
    private static final float ROLL = 0.09F;
    private static final int LANDING_TICKS = 4;
    private static final int BITE_EVERY = 20;
    private static final int GULP_EVERY = 10;

    private final LegPlanter legs = new LegPlanter(RIG);
    private JerryEntity.Stage stage;
    private JerryMove move = JerryMove.NONE;
    private boolean wasOnGround = true;
    private int held;
    private int landing;
    private float height = 1.0F;
    private float heightO = 1.0F;
    private float speed;
    private float dip;
    private float dipO;
    private float lean;
    private float leanO;
    private float roll;
    private float rollO;
    private float weight;
    private float weightO;

    private static LegDefinition leg(String name, double right, double up, double ahead, int group) {
        return new LegDefinition(name, new Vec3(right, up, ahead), STRIDE, STEP_TICKS, STEP_HEIGHT, group);
    }

    public void tick(JerryEntity jerry) {
        JerryMove now = jerry.move();
        boolean ground = jerry.onGround();
        boolean gamma = jerry.getStage() == JerryEntity.Stage.GAMMA;
        this.heightO = this.height;
        this.dipO = this.dip;
        this.leanO = this.lean;
        this.rollO = this.roll;
        this.weightO = this.weight;
        if (this.stage != jerry.getStage()) {
            if (this.stage != null) {
                this.speed += 0.2F;
            }
            this.stage = jerry.getStage();
        }
        this.landing = Math.max(0, this.landing - 1);
        if (gamma) {
            this.stand(jerry, now, ground);
        } else {
            this.squash(jerry, now, ground);
        }
        this.speed += (this.wantedHeight(now) - this.height) * SPRING - this.speed * SETTLES;
        this.height = Math.max(0.5F, Math.min(1.45F, this.height + this.speed));
        this.move = now;
        this.wasOnGround = ground;
    }

    private float wantedHeight(JerryMove now) {
        return now == JerryMove.CROUCH ? 0.6F : now == JerryMove.SWALLOW ? 0.92F : 1.0F;
    }

    private void squash(JerryEntity jerry, JerryMove now, boolean ground) {
        if (now == JerryMove.LEAP && this.move != JerryMove.LEAP) {
            this.speed += 0.3F;
        }
        if (ground != this.wasOnGround) {
            this.speed += ground ? -0.18F : 0.1F;
        }
        this.held = jerry.host() == null ? 0 : this.held + 1;
        if (this.held % BITE_EVERY == 1) {
            this.speed -= 0.16F;
        }
        if (now == JerryMove.SWALLOW && jerry.moveTicks() % GULP_EVERY == 1) {
            this.speed += 0.13F;
        }
    }

    private void stand(JerryEntity jerry, JerryMove now, boolean ground) {
        if (ground && !this.wasOnGround) {
            this.landing = LANDING_TICKS;
        }
        boolean flies = now == JerryMove.SNAP || now == JerryMove.POUNCE;
        float wantedDip = now == JerryMove.POUNCE_TELL ? 0.34F : now == JerryMove.SNAP_TELL ? 0.22F : this.landing > 0 ? 0.36F : 0.0F;
        boolean winds = now == JerryMove.POUNCE_TELL || now == JerryMove.SNAP_TELL;
        this.dip += (wantedDip - this.dip) * (this.landing > 0 ? 0.5F : 0.25F);
        this.lean += ((winds ? LEAN : 0.0F) - this.lean) * (winds ? 0.2F : 0.4F);
        this.roll = now == JerryMove.SHAKE ? Mth.sin(jerry.moveTicks() * 2.2F) * ROLL : this.roll * 0.5F;
        if (ground && !flies && GravityApi.getGravityDirection(jerry) == GravityDirection.DOWN) {
            if (this.weight <= 0.0F) {
                this.legs.reset();
            }
            this.weight = Math.min(1.0F, this.weight + 0.34F);
            this.legs.tick(jerry, jerry.yBodyRot);
        } else {
            this.weight = Math.max(0.0F, this.weight - 0.34F);
        }
    }

    public float height(float partialTick) {
        return Mth.lerp(partialTick, this.heightO, this.height);
    }

    public float dip(float partialTick) {
        return Mth.lerp(partialTick, this.dipO, this.dip);
    }

    public float lean(float partialTick) {
        return Mth.lerp(partialTick, this.leanO, this.lean);
    }

    public float roll(float partialTick) {
        return Mth.lerp(partialTick, this.rollO, this.roll);
    }

    public float legWeight(float partialTick) {
        return Mth.lerp(partialTick, this.weightO, this.weight);
    }

    public LegPose legs(JerryEntity jerry, float partialTick) {
        return this.legs.pose(jerry, Mth.rotLerp(partialTick, jerry.yBodyRotO, jerry.yBodyRot), partialTick);
    }
}
