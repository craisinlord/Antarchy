package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.Entity;

final class EmperorRidersLayer extends GeoRenderLayer<EmperorScorpionEntity, Void, EmperorScorpionRenderer.EmperorRenderState> {
    private static final Seat[] SEATS = {
            new Seat("torso", -0.5F, 1.1875F, -0.375F, 0.25F), new Seat("torso", 0.5F, 1.1875F, -0.375F, -0.25F),
            new Seat("torso", -0.5F, 1.1875F, 0.6875F, 0.25F), new Seat("torso", 0.5F, 1.1875F, 0.6875F, -0.25F),
            new Seat("tail_base", 0.0F, 1.1875F, 1.6875F, 0.0F), new Seat("torso", 0.0F, 1.375F, 0.125F, 0.0F)
    };
    private static final float RIDING_SCALE = 0.78F;
    private static final double SWAY_SPEED = 0.085D;
    private static final float SWAY = 0.08F;

    EmperorRidersLayer(GeoRenderer<EmperorScorpionEntity, Void, EmperorScorpionRenderer.EmperorRenderState> renderer) {
        super(renderer);
    }

    static List<Rider> riders(EmperorScorpionEntity emperor, float partialTick) {
        List<Rider> riders = new ArrayList<>();
        for (Entity passenger : emperor.getPassengers()) {
            if (passenger instanceof ScorpionEntity scorpion
                    && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(scorpion) instanceof ScorpionRenderer renderer) {
                riders.add(new Rider(renderer, renderer.createRenderState(scorpion, partialTick), Math.clamp(scorpion.seat(), 0, SEATS.length - 1)));
            }
        }
        return riders;
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<EmperorScorpionRenderer.EmperorRenderState> pass,
                                 BiConsumer<GeoBone, PerBoneRender<EmperorScorpionRenderer.EmperorRenderState>> register) {
        if (!pass.willRender()) {
            return;
        }
        for (Rider rider : pass.renderState().riders) {
            pass.model().getBone(SEATS[rider.seat()].bone())
                    .ifPresent(bone -> register.accept(bone, (posed, seatBone, collector) -> draw(posed, seatBone, collector, rider)));
        }
    }

    private static void draw(RenderPassInfo<EmperorScorpionRenderer.EmperorRenderState> pass, GeoBone bone, SubmitNodeCollector collector, Rider rider) {
        Seat seat = SEATS[rider.seat()];
        PoseStack poseStack = pass.poseStack();
        poseStack.pushPose();
        bone.translateAwayFromPivotPoint(poseStack);
        poseStack.translate(seat.x(), seat.y(), seat.z());
        poseStack.last().rotate(Axis.YP.rotation(seat.turn() + (float) Math.sin(pass.renderState().tick * SWAY_SPEED + rider.seat()) * SWAY));
        poseStack.scale(RIDING_SCALE, RIDING_SCALE, RIDING_SCALE);
        rider.state().lightCoords = pass.packedLight();
        rider.renderer().submitRider(rider.state(), poseStack, collector, pass.cameraState());
        poseStack.popPose();
    }

    record Rider(ScorpionRenderer renderer, ScorpionRenderer.ScorpionRenderState state, int seat) {
    }

    private record Seat(String bone, float x, float y, float z, float turn) {
    }
}
