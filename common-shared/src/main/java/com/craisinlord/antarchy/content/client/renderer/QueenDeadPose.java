package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import java.util.Map;
import org.joml.Vector3f;

final class QueenDeadPose {
    private static final Map<String, Vector3f> ANGLES = Map.ofEntries(
            Map.entry("R_neck2", new Vector3f(50.0F, -13.0F, 79.0F)),
            Map.entry("R_neck3", new Vector3f(20.0F, 45.0F, 5.0F)),
            Map.entry("R_head", new Vector3f(1.0F, 24.0F, -9.0F)),
            Map.entry("R_jaw", new Vector3f(27.0F, 0.0F, 0.0F)),
            Map.entry("L_neck2", new Vector3f(-9.0F, -16.0F, -108.0F)),
            Map.entry("L_neck3", new Vector3f(-16.0F, -27.0F, -3.0F)),
            Map.entry("L_head", new Vector3f(-42.0F, -4.0F, 9.0F)),
            Map.entry("L_jaw", new Vector3f(48.0F, 0.0F, 0.0F)),
            Map.entry("neck3", new Vector3f(-3.0F, 11.0F, -16.0F)),
            Map.entry("neck4", new Vector3f(-1.0F, -18.0F, -34.0F)),
            Map.entry("head", new Vector3f(-36.0F, -20.0F, -11.0F)),
            Map.entry("jaw", new Vector3f(32.0F, 0.0F, 0.0F)));

    static final DeadPose SETTLED = held(1.0F);

    private QueenDeadPose() {
    }

    static DeadPose at(QueenHead head, float fallen, double landedFor) {
        return DeadPose.at(ANGLES, head.ordinal(), fallen, landedFor);
    }

    static DeadPose held(float share) {
        return DeadPose.held(ANGLES, share);
    }
}
