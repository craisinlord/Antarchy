package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityHooks;
import net.minecraft.world.entity.LivingEntity;

public final class RangedArc {
    private static final double LIFT_PER_BLOCK = 0.2D;
    // vanilla throwers aim this far below the eyes
    private static final double EYE_DROP = 1.1D;

    private RangedArc() {
    }

    // 1 if the shot falls down the whole way, -1 if it falls up
    public static double lift(LivingEntity shooter, LivingEntity target) {
        if (GravityApi.isGravityInverted(shooter)) {
            return -1.0D;
        }
        boolean startsInverted = GravityHooks.isInInvertedRegion(shooter);
        double start = startsInverted ? -1.0D : 1.0D;
        if (startsInverted == GravityHooks.isInInvertedRegion(target)) {
            return start;
        }
        double climb = target.getY() - shooter.getY();
        if (climb == 0.0D) {
            return start;
        }
        double crossing = Math.max(0.0D, Math.min(1.0D, (ThoraxisUndersideManager.GRAVITY_FLIP_Y - shooter.getY()) / climb));
        double after = 1.0D - crossing;
        return start * (1.0D - 2.0D * after * after);
    }

    public static double bodyY(LivingEntity shooter, LivingEntity target, double vanillaY) {
        return aimY(target, vanillaY, target.getBbHeight() / 6.0D, lift(shooter, target));
    }

    public static double throwEyeY(LivingEntity shooter, LivingEntity target, double eyeY) {
        return throwEyeY(target, eyeY, lift(shooter, target));
    }

    // witches pick the potion by distance too, so fix the arc through the aim height
    public static double witchEyeY(LivingEntity witch, LivingEntity target, double eyeY) {
        double lift = lift(witch, target);
        double aimed = throwEyeY(target, eyeY, lift);
        if (lift == 1.0D) {
            return aimed;
        }
        double x = target.getX() + target.getDeltaMovement().x - witch.getX();
        double z = target.getZ() + target.getDeltaMovement().z - witch.getZ();
        aimed -= Math.sqrt(x * x + z * z) * LIFT_PER_BLOCK * (1.0D - lift);
        // she aims from her feet but throws from her head
        return GravityApi.isGravityInverted(witch) ? aimed : aimed - (witch.getEyeY() - witch.getY()) * (1.0D - lift);
    }

    private static double throwEyeY(LivingEntity target, double eyeY, double lift) {
        double belowMiddle = target.getBbHeight() * 0.5D - target.getEyeHeight() + EYE_DROP;
        return aimY(target, eyeY - EYE_DROP, belowMiddle, lift) + EYE_DROP;
    }

    private static double aimY(LivingEntity target, double vanillaY, double belowMiddle, double lift) {
        if (lift == 1.0D && !GravityApi.isGravityInverted(target)) {
            return vanillaY;
        }
        return target.getBoundingBox().getCenter().y - belowMiddle * lift;
    }
}
