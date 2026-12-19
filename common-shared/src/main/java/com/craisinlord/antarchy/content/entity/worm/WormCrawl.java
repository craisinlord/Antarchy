package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.util.WormTow;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class WormCrawl {
    private static final float HEIGHT = 0.28F;
    private static final float SWING = 35.0F;
    private static final float NOSE = 45.0F;

    private final WormEntity worm;
    @Nullable
    private Vec3 last;
    private double along;
    private double up;
    private float lift;
    private float oldLift;
    private float pitch;
    private float oldPitch;
    private float bend;
    private float oldBend;
    private float facing;

    public WormCrawl(WormEntity worm) {
        this.worm = worm;
    }

    public void tick() {
        this.oldLift = this.lift;
        this.oldPitch = this.pitch;
        this.oldBend = this.bend;
        float turned = Mth.wrapDegrees(this.worm.getYRot() - this.facing);
        this.facing = this.worm.getYRot();
        float swing = this.worm.act() == WormAct.RUN ? WormTow.clamp(turned * 5.0F, -SWING, SWING) : 0.0F;
        this.bend += (swing - this.bend) * 0.3F;
        Vec3 here = this.worm.position();
        Vec3 moved = this.last == null ? Vec3.ZERO : here.subtract(this.last);
        this.last = here;
        boolean crawling = this.worm.act().isAbove() && this.worm.getGrowthStage() == WormEntity.GrowthStage.LARGE;
        if (!crawling || moved.lengthSqr() > 4.0D) {
            this.along = 0.0D;
            this.up = 0.0D;
        } else {
            this.along = this.along * 0.8D + moved.horizontalDistance();
            this.up = this.up * 0.8D + moved.y;
        }
        float want = this.along + Math.abs(this.up) < 0.15D ? 0.0F
                : WormTow.clamp((float) (Mth.atan2(this.up, this.along) * Mth.RAD_TO_DEG), -50.0F, 80.0F);
        this.pitch += (want - this.pitch) * (crawling ? 0.25F : 0.5F);
        this.lift += ((crawling ? HEIGHT : 0.0F) - this.lift) * 0.4F;
    }

    public float lift(float partialTick) {
        return Mth.lerp(partialTick, this.oldLift, this.lift) - this.buried(partialTick) * this.depth();
    }

    public float pitch(float partialTick) {
        float nose = Math.min(1.0F, this.buried(partialTick) * 2.5F) * NOSE;
        return Mth.lerp(partialTick, this.oldPitch, this.pitch) + (this.worm.act() == WormAct.RISE ? nose : -nose);
    }

    public float bend(float partialTick) {
        return Mth.lerp(partialTick, this.oldBend, this.bend);
    }

    private float depth() {
        return this.worm.getGrowthStage() == WormEntity.GrowthStage.SMALL ? 0.75F : 1.6F;
    }

    private float buried(float partialTick) {
        WormAct act = this.worm.act();
        if (act != WormAct.SINK && act != WormAct.RISE) {
            return 0.0F;
        }
        float time = WormTow.clamp((this.worm.actTicks() + partialTick) / act.ticks, 0.0F, 1.0F);
        float eased = time * time * (3.0F - 2.0F * time);
        return act == WormAct.SINK ? eased : 1.0F - eased;
    }
}
