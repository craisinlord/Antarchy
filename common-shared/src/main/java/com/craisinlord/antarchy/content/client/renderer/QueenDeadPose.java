package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import java.util.Map;
import org.joml.Vector3f;

final class QueenDeadPose {
    private static final Map<String, Vector3f> ANGLES = Map.ofEntries(
            Map.entry("R_neck2", new Vector3f(22.0F, -5.0F, 58.0F)),
            Map.entry("R_neck3", new Vector3f(20.0F, 34.0F, 12.0F)),
            Map.entry("R_head", new Vector3f(4.0F, 32.0F, 17.0F)),
            Map.entry("R_jaw", new Vector3f(26.0F, 0.0F, 0.0F)),
            Map.entry("L_neck2", new Vector3f(-4.0F, -10.0F, -128.0F)),
            Map.entry("L_neck3", new Vector3f(-16.0F, -22.0F, -6.0F)),
            Map.entry("L_head", new Vector3f(-43.0F, -12.0F, -9.0F)),
            Map.entry("L_jaw", new Vector3f(48.0F, 0.0F, 0.0F)),
            Map.entry("neck3", new Vector3f(-3.0F, 8.0F, -19.0F)),
            Map.entry("neck4", new Vector3f(-1.0F, -18.0F, -18.0F)),
            Map.entry("head", new Vector3f(-40.0F, -20.0F, -11.0F)),
            Map.entry("jaw", new Vector3f(30.0F, 0.0F, 0.0F)));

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
