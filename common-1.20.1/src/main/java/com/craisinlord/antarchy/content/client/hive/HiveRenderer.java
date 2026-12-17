package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
import com.craisinlord.antarchy.content.entity.antzilla.HiveShape;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public class HiveRenderer extends EntityRenderer<AntzillaHiveEntity> {
    private static final double FAR = 46.0D;
    private static final double OUT_OF_SIGHT = 112.0D;
    private static final int EYES_PER_MOUTH = 3;
    private static final double EYES_AT = 52.0D;
    private static final float EYE = 0.13F;
    private static final float DUG_IN = 10.0F;
    private static final float NOSE_UP = 75.0F;

    @Nullable
    private Frustum frustum;

    public HiveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(AntzillaHiveEntity hive, Frustum frustum, double x, double y, double z) {
        this.frustum = frustum;
        return true;
    }

    @Override
    public void render(AntzillaHiveEntity hive, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (this.entityRenderDispatcher.distanceToSqr(hive) > OUT_OF_SIGHT * OUT_OF_SIGHT) {
            return;
        }
        HiveCrowd crowd = HiveCrowd.of(hive);
        double time = BossClock.renderTime(partialTick);
        double beats = hive.beats(time);
        for (HiveKind kind : HiveKind.values()) {
            HiveDancer dancer = HiveDancer.of(kind);
            if (dancer != null) {
                this.drawKind(hive, crowd, kind, dancer, beats, partialTick, pose, buffers, null);
                if (kind.glow() != null) {
                    this.drawKind(hive, crowd, kind, dancer, beats, partialTick, pose, buffers, RenderType.eyes(kind.glow()));
                }
            }
        }
        if (hive.mood().eyes()) {
            drawEyes(time, (float) Mth.clamp(hive.moodTime(time) / 10.0D, 0.0D, 1.0D), pose.last().pose(), buffers.getBuffer(RenderType.lightning()));
        }
        float crown = crowd.crown(partialTick);
        if (crown > 0.0F) {
            pose.pushPose();
            pose.translate(0.0D, hive.height() + 1.0D, 0.0D);
            HiveCrown.draw(pose, buffers, crown, crowd.lamp(partialTick), hive.mood().silent() ? 0.0F : HiveCrowd.pulse(beats));
            pose.popPose();
        }
    }

    private void drawKind(AntzillaHiveEntity hive, HiveCrowd crowd, HiveKind kind, HiveDancer dancer, double beats,
                          float partialTick, PoseStack pose, MultiBufferSource buffers, @Nullable RenderType glow) {
        VertexConsumer out = null;
        for (HiveCrowd.Seat seat : crowd.seats()) {
            if (seat.place.kind() != kind || !seat.shown()) {
                continue;
            }
            float share = seat.share(partialTick);
            double x = seat.x(share);
            double y = seat.y(partialTick);
            double z = seat.z(share);
            double wx = hive.getX() + x;
            double wy = hive.getY() + y;
            double wz = hive.getZ() + z;
            float scale = kind.scale() * seat.place.size();
            double reach = kind.reach() * scale + 0.5D;
            if (this.frustum != null && !this.frustum.isVisible(new AABB(wx - reach, wy - 0.5D, wz - reach, wx + reach, wy + reach * 1.7D, wz + reach))) {
                continue;
            }
            if (out == null) {
                out = buffers.getBuffer(glow == null ? RenderType.entityCutoutNoCull(kind.texture()) : glow);
            }
            boolean far = this.entityRenderDispatcher.distanceToSqr(wx, wy, wz) > FAR * FAR;
            float under = kind.digs() ? Mth.square(1.0F - share) : 0.0F;
            Matrix4f at = new Matrix4f(pose.last().pose()).translate((float) x, (float) y - DUG_IN * under, (float) z)
                    .rotateY((180.0F + seat.yaw(partialTick)) * Mth.DEG_TO_RAD).rotateX(NOSE_UP * Mth.DEG_TO_RAD * Math.min(1.0F, under * 2.0F)).scale(scale);
            dancer.draw(out, at, seat.pose(dancer, beats, crowd.ticks(partialTick)), far, glow == null ? seat.light() : LightTexture.FULL_BRIGHT);
        }
    }

    private static void drawEyes(double time, float seen, Matrix4f at, VertexConsumer out) {
        for (int mouth = 0; mouth < HiveShape.MOUTHS; mouth++) {
            double angle = HiveShape.mouthAngle(mouth);
            float sin = (float) Math.sin(angle);
            float cos = (float) Math.cos(angle);
            for (int i = 0; i < EYES_PER_MOUTH; i++) {
                int seed = mouth * 7 + i * 3;
                if (Mth.positiveModulo(time + seed * 23.0D, 70.0D + seed % 5 * 11.0D) < 4.0D) {
                    continue;
                }
                float side = (i - 1) * 1.15F + (seed % 3 - 1) * 0.2F;
                float up = HiveShape.SHELF_HEIGHT + 0.55F + seed % 4 * 0.38F;
                float r = (float) EYES_AT + i * 0.5F;
                for (int eye = -1; eye <= 1; eye += 2) {
                    float along = side + eye * 0.22F;
                    square(out, at, sin * r + cos * along, up, cos * r - sin * along, cos * EYE, -sin * EYE, seen);
                }
            }
        }
    }

    private static void square(VertexConsumer out, Matrix4f at, float x, float y, float z, float ax, float az, float seen) {
        for (int turn = -1; turn <= 1; turn += 2) {
            float dx = ax * turn;
            float dz = az * turn;
            corner(out, at, x - dx, y - EYE, z - dz, seen);
            corner(out, at, x + dx, y - EYE, z + dz, seen);
            corner(out, at, x + dx, y + EYE, z + dz, seen);
            corner(out, at, x - dx, y + EYE, z - dz, seen);
        }
    }

    private static void corner(VertexConsumer out, Matrix4f at, float x, float y, float z, float seen) {
        out.vertex(at, x, y, z).color(1.0F, 0.72F, 0.12F, 0.5F * seen).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(AntzillaHiveEntity hive) {
        return HiveKind.CRAWLING_BLIGHT.texture();
    }
}
