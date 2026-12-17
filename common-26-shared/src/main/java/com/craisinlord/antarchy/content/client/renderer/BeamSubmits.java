package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.beam.client.BeamRenderTypes;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

final class BeamSubmits {
    private static final Identifier IMPACT_GEOMETRY = Antarchy.id("beam_impact");

    private BeamSubmits() {
    }

    static final class BeamAnchor {
        @Nullable
        private Vec3 position;

        void offer(@Nullable Vec3 worldPosition) {
            if (this.position == null && worldPosition != null) {
                this.position = worldPosition;
            }
        }
    }

    record BeamSlot(BeamAnchor anchor, Vec3 fallbackStart, Vec3 end, Vec3 origin, Identifier inner, Identifier outer,
                    Identifier endTexture, float innerV, float outerV) {
    }

    static void submitBeam(PoseStack poseStack, SubmitNodeCollector renderTasks, BeamSlot slot,
                           float innerRadius, float outerRadius, float impactSize) {
        renderTasks.submitCustomGeometry(poseStack, BeamRenderTypes.beam(slot.inner()), (pose, buffer) -> {
            BeamFrame frame = beamFrame(pose, slot);
            if (frame != null) drawLocalBeam(buffer, frame.pose(), frame.length(), innerRadius, 4, slot.innerV(), 0.5F);
        });
        renderTasks.submitCustomGeometry(poseStack, BeamRenderTypes.beam(slot.outer()), (pose, buffer) -> {
            BeamFrame frame = beamFrame(pose, slot);
            if (frame != null) drawLocalBeam(buffer, frame.pose(), frame.length(), outerRadius, 8, slot.outerV(), 0.15F);
        });
        renderTasks.submitCustomGeometry(poseStack, BeamRenderTypes.beam(slot.endTexture()), (pose, buffer) -> {
            BeamFrame frame = beamFrame(pose, slot);
            if (frame != null) drawBeamImpact(buffer, frame.pose(), (float) frame.length() - 1.5F, impactSize);
        });
    }

    private record BeamFrame(Matrix4f pose, double length) {
    }

    @Nullable
    private static BeamFrame beamFrame(PoseStack.Pose pose, BeamSlot slot) {
        Vec3 anchor = slot.anchor().position;
        Vec3 origin = slot.origin();
        Vec3 start = (anchor != null ? anchor : slot.fallbackStart()).subtract(origin);
        Vec3 finish = slot.end().subtract(origin);
        Vec3 axis = finish.subtract(start);
        double length = axis.length();
        if (length < 0.05D) {
            return null;
        }
        Vec3 dir = axis.scale(1.0D / length);
        float yaw = (float) Math.atan2(dir.z, dir.x);
        float pitch = (float) Math.acos(dir.y);
        PoseStack beamPose = new PoseStack();
        beamPose.last().set(pose);
        beamPose.translate(start.x, start.y, start.z);
        beamPose.last().rotate(Axis.YP.rotation((float) (Math.PI * 0.5D - yaw)));
        beamPose.last().rotate(Axis.XP.rotation((float) (-Math.PI * 0.5D + pitch)));
        beamPose.last().rotate(Axis.ZP.rotationDegrees(45.0F));
        return new BeamFrame(new Matrix4f(beamPose.last().pose()), length);
    }

    private static void drawLocalBeam(VertexConsumer vertices, Matrix4f pose, double length,
                                      float radius, int sections, float scroll, float uvLengthScale) {
        float endV = scroll + (float) length * uvLengthScale;
        float previousX = -radius;
        float previousY = 0.0F;
        float previousU = 0.0F;
        for (int i = 0; i <= sections; i++) {
            float angle = (float) (Math.PI + Math.PI * 2.0D * i / sections);
            float currentX = Mth.cos(angle) * radius;
            float currentY = Mth.sin(angle) * radius;
            Vec3 previousStart = new Vec3(previousX * 0.55D, previousY * 0.55D, 0.0D);
            Vec3 previousEnd = new Vec3(previousX, previousY, length);
            Vec3 currentEnd = new Vec3(currentX, currentY, length);
            Vec3 currentStart = new Vec3(currentX * 0.55D, currentY * 0.55D, 0.0D);
            emitBeamQuad(vertices, pose, previousStart, previousEnd, currentEnd, currentStart,
                    previousU, scroll, i + 1.0F, endV, 255);
            previousX = currentX;
            previousY = currentY;
            previousU = i + 1.0F;
        }
    }

    private static void emitBeamQuad(VertexConsumer vertices, Matrix4f pose,
                                     Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                     float minU, float minV, float maxU, float maxV, int endAlpha) {
        beamVertex(vertices, pose, a, minU, minV, 255);
        beamVertex(vertices, pose, b, maxU, minV, endAlpha);
        beamVertex(vertices, pose, c, maxU, maxV, endAlpha);
        beamVertex(vertices, pose, d, minU, maxV, 255);
    }

    static void drawBeamImpact(VertexConsumer vertices, Matrix4f pose, float z, float size) {
        PoseStack endpoint = new PoseStack();
        endpoint.last().pose().set(pose);
        endpoint.translate(0.0D, 0.0D, z);
        endpoint.last().rotate(Axis.ZP.rotationDegrees(45.0F));
        endpoint.last().rotate(Axis.XP.rotationDegrees(90.0F));
        endpoint.scale(size, size, size);
        for (GeoBone bone : GeckoLibResources.getBakedModels().getModel(IMPACT_GEOMETRY).topLevelBones()) {
            drawImpactBone(vertices, endpoint, bone);
        }
    }

    private static void drawImpactBone(VertexConsumer vertices, PoseStack poseStack, GeoBone bone) {
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                poseStack.pushPose();
                cube.render(poseStack, vertices, 240, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                poseStack.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            drawImpactBone(vertices, poseStack, child);
        }
        poseStack.popPose();
    }

    private static void beamVertex(VertexConsumer vertices, Matrix4f pose, Vec3 pos, float u, float v, int alpha) {
        vertices.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(1.0F, 1.0F, 1.0F, alpha / 255.0F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(240)
                .setNormal(0.0F, -1.0F, 0.0F);
    }
}
