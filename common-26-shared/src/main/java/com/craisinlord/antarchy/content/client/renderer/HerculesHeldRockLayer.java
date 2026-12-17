package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockShape;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class HerculesHeldRockLayer extends GeoRenderLayer<HerculesBeetleEntity, Void, LivingEntityRenderState> {
    private static final DataTicket<Held> HELD = DataTicket.create("antarchy_hercules_held_rock", Held.class);
    private static final String HORN = "upper_mandibule";
    private static final Vector3f SLAB = new Vector3f(0.0F, 2.25F, -6.75F);
    private static final Vector3f HORN_TIP = new Vector3f(0.0F, 2.0625F, -7.375F);
    private static final double PLATE_REACH = 0.8D;
    private static final double PLATE_LIFT = 0.1D;

    private final BlockModelResolver blockModelResolver;

    HerculesHeldRockLayer(HerculesBeetleRenderer renderer, BlockModelResolver blockModelResolver) {
        super(renderer);
        this.blockModelResolver = blockModelResolver;
    }

    void extract(HerculesBeetleEntity beetle, LivingEntityRenderState renderState, float partialTick) {
        HerculesRockEntity rock = beetle.heldRock();
        Held held = null;
        if (rock != null && rock.stance() == HerculesRockEntity.Stance.HELD) {
            Vec3 feet = beetle.getPosition(partialTick);
            held = new Held(rock, HerculesRockRenderer.Body.of(rock, feet, this.blockModelResolver), feet, BossClock.renderTime(partialTick));
        }
        renderState.addGeckolibData(HELD, held);
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> pass, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> register) {
        Held held = pass.getGeckolibData(HELD);
        if (held == null || !pass.willRender()) {
            return;
        }
        pass.model().getBone(HORN).ifPresent(horn -> register.accept(horn, (posed, bone, collector) -> draw(posed, bone, collector, held)));
    }

    private static void draw(RenderPassInfo<LivingEntityRenderState> pass, GeoBone bone, SubmitNodeCollector collector, Held held) {
        HerculesRockEntity rock = held.rock;
        double time = held.time;
        Vec3 feet = held.feet;
        Vector3f drawnAt = pass.getPreRenderMatrixState().getTranslation(new Vector3f());
        PoseStack poseStack = pass.poseStack();
        poseStack.pushPose();
        bone.translateAwayFromPivotPoint(poseStack);
        Matrix4f pose = new Matrix4f(poseStack.last().pose());
        poseStack.popPose();
        boolean plate = rock.shape() == HerculesRockShape.PLATE;
        Vector3f grip = pose.transformPosition(plate ? HORN_TIP : SLAB, new Vector3f()).sub(drawnAt);
        Vec3 at = feet.add(grip.x, grip.y, grip.z);
        Quaternionf turn;
        if (plate) {
            at = new Vec3(Mth.lerp(PLATE_REACH, feet.x, at.x), at.y + PLATE_LIFT, Mth.lerp(PLATE_REACH, feet.z, at.z));
            turn = new Quaternionf().rotationXYZ((float) Math.sin(time * 0.15D) * 0.04F, 0.0F, (float) Math.cos(time * 0.11D) * 0.04F);
        } else {
            turn = pose.getUnnormalizedRotation(new Quaternionf()).rotateY(Mth.PI);
        }
        double grabbed = rock.grabTicks() <= 0 ? 1.0D : Math.clamp((time - rock.poseStart()) / rock.grabTicks(), 0.0D, 1.0D);
        if (grabbed < 1.0D) {
            double eased = grabbed * grabbed * (3.0D - 2.0D * grabbed);
            at = rock.grabbedFrom().lerp(at, eased);
            turn = new Quaternionf().rotationY((float) rock.angle()).slerp(turn, (float) eased);
        }
        rock.sawHeldAt(at, turn, time);
        PoseStack stack = new PoseStack();
        stack.translate(drawnAt.x + at.x - feet.x, drawnAt.y + at.y - feet.y, drawnAt.z + at.z - feet.z);
        stack.last().rotate(turn);
        held.body.submit(stack, collector, HerculesRockRenderer.light(rock.level(), at), pass.renderState().outlineColor);
    }

    private record Held(HerculesRockEntity rock, HerculesRockRenderer.Body body, Vec3 feet, double time) {
    }
}
