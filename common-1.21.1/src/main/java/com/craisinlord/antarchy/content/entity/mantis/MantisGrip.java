package com.craisinlord.antarchy.content.entity.mantis;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class MantisGrip {
    private static final double[][] LUNGE = {
            {0.0D, 3.45D, 2.50D}, {0.0D, 1.84D, 6.74D}, {0.0D, 1.88D, 6.77D}, {0.0D, 1.82D, 6.25D},
            {0.0D, 1.87D, 5.32D}, {0.0D, 1.92D, 5.08D}, {0.0D, 1.90D, 4.90D}, {0.0D, 1.91D, 4.89D},
            {0.0D, 1.91D, 4.91D}
    };

    private static final double[][] HOLD_UP = {
            {0.0D, 1.91D, 4.91D}, {0.0D, 3.42D, 5.19D}, {0.0D, 4.81D, 5.09D}, {0.0D, 6.02D, 4.72D},
            {0.0D, 6.86D, 4.30D}, {0.0D, 7.10D, 4.16D}, {0.0D, 7.20D, 4.09D}, {0.0D, 7.25D, 4.05D},
            {0.0D, 7.28D, 4.03D}, {0.0D, 7.29D, 4.03D}, {0.0D, 7.31D, 4.02D}
    };

    private static final double[][] EAT = {
            {0.0D, 7.32D, 4.01D}, {0.0D, 6.98D, 4.21D}, {0.27D, 6.36D, 4.50D}, {0.24D, 5.61D, 4.72D},
            {0.0D, 4.87D, 4.88D}, {-0.03D, 4.28D, 4.94D}, {0.03D, 3.96D, 4.95D}, {0.23D, 3.94D, 4.94D},
            {0.15D, 3.94D, 4.95D}, {-0.01D, 3.94D, 4.93D}, {-0.02D, 3.96D, 4.86D}, {0.08D, 3.97D, 4.86D},
            {0.25D, 3.95D, 4.91D}, {0.11D, 3.95D, 4.93D}, {-0.01D, 3.97D, 4.93D}, {0.0D, 3.98D, 4.92D},
            {0.10D, 4.00D, 4.89D}, {0.25D, 4.02D, 4.82D}, {0.08D, 4.04D, 4.81D}, {-0.02D, 4.04D, 4.87D},
            {0.0D, 4.04D, 4.89D}, {0.15D, 4.04D, 4.89D}, {0.24D, 4.04D, 4.89D}, {0.03D, 4.06D, 4.87D},
            {-0.03D, 4.08D, 4.80D}, {0.0D, 4.08D, 4.81D}, {0.20D, 4.05D, 4.88D}, {0.20D, 4.03D, 4.90D},
            {0.0D, 4.03D, 4.90D}
    };

    private static final double[][] LOSE_MEAL = {
            {0.0D, 4.03D, 4.90D}, {0.0D, 1.77D, 5.02D}, {0.0D, 1.12D, 4.73D}, {0.0D, 1.23D, 4.67D},
            {0.0D, 1.20D, 4.65D}, {0.0D, 1.17D, 4.64D}, {0.0D, 1.14D, 4.63D}, {0.0D, 1.17D, 4.65D},
            {0.0D, 1.72D, 4.89D}, {0.0D, 3.49D, 5.02D}, {0.01D, 5.73D, 4.36D}, {-0.01D, 7.28D, 3.15D},
            {0.03D, 7.82D, 2.50D}
    };

    private static final double[][] CARRY_UP = {
            {0.0D, 1.79D, 6.27D}, {0.0D, 1.78D, 5.32D}, {0.0D, 1.94D, 5.34D}, {0.0D, 2.30D, 5.38D},
            {0.0D, 3.11D, 5.32D}, {0.0D, 3.89D, 5.20D}, {0.0D, 4.53D, 5.05D}, {0.0D, 4.66D, 5.03D},
            {0.0D, 4.69D, 5.02D}, {0.0D, 4.69D, 5.02D}, {0.0D, 4.67D, 5.03D}, {0.0D, 4.63D, 5.03D},
            {0.0D, 4.59D, 5.04D}, {0.0D, 4.55D, 5.05D}, {0.0D, 4.51D, 5.05D}, {0.0D, 4.50D, 5.08D},
            {-0.01D, 4.46D, 5.03D}, {0.07D, 4.49D, 5.08D}, {-0.07D, 4.48D, 5.08D}, {0.0D, 4.45D, 5.04D},
            {0.04D, 4.48D, 5.09D}, {-0.07D, 4.46D, 5.05D}, {0.07D, 4.46D, 5.06D}, {-0.02D, 4.47D, 5.08D},
            {0.02D, 4.46D, 5.07D}, {0.02D, 4.46D, 5.07D}, {0.01D, 4.46D, 5.07D}, {0.0D, 4.46D, 5.07D}
    };

    private static final double[][] THROW_DOWN = {
            {0.0D, 4.46D, 5.07D}, {0.0D, 5.72D, 4.99D}, {0.0D, 6.62D, 4.57D}, {0.0D, 7.22D, 4.09D},
            {0.0D, 7.38D, 3.92D}, {0.0D, 4.88D, 5.89D}, {0.0D, -0.33D, 4.77D}, {0.0D, -0.30D, 4.81D},
            {0.0D, -0.22D, 4.89D}, {0.0D, -0.27D, 4.86D}, {0.0D, -0.24D, 4.86D}, {0.0D, 0.34D, 4.94D},
            {0.0D, 1.43D, 4.81D}, {0.0D, 2.52D, 4.44D}, {0.0D, 2.96D, 4.18D}
    };

    private static final double[][] LET_GO = {
            {0.10D, 4.43D, 5.08D}, {0.10D, 4.44D, 5.07D}, {0.01D, 2.83D, 4.32D}, {0.0D, 2.77D, 4.15D},
            {0.0D, 2.80D, 4.15D}, {0.0D, 2.81D, 4.14D}, {0.0D, 2.83D, 4.14D}, {0.0D, 2.84D, 4.14D},
            {0.0D, 2.87D, 4.15D}, {0.0D, 2.90D, 4.15D}, {0.0D, 2.94D, 4.17D}, {0.0D, 2.99D, 4.18D},
            {0.0D, 3.13D, 4.24D}, {0.0D, 3.70D, 4.21D}, {0.0D, 3.81D, 3.99D}, {0.0D, 3.57D, 3.62D},
            {0.0D, 3.37D, 3.29D}, {0.0D, 3.41D, 3.12D}, {0.0D, 3.44D, 3.12D}, {0.0D, 3.46D, 3.12D},
            {0.0D, 3.45D, 3.12D}, {0.0D, 3.43D, 3.11D}, {0.0D, 3.42D, 3.11D}, {0.0D, 3.41D, 3.11D}
    };
    private static final double SAMPLE_TICKS = 2.0D;

    private MantisGrip() {
    }

    public static Vec3 at(MantisAction action, double tick) {
        double[][] samples = switch (action) {
            case HOLD_UP -> HOLD_UP;
            case EAT -> EAT;
            case LOSE_MEAL -> LOSE_MEAL;
            case CARRY_UP -> CARRY_UP;
            case THROW_DOWN -> THROW_DOWN;
            case LET_GO -> LET_GO;
            default -> LUNGE;
        };
        double place = Mth.clamp(tick / SAMPLE_TICKS, 0.0D, samples.length - 1.0D);
        int index = Math.min((int) place, samples.length - 2);
        double part = place - index;
        double[] from = samples[index];
        double[] to = samples[index + 1];
        return new Vec3(Mth.lerp(part, from[0], to[0]), Mth.lerp(part, from[1], to[1]), Mth.lerp(part, from[2], to[2]));
    }
}
