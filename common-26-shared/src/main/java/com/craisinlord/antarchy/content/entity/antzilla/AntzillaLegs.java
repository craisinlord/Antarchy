package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.legs.LegDefinition;
import com.craisinlord.anthology.legs.LegRig;
import com.craisinlord.anthology.legs.geckolib.GeoLegRig;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public final class AntzillaLegs {
    private static final double STRIDE = 2.2D;
    private static final int STEP_TICKS = 8;
    private static final double STEP_HEIGHT = 1.4D;
    private static final int FIRST_TRIPOD = 0;
    private static final int SECOND_TRIPOD = 1;

    public static final LegRig RIG = LegRig.builder()
            .leg(leg("front_right", 6.6D, 6.9D, FIRST_TRIPOD))
            .leg(leg("middle_right", 7.9D, 0.65D, SECOND_TRIPOD))
            .leg(leg("back_right", 7.9D, -6.0D, FIRST_TRIPOD))
            .leg(leg("front_left", -6.6D, 6.9D, SECOND_TRIPOD))
            .leg(leg("middle_left", -7.9D, 0.65D, FIRST_TRIPOD))
            .leg(leg("back_left", -7.9D, -6.0D, SECOND_TRIPOD))
            .tilt(12.0F, 10.0F, 0.15F)
            .probe(3.0D, 5.0D)
            .build();
    public static final GeoLegRig GEO_RIG = new GeoLegRig("body", List.of(
            new GeoLegRig.Chain("right_front_leg", "right_front_leg2", "IK_front_right"),
            new GeoLegRig.Chain("right_leg", "right_leg2", "IK_right"),
            new GeoLegRig.Chain("right_leg_back", "right_leg_back2", "IK_back_right"),
            new GeoLegRig.Chain("left_front_leg", "left_front_leg2", "IK_front_left"),
            new GeoLegRig.Chain("left_leg", "left_leg2", "IK_left"),
            new GeoLegRig.Chain("left_leg_back", "left_leg_back2", "IK_back_left")));

    private AntzillaLegs() {
    }

    private static LegDefinition leg(String name, double right, double ahead, int tripod) {
        return new LegDefinition(name, new Vec3(right, 0.0D, ahead), STRIDE, STEP_TICKS, STEP_HEIGHT, tripod);
    }
}
