package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.HiveKind;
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
    private static final float DUG_IN = 10.0F;
    private static final float NOSE_UP = 75.0F;
    private static final float DEEPER = 1.5F;
    private static final double BACKS_UP = 3.0D;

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
        double beats = hive.beats(BossClock.renderTime(partialTick));
        for (HiveKind kind : HiveKind.values()) {
            HiveDancer dancer = HiveDancer.of(kind);
            if (dancer != null) {
                this.drawKind(hive, crowd, kind, dancer, beats, partialTick, pose, buffers, null);
                if (kind.glow() != null) {
                    this.drawKind(hive, crowd, kind, dancer, beats, partialTick, pose, buffers, RenderType.eyes(kind.glow()));
                }
            }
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
            float sunk = seat.sunk(partialTick);
            double back = kind.digs() ? 0.0D : BACKS_UP * sunk;
            double x = seat.x(share) + Math.sin(seat.place.angle()) * back;
            double y = seat.y(partialTick);
            double z = seat.z(share) + Math.cos(seat.place.angle()) * back;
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
            float under = kind.digs() ? Math.max(Mth.square(1.0F - share), sunk) : 0.0F;
            float depth = kind.digs() ? DUG_IN * under : (kind.reach() * scale + DEEPER) * sunk;
            Matrix4f at = new Matrix4f(pose.last().pose()).translate((float) x, (float) y - depth, (float) z)
                    .rotateY((180.0F + seat.yaw(partialTick)) * Mth.DEG_TO_RAD).rotateX(NOSE_UP * Mth.DEG_TO_RAD * Math.min(1.0F, under * 2.0F)).scale(scale);
            dancer.draw(out, at, seat.pose(dancer, beats, crowd.ticks(partialTick)), far, glow == null ? seat.light() : LightTexture.FULL_BRIGHT);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AntzillaHiveEntity hive) {
        return HiveKind.CRAWLING_BLIGHT.texture();
    }
}
