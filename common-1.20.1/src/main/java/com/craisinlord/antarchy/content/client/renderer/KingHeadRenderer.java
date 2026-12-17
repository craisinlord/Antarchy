package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.KingModel;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingHeadEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

public class KingHeadRenderer extends GeoEntityRenderer<KingHeadEntity> {
    private static final float HANGING_PITCH = -35.0F;
    private static final double CULL_REACH = 16.0D;
    private static final double FLAT = 0.01D;
    private static final Vector3f NO_TURN = new Vector3f();
    private static final float GLIMMER_ALPHA = 0.78F;

    private final Map<KingHead, Piece> pieces = new EnumMap<>(KingHead.class);
    private BakedGeoModel measured;

    public KingHeadRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(KingHeadEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBox().inflate(CULL_REACH));
    }

    @Override
    public void render(KingHeadEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        BakedGeoModel baked = this.getGeoModel().getBakedModel(KingModel.GEOMETRY);
        Piece piece = this.piece(baked, entity.head());
        if (piece == null) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        float fallen = entity.fallen(time);
        float settle = fallen * fallen * (3.0F - 2.0F * fallen);
        DeadPose pose = KingDeadPose.at(entity.head(), fallen, entity.landedFor(time));
        Vec3 place = entity.placeAt(time).subtract(entity.getPosition(partialTick));
        ResourceLocation texture = entity.glimmer() ? KingModel.GLIMMER_TEXTURE : KingModel.TEXTURE;
        RenderType type = entity.glimmer() ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
        float alpha = entity.glimmer() ? GLIMMER_ALPHA : 1.0F;

        poseStack.pushPose();
        poseStack.translate(place.x, place.y, place.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.yaw()));
        poseStack.scale(KingModel.RENDER_SCALE, KingModel.RENDER_SCALE, KingModel.RENDER_SCALE);
        poseStack.translate(0.0F, pose.lift(piece.lifts()) * fallen, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(HANGING_PITCH * (1.0F - settle)));
        poseStack.translate(-piece.pivot().x, -piece.pivot().y, -piece.pivot().z);
        for (GeoBone ancestor : piece.ancestors()) {
            rest(poseStack, ancestor);
        }
        this.draw(poseStack, piece.root(), bufferSource.getBuffer(type), packedLight, alpha, pose);
        poseStack.popPose();
    }

    private void draw(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, float alpha, DeadPose pose) {
        poseStack.pushPose();
        rest(poseStack, bone, pose.of(bone.getName()));
        this.renderCubesOfBone(poseStack, bone, buffer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
        for (GeoBone child : bone.getChildBones()) {
            this.draw(poseStack, child, buffer, packedLight, alpha, pose);
        }
        poseStack.popPose();
    }

    private Piece piece(BakedGeoModel baked, KingHead head) {
        if (baked != this.measured) {
            this.pieces.clear();
            this.measured = baked;
        }
        return this.pieces.computeIfAbsent(head, key -> measure(baked, key));
    }

    private static Piece measure(BakedGeoModel baked, KingHead head) {
        GeoBone root = baked.getBone(head.pieceBone()).orElse(null);
        if (root == null) {
            return null;
        }
        List<GeoBone> ancestors = new ArrayList<>();
        for (GeoBone bone = root.getParent(); bone != null; bone = bone.getParent()) {
            ancestors.add(0, bone);
        }
        PoseStack measure = new PoseStack();
        for (GeoBone ancestor : ancestors) {
            rest(measure, ancestor);
        }
        Vector3f pivot = measure.last().pose().transformPosition(root.getPivotX() / 16.0F, root.getPivotY() / 16.0F, root.getPivotZ() / 16.0F, new Vector3f());
        float[] lifts = new float[DeadPose.LIFT_STEPS + 1];
        for (int step = 0; step <= DeadPose.LIFT_STEPS; step++) {
            lifts[step] = pivot.y - lowest(measure, root, KingDeadPose.held((float) step / DeadPose.LIFT_STEPS), Float.MAX_VALUE);
        }
        return new Piece(root, List.copyOf(ancestors), pivot, lifts);
    }

    private static float lowest(PoseStack poseStack, GeoBone bone, DeadPose pose, float lowest) {
        poseStack.pushPose();
        rest(poseStack, bone, pose.of(bone.getName()));
        Vector3f point = new Vector3f();
        for (GeoCube cube : bone.getCubes()) {
            if (cube.size().x < FLAT || cube.size().y < FLAT || cube.size().z < FLAT) {
                continue;
            }
            poseStack.pushPose();
            RenderUtils.translateToPivotPoint(poseStack, cube);
            RenderUtils.rotateMatrixAroundCube(poseStack, cube);
            RenderUtils.translateAwayFromPivotPoint(poseStack, cube);
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                for (GeoVertex vertex : quad.vertices()) {
                    lowest = Math.min(lowest, poseStack.last().pose().transformPosition(vertex.position(), point).y);
                }
            }
            poseStack.popPose();
        }
        for (GeoBone child : bone.getChildBones()) {
            lowest = lowest(poseStack, child, pose, lowest);
        }
        poseStack.popPose();
        return lowest;
    }

    static void rest(PoseStack poseStack, GeoBone bone) {
        rest(poseStack, bone, NO_TURN);
    }

    private static void rest(PoseStack poseStack, GeoBone bone, Vector3f turn) {
        BoneSnapshot rest = bone.getInitialSnapshot();
        poseStack.translate(-rest.getOffsetX() / 16.0F, rest.getOffsetY() / 16.0F, rest.getOffsetZ() / 16.0F);
        poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
        poseStack.mulPose(Axis.ZP.rotation(rest.getRotZ() + turn.z));
        poseStack.mulPose(Axis.YP.rotation(rest.getRotY() - turn.y));
        poseStack.mulPose(Axis.XP.rotation(rest.getRotX() - turn.x));
        poseStack.scale(rest.getScaleX(), rest.getScaleY(), rest.getScaleZ());
        poseStack.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
    }

    private record Piece(GeoBone root, List<GeoBone> ancestors, Vector3f pivot, float[] lifts) {
    }

    private static final class Model extends GeoModel<KingHeadEntity> {
        @Override
        public ResourceLocation getModelResource(KingHeadEntity animatable) {
            return KingModel.GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(KingHeadEntity animatable) {
            return animatable.glimmer() ? KingModel.GLIMMER_TEXTURE : KingModel.TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(KingHeadEntity animatable) {
            return KingModel.ANIMATIONS;
        }
    }
}
