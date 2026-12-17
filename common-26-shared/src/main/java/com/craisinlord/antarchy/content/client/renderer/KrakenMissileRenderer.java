package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.kraken.KrakenMissile;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

public class KrakenMissileRenderer extends KrakenPropRenderer<KrakenMissile> {
    private static final DataTicket<Float> PITCH = DataTicket.create("antarchy_kraken_missile_pitch", Float.class);
    private static final DataTicket<Float> SPIN = DataTicket.create("antarchy_kraken_missile_spin", Float.class);
    private static final float SPIN_DEGREES_PER_TICK = 40.0F;
    private static final double MIDDLE = 2.0D;

    public KrakenMissileRenderer(EntityRendererProvider.Context context) {
        super(context, "missile_squid", "missile_squid", "missile_squid", "missile_squid");
    }

    @Override
    public void addRenderData(KrakenMissile entity, Void relatedObject, EntityRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        double now = BossClock.renderTime(partialTick);
        state.addGeckolibData(PITCH, entity.getViewXRot(partialTick));
        state.addGeckolibData(SPIN, entity.flying((long) now) ? (float) (now * SPIN_DEGREES_PER_TICK % 360.0D) : 0.0F);
    }

    @Override
    public Vec3 getRenderOffset(EntityRenderState state) {
        return new Vec3(0.0D, -MIDDLE, 0.0D);
    }

    @Override
    protected void applyRotations(RenderPassInfo<EntityRenderState> pass, PoseStack poseStack, float nativeScale) {
        super.applyRotations(pass, poseStack, nativeScale);
        poseStack.translate(0.0D, MIDDLE, 0.0D);
        poseStack.last().rotate(Axis.XP.rotationDegrees(pass.getOrDefaultGeckolibData(PITCH, 0.0F)));
        poseStack.last().rotate(Axis.ZP.rotationDegrees(pass.getOrDefaultGeckolibData(SPIN, 0.0F)));
        poseStack.translate(0.0D, -MIDDLE, 0.0D);
    }
}
