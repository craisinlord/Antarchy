package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.KrakenPropModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenMissile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public class KrakenMissileRenderer extends KrakenPropRenderer<KrakenMissile> {
    private static final float SPIN_DEGREES_PER_TICK = 40.0F;
    private static final double MIDDLE = 2.0D;

    public KrakenMissileRenderer(EntityRendererProvider.Context context) {
        super(context, new KrakenPropModel<>("missile_squid", "missile_squid", "missile_squid"), "missile_squid");
    }

    @Override
    public Vec3 getRenderOffset(KrakenMissile entity, float partialTick) {
        return new Vec3(0.0D, -MIDDLE, 0.0D);
    }

    @Override
    protected void applyRotations(KrakenMissile animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        poseStack.translate(0.0D, MIDDLE, 0.0D);
        poseStack.mulPose(Axis.XP.rotationDegrees(animatable.getViewXRot(partialTick)));
        double now = BossClock.renderTime(partialTick);
        if (animatable.flying((long) now)) {
            poseStack.mulPose(Axis.ZP.rotationDegrees((float) (now * SPIN_DEGREES_PER_TICK % 360.0D)));
        }
        poseStack.translate(0.0D, -MIDDLE, 0.0D);
    }
}
