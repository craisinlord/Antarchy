package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class HerculesHeldRockLayer extends GeoRenderLayer<HerculesBeetleEntity> {
    private static final String HORN = "upper_mandibule";
    private static final Vector3f SLAB = new Vector3f(0.0F, 2.25F, -6.75F);
    private static final Vector3f HORN_TIP = new Vector3f(0.0F, 2.0625F, -7.375F);
    private static final double PLATE_REACH = 0.8D;
    private static final double PLATE_LIFT = 0.1D;

    private final HerculesBeetleRenderer beetleRenderer;

    HerculesHeldRockLayer(HerculesBeetleRenderer renderer) {
        super(renderer);
        this.beetleRenderer = renderer;
    }

    @Override
    public void renderForBone(PoseStack poseStack, HerculesBeetleEntity animatable, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (!HORN.equals(bone.getName())) {
            return;
        }
        HerculesRockEntity rock = animatable.heldRock();
        if (rock == null || rock.stance() != HerculesRockEntity.Stance.HELD) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        Vec3 feet = animatable.getPosition(partialTick);
        Matrix4f base = this.beetleRenderer.feet();
        Matrix4f pose = new Matrix4f(base).invert().mul(poseStack.last().pose());
        boolean plate = rock.shape() == HerculesRockShape.PLATE;
        Vector3f grip = pose.transformPosition(plate ? HORN_TIP : SLAB, new Vector3f());
        Vec3 at = feet.add(grip.x, grip.y, grip.z);
        Quaternionf turn;
        if (plate) {
            at = new Vec3(Mth.lerp(PLATE_REACH, feet.x, at.x), at.y + PLATE_LIFT, Mth.lerp(PLATE_REACH, feet.z, at.z));
            turn = new Quaternionf().rotationXYZ((float) Math.sin(time * 0.15D) * 0.04F, 0.0F, (float) Math.cos(time * 0.11D) * 0.04F);
        } else {
            turn = pose.getUnnormalizedRotation(new Quaternionf()).rotateY(Mth.PI);
        }
        double grabbed = rock.grabTicks() <= 0 ? 1.0D : Mth.clamp((time - rock.poseStart()) / rock.grabTicks(), 0.0D, 1.0D);
        if (grabbed < 1.0D) {
            double eased = grabbed * grabbed * (3.0D - 2.0D * grabbed);
            at = rock.grabbedFrom().lerp(at, eased);
            turn = new Quaternionf().rotationY((float) rock.angle()).slerp(turn, (float) eased);
        }
        rock.sawHeldAt(at, turn, time);
        PoseStack held = new PoseStack();
        held.mulPoseMatrix(base);
        held.last().normal().set(new Matrix3f(base));
        held.translate(at.x - feet.x, at.y - feet.y, at.z - feet.z);
        held.mulPose(turn);
        HerculesRockRenderer.draw(rock, at, held, bufferSource);
        if (buffer != null) {
            bufferSource.getBuffer(renderType);
        }
    }
}
