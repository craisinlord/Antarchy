package com.craisinlord.antarchy.content.entity.antzilla;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class AntzillaPose {
    private static final Vec3 RIGHT_CLAW_REST = new Vec3(2.2D, 7.0D, 11.0D);
    private static final double CAUGHT_FROM = 1.7D;
    private static final double CAUGHT_STEP = 0.1D;
    private static final double[][] CAUGHT_CLAW = {
            {12.0D, 1.8D, 1.2D},
            {11.7D, 1.8D, 1.2D},
            {11.7D, 2.0D, 1.2D},
            {11.7D, 2.2D, 1.4D},
            {11.7D, 2.9D, 1.7D},
            {11.8D, 4.6D, 2.3D},
            {11.7D, 6.5D, 2.8D},
            {11.6D, 7.4D, 2.9D},
            {11.4D, 7.8D, 2.9D},
            {10.8D, 9.0D, 3.0D},
            {10.6D, 9.6D, 3.0D},
            {10.4D, 10.2D, 3.1D},
            {10.1D, 10.5D, 3.2D},
            {10.1D, 10.9D, 3.2D},
            {10.2D, 10.7D, 3.2D},
            {10.2D, 10.3D, 3.2D},
            {10.1D, 10.1D, 3.2D},
            {10.1D, 10.5D, 3.2D},
            {10.1D, 10.9D, 3.2D},
            {10.1D, 10.7D, 3.2D},
            {10.1D, 10.3D, 3.2D},
            {10.2D, 10.2D, 3.2D},
            {10.1D, 10.5D, 3.2D},
            {10.1D, 10.9D, 3.2D},
            {10.2D, 10.7D, 3.2D},
            {10.2D, 10.3D, 3.2D},
            {10.1D, 10.1D, 3.2D},
            {10.1D, 10.5D, 3.2D},
            {10.1D, 10.9D, 3.2D},
            {10.1D, 10.7D, 3.2D},
            {10.1D, 10.3D, 3.2D},
            {10.2D, 10.2D, 3.2D},
            {10.1D, 10.5D, 3.2D},
            {8.9D, 11.9D, 4.0D},
            {6.7D, 14.2D, 5.4D},
            {4.5D, 16.0D, 6.1D},
            {4.4D, 16.2D, 6.2D},
            {4.1D, 16.3D, 6.2D},
            {11.0D, 7.5D, 3.5D},
            {11.5D, 1.2D, 1.3D}
    };

    private AntzillaPose() {
    }

    static Vec3 caughtClaw(double time) {
        double index = Math.clamp((time - CAUGHT_FROM) / CAUGHT_STEP, 0.0D, CAUGHT_CLAW.length - 1.0D);
        int low = Mth.floor(index);
        int high = Math.min(low + 1, CAUGHT_CLAW.length - 1);
        double f = index - low;
        double[] a = CAUGHT_CLAW[low];
        double[] b = CAUGHT_CLAW[high];
        return new Vec3(Mth.lerp(f, a[0], b[0]), Mth.lerp(f, a[1], b[1]), Mth.lerp(f, a[2], b[2]));
    }

    static Vec3 shift(String part, AntzillaAction action, double time) {
        return switch (action) {
            case SCISSORS -> part.endsWith("_claw") || part.endsWith("_arm")
                    ? toward(part, time, 4.2D, 5.1D, 6.4D, 6.8D, 7.0D, -6.0D, part.endsWith("_claw") ? -5.0D : -2.0D) : Vec3.ZERO;
            case GRAB -> part.startsWith("right_") && !part.endsWith("legs")
                    ? toward(part, time, 1.2D, 1.75D, 3.0D, 3.4D, 8.0D, -6.0D, part.endsWith("_claw") ? -8.0D : -3.0D) : Vec3.ZERO;
            case GRAB_CAUGHT -> "right_claw".equals(part) ? caughtClaw(time).subtract(RIGHT_CLAW_REST) : Vec3.ZERO;
            case LASER, LASER_SLOW, MISFIRE -> "head".equals(part) ? lowered(action, time) : Vec3.ZERO;
            case SWAT -> "abdomen".equals(part) ? toward(part, time, 0.4D, 1.6D, 3.2D, 3.8D, 1.0D, 0.5D, 3.5D) : Vec3.ZERO;
            case SWAT_LEFT -> "abdomen".equals(part) ? toward(part, time, 0.4D, 1.6D, 3.2D, 3.8D, 1.0D, 0.5D, -3.5D) : Vec3.ZERO;
            case CHARGE_LOOKBACK -> "abdomen".equals(part) ? toward(part, time, 5.0D, 6.2D, 7.8D, 8.3D, 1.0D, 0.5D, 3.5D) : Vec3.ZERO;
            case CHARGE_LOOKBACK_LEFT -> "abdomen".equals(part) ? toward(part, time, 5.0D, 6.2D, 7.8D, 8.3D, 1.0D, 0.5D, -3.5D) : Vec3.ZERO;
            default -> Vec3.ZERO;
        };
    }

    private static Vec3 lowered(AntzillaAction action, double time) {
        boolean misfire = action == AntzillaAction.MISFIRE;
        double end = misfire ? 5.4D : action.length() - 1.0D;
        return toward("head", time, 0.3D, 1.8D, end, end + 0.8D, misfire ? 3.9D : 3.4D, misfire ? -3.0D : -1.6D, 0.0D);
    }

    private static Vec3 toward(String part, double time, double leave, double arrive, double stay, double back,
                               double ahead, double up, double right) {
        double amount;
        if (time <= leave || time >= back) {
            amount = 0.0D;
        } else if (time < arrive) {
            amount = smooth((time - leave) / (arrive - leave));
        } else if (time <= stay) {
            amount = 1.0D;
        } else {
            amount = 1.0D - smooth((time - stay) / (back - stay));
        }
        double side = part.startsWith("left_") ? -right : right;
        return new Vec3(ahead * amount, up * amount, side * amount);
    }

    private static double smooth(double fraction) {
        double t = Math.clamp(fraction, 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }
}
