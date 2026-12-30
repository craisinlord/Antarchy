package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaStorm;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

final class AntzillaStormCloud {
    static final ResourceLocation GLOW = Antarchy.id("textures/entity/antzilla/storm_glow.png");
    private static final ResourceLocation TEXTURE = Antarchy.id("textures/entity/antzilla/storm_cloud.png");
    private static final int PUFFS = 96;
    private static final float DESCENT = 10.0F;
    private static final float TURN_PER_TICK = 0.0012F;
    private static final float BOB = 0.6F;
    private static final float BOB_RATE = 0.05F;
    private static final float OPACITY = 0.94F;
    private static final int LIGHT = 0xF000F0;
    private static final int[] SHADES = {0x10180F, 0x172015, 0x1E281B};
    private static final Puff[] SHAPE = shape();

    private AntzillaStormCloud() {
    }

    static void render(AntzillaEntity boss, float storm, float partialTick, PoseStack poseStack, MultiBufferSource buffers) {
        double time = BossClock.renderTime(partialTick);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int alpha = Mth.clamp((int) (storm * OPACITY * 255.0F), 0, 255);
        poseStack.pushPose();
        poseStack.translate(0.0D, AntzillaStorm.CLOUD_LIFT + (1.0F - storm) * DESCENT, 0.0D);
        poseStack.mulPose(Axis.YP.rotation((float) (time * TURN_PER_TICK % Mth.TWO_PI)));
        for (Puff puff : SHAPE) {
            float lift = puff.lift + Mth.sin((float) (time * BOB_RATE % Mth.TWO_PI) + puff.phase) * BOB;
            int color = FastColor.ARGB32.color(alpha, puff.shade);
            box(consumer, poseStack.last(), puff.x - puff.w, lift, puff.z - puff.d, puff.x + puff.w, lift + puff.h, puff.z + puff.d, color);
        }
        poseStack.popPose();
    }

    private static void box(VertexConsumer consumer, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        face(consumer, pose, color, 0.0F, -1.0F, 0.0F, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(consumer, pose, color, 0.0F, 1.0F, 0.0F, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(consumer, pose, color, 0.0F, 0.0F, -1.0F, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(consumer, pose, color, 0.0F, 0.0F, 1.0F, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        face(consumer, pose, color, -1.0F, 0.0F, 0.0F, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        face(consumer, pose, color, 1.0F, 0.0F, 0.0F, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    private static void face(VertexConsumer consumer, PoseStack.Pose pose, int color, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(consumer, pose, color, nx, ny, nz, ax, ay, az, 0.0F, 1.0F);
        vertex(consumer, pose, color, nx, ny, nz, bx, by, bz, 1.0F, 1.0F);
        vertex(consumer, pose, color, nx, ny, nz, cx, cy, cz, 1.0F, 0.0F);
        vertex(consumer, pose, color, nx, ny, nz, dx, dy, dz, 0.0F, 0.0F);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int color, float nx, float ny, float nz,
                               float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(pose, nx, ny, nz);
    }

    private static Puff[] shape() {
        RandomSource random = RandomSource.create(0x5C4E4DL);
        Puff[] puffs = new Puff[PUFFS];
        float radius = (float) AntzillaStorm.CLOUD_RADIUS;
        for (int i = 0; i < PUFFS; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float out = Mth.sqrt(random.nextFloat()) * radius;
            float w = 4.0F + random.nextFloat() * 6.5F;
            float d = w * (0.7F + random.nextFloat() * 0.6F);
            float h = 3.0F + random.nextFloat() * 5.0F + (1.0F - out / radius) * 5.0F;
            puffs[i] = new Puff(Mth.cos(angle) * out, Mth.sin(angle) * out, w, d, h, random.nextFloat() * 3.0F,
                    random.nextFloat() * Mth.TWO_PI, SHADES[i % SHADES.length]);
        }
        return puffs;
    }

    private record Puff(float x, float z, float w, float d, float h, float lift, float phase, int shade) {
    }
}
