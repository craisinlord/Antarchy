package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import java.util.Map;
import org.joml.Vector3f;

final class KingDeadPose {
    private static final Map<String, Vector3f> ANGLES = Map.ofEntries(
            Map.entry("R_neck2", new Vector3f(-12.0F, 13.0F, 78.0F)),
            Map.entry("R_neck3", new Vector3f(33.0F, 10.0F, 2.0F)),
            Map.entry("R_head", new Vector3f(34.0F, 7.0F, 6.0F)),
            Map.entry("R_jaw", new Vector3f(24.0F, 0.0F, 0.0F)),
            Map.entry("L_neck2", new Vector3f(35.0F, 23.0F, -193.0F)),
            Map.entry("L_neck3", new Vector3f(33.0F, -27.0F, -24.0F)),
            Map.entry("L_head", new Vector3f(10.0F, -15.0F, -23.0F)),
            Map.entry("L_jaw", new Vector3f(44.0F, 0.0F, 0.0F)),
            Map.entry("neck3", new Vector3f(3.0F, -15.0F, -20.0F)),
            Map.entry("neck4", new Vector3f(-33.0F, 34.0F, -14.0F)),
            Map.entry("head", new Vector3f(30.0F, 0.0F, -42.0F)),
            Map.entry("jaw", new Vector3f(27.0F, 0.0F, 0.0F)));

    private KingDeadPose() {
    }

    static DeadPose at(KingHead head, float fallen, double landedFor) {
        return DeadPose.at(ANGLES, head.ordinal(), fallen, landedFor);
    }

    static DeadPose held(float share) {
        return DeadPose.held(ANGLES, share);
    }
}
