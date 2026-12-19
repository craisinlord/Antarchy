package com.craisinlord.antarchy.content.entity.cavaryn;

import com.craisinlord.anthology.legs.LegDefinition;
import com.craisinlord.anthology.legs.LegPose;
import com.craisinlord.anthology.legs.LegRig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public final class BugLegs {
    private static final double SCALE = 0.85D;
    private static final double BODY_MIDDLE = 10.35D;
    private static final double DEEPEST_LIFT = -0.2D;
    private static final double STRIDE = 0.62D;
    private static final int STEP_TICKS = 3;
    private static final double STEP_HEIGHT = 0.4D;
    private static final float KNEE = -22.5F;
    private static final float SHIN = -32.5F;

    public enum Place {
        FRONT("front", 1.497D, 0.824D, -6.74D, 15.59D, -2.06D, 15.3924F, -26.5931F, -20.1521F),
        MIDDLE("middle", 1.676D, -0.027D, -6.98D, 15.63D, 0.0D, 0.0F, 0.0F, -17.6521F),
        BACK("back", 1.497D, -0.877D, -6.74D, 15.59D, 2.06D, -15.3924F, 26.5931F, -20.1521F);

        private final String name;
        private final double out;
        private final double ahead;
        private final Vec3 shin;
        private final float hipX;
        private final float hipY;
        private final float hipZ;

        Place(String name, double out, double ahead, double shinOut, double shinUp, double shinAhead, float hipX, float hipY, float hipZ) {
            this.name = name;
            this.out = out;
            this.ahead = ahead;
            this.shin = new Vec3(shinOut / 16.0D, shinUp / 16.0D, shinAhead / 16.0D);
            this.hipX = hipX;
            this.hipY = hipY;
            this.hipZ = hipZ;
        }
    }

    public record Leg(Place place, boolean right, int group) {
        public String bone(String part) {
            return (this.right ? "right" : "left") + this.place.name + part;
        }

        private double side() {
            return this.right ? 1.0D : -1.0D;
        }

        public Quaternionf standingShin() {
            float mirror = this.right ? 1.0F : -1.0F;
            return turn(this.place.hipX, this.place.hipY * mirror, this.place.hipZ * mirror)
                    .mul(turn(0.0F, 0.0F, KNEE * mirror))
                    .mul(turn(0.0F, 0.0F, SHIN * mirror));
        }
    }

    public record Wing(String bone, float x, float y, float z) {
        public Quaternionf spread() {
            return turn(this.x, this.y, this.z);
        }
    }

    public static final List<Leg> FOUR = List.of(
            new Leg(Place.FRONT, true, 0), new Leg(Place.BACK, true, 1),
            new Leg(Place.FRONT, false, 1), new Leg(Place.BACK, false, 0));
    public static final List<Leg> SIX = List.of(
            new Leg(Place.FRONT, true, 0), new Leg(Place.MIDDLE, true, 1), new Leg(Place.BACK, true, 0),
            new Leg(Place.FRONT, false, 1), new Leg(Place.MIDDLE, false, 0), new Leg(Place.BACK, false, 1));

    public static final List<Wing> SPREAD_WINGS = List.of(
            new Wing("leftWing1", -15.03F, 1.18F, -43.46F), new Wing("leftWing2", -25.17F, 5.65F, -39.01F),
            new Wing("rightWing1", -15.03F, -1.18F, 43.46F), new Wing("rightWing2", -25.17F, -5.65F, 39.01F));

    private BugLegs() {
    }

    public static LegRig rig(List<Leg> legs) {
        LegRig.Builder builder = LegRig.builder();
        for (Leg leg : legs) {
            builder.leg(new LegDefinition(leg.bone("leg"), new Vec3(leg.place.out * leg.side(), 0.0D, leg.place.ahead),
                    STRIDE, STEP_TICKS, STEP_HEIGHT, leg.group));
        }
        return builder.tilt(28.0F, 24.0F, 0.3F).probe(1.4D, 1.6D).build();
    }

    public static LegPose ankles(LegPose pose, List<Leg> legs) {
        List<Vec3> ankles = new ArrayList<>(legs.size());
        for (int i = 0; i < legs.size(); i++) {
            Vec3 shin = legs.get(i).place.shin;
            ankles.add(pose.foot(i).scale(1.0D / SCALE).add(shin.x * legs.get(i).side(), shin.y, shin.z));
        }
        return new LegPose(ankles, pose.pitch(), pose.roll(), Math.max(DEEPEST_LIFT, pose.lift()) / SCALE);
    }

    public static Vec3 leanShift(float nose, float lean) {
        return new Vec3(-BODY_MIDDLE * Math.cos(nose) * Math.sin(lean), BODY_MIDDLE * (1.0D - Math.cos(nose) * Math.cos(lean)),
                -BODY_MIDDLE * Math.sin(nose));
    }

    public static Quaternionf turn(float x, float y, float z) {
        return new Quaternionf().rotationZYX((float) Math.toRadians(z), (float) Math.toRadians(-y), (float) Math.toRadians(-x));
    }

    public static float[] angles(Quaternionf rotation) {
        Matrix3f matrix = new Matrix3f().set(rotation);
        return new float[] {
                (float) Math.atan2(matrix.m12(), matrix.m22()),
                (float) Math.asin(Math.max(-1.0F, Math.min(1.0F, -matrix.m02()))),
                (float) Math.atan2(matrix.m01(), matrix.m00())
        };
    }
}
