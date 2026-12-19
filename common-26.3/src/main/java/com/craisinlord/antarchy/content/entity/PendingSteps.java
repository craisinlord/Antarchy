package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class PendingSteps {
    private PendingSteps() {
    }

    @Nullable
    public static Vec3 take(Entity entity) {
        InterpolationHandler steps = entity.getInterpolation();
        PositionAndRotation target = steps.target();
        if (target == null) {
            return null;
        }
        Vec3 position = target.position();
        steps.cancel();
        return position;
    }

    public static void finish(Entity entity) {
        InterpolationHandler steps = entity.getInterpolation();
        PositionAndRotation pending = steps.target();
        if (pending == null) {
            return;
        }
        PositionAndRotation target = pending.immutable();
        steps.cancel();
        entity.setPos(target.position());
        entity.setYRot(target.yRot() % 360.0F);
        entity.setXRot(target.xRot() % 360.0F);
    }
}
