package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.ThoraxisEventClient;
import com.craisinlord.antarchy.content.weather.ThoraxisBubble;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ThoraxisBubbleRenderer {
    private static final double MAX_DISTANCE = 144.0D;
    private static final double DISTANCE_FADE = 24.0D;
    private static final float SQUASH_AMOUNT = 0.22F;
    private static final TemporalShellDrawer.Style SLOW = new TemporalShellDrawer.Style(
            new float[]{0.62F, 0.16F, 0.3F},
            new float[]{0.75F, 0.25F, 0.27F},
            new float[]{0.57F, 0.15F, 0.14F},
            0.004F, 0.35F, 0.035F);
    static final TemporalShellDrawer.Style FAST = new TemporalShellDrawer.Style(
            new float[]{0.87F, 0.22F, 0.24F},
            new float[]{1.0F, 0.58F, 0.4F},
            new float[]{0.96F, 0.67F, 0.35F},
            0.06F, 1.0F, 0.09F);

    private ThoraxisBubbleRenderer() {
    }

    public static void render(Camera camera, Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick) {
        TemporalShellDrawer.render(eventShells(camera, partialTick), camera, frustumMatrix, projectionMatrix);
    }

    private static List<TemporalShellDrawer.Shell> eventShells(Camera camera, float partialTick) {
        List<ThoraxisBubble> bubbles = ThoraxisEventClient.bubbles();
        Minecraft minecraft = Minecraft.getInstance();
        if (bubbles.isEmpty() || minecraft.level == null) {
            return List.of();
        }
        float visibility = ThoraxisEventClient.bubbleVisibility(partialTick);
        if (visibility <= 0.01F) {
            return List.of();
        }
        float solidity = ThoraxisEventClient.strength(partialTick);
        double time = minecraft.level.getGameTime() + (double) partialTick;
        Vec3 cameraPos = camera.getPosition();
        List<TemporalShellDrawer.Shell> shells = new ArrayList<>();
        for (ThoraxisBubble bubble : bubbles) {
            Vec3 center = ThoraxisEventClient.bubblePosition(bubble, time);
            double distance = center.distanceTo(cameraPos);
            if (distance > MAX_DISTANCE) {
                continue;
            }
            float alpha = visibility * bubble.presence(time) * Mth.lerp(solidity, 0.4F, 1.0F)
                    * (float) Mth.clamp((MAX_DISTANCE - distance) / DISTANCE_FADE, 0.0D, 1.0D);
            if (alpha <= 0.01F) {
                continue;
            }
            float squash = ThoraxisEventClient.bubbleSquash(bubble, time) * SQUASH_AMOUNT;
            center = center.add(0.0D, bubble.down() * bubble.radius() * squash, 0.0D);
            float seed = (bubble.id().hashCode() & 0xFFFF) / 2048.0F;
            shells.add(new TemporalShellDrawer.Shell(bubble.slow() ? SLOW : FAST, center, bubble.radius(), alpha, seed, squash, time));
        }
        return shells;
    }
}
