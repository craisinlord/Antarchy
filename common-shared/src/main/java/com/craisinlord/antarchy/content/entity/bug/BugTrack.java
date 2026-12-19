package com.craisinlord.antarchy.content.entity.bug;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// server doesnt know player speed so track position
final class BugTrack {
    private static final double SMOOTHING = 0.25D;
    private static final double TELEPORT = 2.0D;

    @Nullable
    private LivingEntity watched;
    private Vec3 last = Vec3.ZERO;
    private Vec3 speed = Vec3.ZERO;

    void tick(@Nullable LivingEntity target) {
        if (target == null) {
            this.watched = null;
            this.speed = Vec3.ZERO;
            return;
        }
        Vec3 now = target.position();
        if (target != this.watched || now.distanceToSqr(this.last) > TELEPORT * TELEPORT) {
            this.watched = target;
            this.speed = Vec3.ZERO;
        } else {
            Vec3 step = now.subtract(this.last);
            this.speed = this.speed.lerp(new Vec3(step.x, 0.0D, step.z), SMOOTHING);
        }
        this.last = now;
    }

    Vec3 speed() {
        return this.speed;
    }
}
