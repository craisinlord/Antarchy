package com.craisinlord.antarchy.content.client.renderer;

import java.util.Map;
import org.joml.Vector3f;

final class DeadPose {
    static final int LIFT_STEPS = 20;
    private static final float LIMP = 0.55F;
    private static final double SLUMP_TICKS = 16.0D;
    private static final double GASP_TICKS = 70.0D;
    private static final double GASP_EVERY = 18.0D;
    private static final float GASP = 20.0F;
    private static final float SHUDDER = 4.0F;
    private static final Vector3f STILL = new Vector3f();

    private final Map<String, Vector3f> angles;
    private final float share;
    private final float gasp;
    private final float shudder;

    private DeadPose(Map<String, Vector3f> angles, float share, float gasp, float shudder) {
        this.angles = angles;
        this.share = share;
        this.gasp = gasp;
        this.shudder = shudder;
    }

    static DeadPose held(Map<String, Vector3f> angles, float share) {
        return new DeadPose(angles, share, 0.0F, 0.0F);
    }

    static DeadPose at(Map<String, Vector3f> angles, int beatOffset, float fallen, double landedFor) {
        if (fallen < 1.0F) {
            return held(angles, LIMP * fallen);
        }
        double slump = Math.min(1.0D, landedFor / SLUMP_TICKS);
        float share = (float) (LIMP + (1.0D - LIMP) * (1.0D - (1.0D - slump) * (1.0D - slump)));
        double left = Math.max(0.0D, 1.0D - landedFor / GASP_TICKS);
        double beat = Math.sin(Math.PI * landedFor / GASP_EVERY + beatOffset);
        return new DeadPose(angles, share, (float) (GASP * left * beat * beat), (float) (SHUDDER * left * left * Math.sin(landedFor * 1.3D)));
    }

    float lift(float[] lifts) {
        float at = this.share * LIFT_STEPS;
        int step = Math.min(LIFT_STEPS - 1, (int) at);
        return lifts[step] + (lifts[step + 1] - lifts[step]) * (at - step);
    }

    Vector3f of(String bone) {
        Vector3f turn = new Vector3f(this.angles.getOrDefault(bone, STILL)).mul(this.share);
        if (bone.endsWith("jaw")) {
            turn.x -= this.gasp;
        } else if (bone.endsWith("head")) {
            turn.z += this.shudder;
        }
        return turn.mul((float) Math.PI / 180.0F);
    }
}
