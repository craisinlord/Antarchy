package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class PendingSteps {
    private PendingSteps() {
    }

    @Nullable
    public static Vec3 take(Entity entity) {
        InterpolationHandler steps = entity.getInterpolation();
        if (steps == null || !steps.hasActiveInterpolation()) {
            return null;
        }
        Vec3 target = steps.position();
        steps.cancel();
        return target;
    }

    public static void finish(Entity entity) {
        InterpolationHandler steps = entity.getInterpolation();
        if (steps == null || !steps.hasActiveInterpolation()) {
            return;
        }
        Vec3 position = steps.position();
        float yRot = steps.yRot();
        float xRot = steps.xRot();
        steps.cancel();
        entity.setPos(position);
        entity.setYRot(yRot % 360.0F);
        entity.setXRot(xRot % 360.0F);
    }
}
