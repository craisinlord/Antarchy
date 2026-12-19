package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.anthology.legs.LegDefinition;
import com.craisinlord.anthology.legs.LegRig;
import net.minecraft.world.phys.Vec3;

public final class HerculesLegs {
    private static final double STRIDE = 1.1D;
    private static final int STEP_TICKS = 4;
    private static final double STEP_HEIGHT = 0.55D;
    private static final int FIRST_TRIPOD = 0;
    private static final int SECOND_TRIPOD = 1;

    public static final LegRig RIG = LegRig.builder()
            .leg(leg("front_right", 3.08D, 2.8D, FIRST_TRIPOD))
            .leg(leg("middle_right", 4.1D, 0.88D, SECOND_TRIPOD))
            .leg(leg("back_right", 3.62D, -1.25D, FIRST_TRIPOD))
            .leg(leg("front_left", -3.08D, 2.8D, SECOND_TRIPOD))
            .leg(leg("middle_left", -4.1D, 0.88D, FIRST_TRIPOD))
            .leg(leg("back_left", -3.62D, -1.25D, SECOND_TRIPOD))
            .tilt(16.0F, 12.0F, 0.2F)
            .probe(1.5D, 2.5D)
            .build();

    private HerculesLegs() {
    }

    private static LegDefinition leg(String name, double right, double ahead, int tripod) {
        return new LegDefinition(name, new Vec3(right, 0.0D, ahead), STRIDE, STEP_TICKS, STEP_HEIGHT, tripod);
    }
}
