package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class EmperorRidersLayer extends GeoRenderLayer<EmperorScorpionEntity> {
    private static final Seat[] SEATS = {
            new Seat("torso", -0.5F, 1.1875F, -0.375F, 0.25F), new Seat("torso", 0.5F, 1.1875F, -0.375F, -0.25F),
            new Seat("torso", -0.5F, 1.1875F, 0.6875F, 0.25F), new Seat("torso", 0.5F, 1.1875F, 0.6875F, -0.25F),
            new Seat("tail_base", 0.0F, 1.1875F, 1.6875F, 0.0F), new Seat("torso", 0.0F, 1.375F, 0.125F, 0.0F)
    };
    private static final float RIDING_SCALE = 0.78F;
    private static final double SWAY_SPEED = 0.085D;
    private static final float SWAY = 0.08F;

    EmperorRidersLayer(EmperorScorpionRenderer renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, EmperorScorpionEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        boolean drew = false;
        for (Entity passenger : animatable.getPassengers()) {
            if (!(passenger instanceof ScorpionEntity scorpion)) {
                continue;
            }
            int number = Mth.clamp(scorpion.seat(), 0, SEATS.length - 1);
            Seat seat = SEATS[number];
            if (!seat.bone().equals(bone.getName())
                    || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(scorpion) instanceof ScorpionRenderer renderer)) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(seat.x(), seat.y(), seat.z());
            poseStack.mulPose(Axis.YP.rotation(seat.turn() + (float) Math.sin((animatable.tickCount + partialTick) * SWAY_SPEED + number) * SWAY));
            poseStack.scale(RIDING_SCALE, RIDING_SCALE, RIDING_SCALE);
            renderer.renderRider(scorpion, partialTick, poseStack, bufferSource, packedLight);
            poseStack.popPose();
            drew = true;
        }
        if (drew && buffer != null) {
            bufferSource.getBuffer(renderType);
        }
    }

    private record Seat(String bone, float x, float y, float z, float turn) {
    }
}
