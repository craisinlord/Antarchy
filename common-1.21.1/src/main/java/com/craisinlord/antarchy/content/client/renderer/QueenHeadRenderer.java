package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.QueenModel;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenHeadEntity;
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
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtil;

public class QueenHeadRenderer extends GeoEntityRenderer<QueenHeadEntity> {
    private static final float HANGING_PITCH = -35.0F;
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    private final Map<QueenHead, Piece> pieces = new EnumMap<>(QueenHead.class);
    private BakedGeoModel measured;

    public QueenHeadRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(QueenHeadEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(QueenHeadEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        BakedGeoModel baked = this.getGeoModel().getBakedModel(QueenModel.GEOMETRY);
        Piece piece = this.piece(baked, entity.head());
        if (piece == null) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        float fallen = entity.fallen(time);
        float settle = fallen * fallen * (3.0F - 2.0F * fallen);
        Vec3 place = entity.placeAt(time).subtract(entity.getPosition(partialTick));
        ResourceLocation texture = entity.glimmer() ? QueenModel.GLIMMER_TEXTURE : QueenModel.TEXTURE;
        RenderType type = entity.glimmer() ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
        int colour = entity.glimmer() ? GLIMMER_COLOUR : 0xFFFFFFFF;

        poseStack.pushPose();
        poseStack.translate(place.x, place.y, place.z);
        if (entity.upsideDown()) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(entity.yaw() - 180.0F));
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.yaw()));
        }
        poseStack.scale(QueenModel.RENDER_SCALE, QueenModel.RENDER_SCALE, QueenModel.RENDER_SCALE);
        poseStack.translate(0.0F, piece.lift() * fallen, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(HANGING_PITCH * (1.0F - settle)));
        poseStack.translate(-piece.pivot().x, -piece.pivot().y, -piece.pivot().z);
        for (GeoBone ancestor : piece.ancestors()) {
            rest(poseStack, ancestor);
        }
        this.draw(poseStack, piece.root(), bufferSource.getBuffer(type), packedLight, colour);
        poseStack.popPose();
    }

    private void draw(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int colour) {
        poseStack.pushPose();
        rest(poseStack, bone);
        this.renderCubesOfBone(poseStack, bone, buffer, packedLight, OverlayTexture.NO_OVERLAY, colour);
        for (GeoBone child : bone.getChildBones()) {
            this.draw(poseStack, child, buffer, packedLight, colour);
        }
        poseStack.popPose();
    }

    private Piece piece(BakedGeoModel baked, QueenHead head) {
        if (baked != this.measured) {
            this.pieces.clear();
            this.measured = baked;
        }
        return this.pieces.computeIfAbsent(head, key -> measure(baked, key));
    }

    private static Piece measure(BakedGeoModel baked, QueenHead head) {
        GeoBone root = baked.getBone(head.pieceBone()).orElse(null);
        if (root == null) {
            return null;
        }
        List<GeoBone> ancestors = new ArrayList<>();
        for (GeoBone bone = root.getParent(); bone != null; bone = bone.getParent()) {
            ancestors.addFirst(bone);
        }
        PoseStack measure = new PoseStack();
        for (GeoBone ancestor : ancestors) {
            rest(measure, ancestor);
        }
        Vector3f pivot = measure.last().pose().transformPosition(root.getPivotX() / 16.0F, root.getPivotY() / 16.0F, root.getPivotZ() / 16.0F, new Vector3f());
        float lowest = lowest(measure, root, Float.MAX_VALUE);
        return new Piece(root, List.copyOf(ancestors), pivot, pivot.y - lowest);
    }

    private static float lowest(PoseStack poseStack, GeoBone bone, float lowest) {
        poseStack.pushPose();
        rest(poseStack, bone);
        Vector3f point = new Vector3f();
        for (GeoCube cube : bone.getCubes()) {
            poseStack.pushPose();
            RenderUtil.translateToPivotPoint(poseStack, cube);
            RenderUtil.rotateMatrixAroundCube(poseStack, cube);
            RenderUtil.translateAwayFromPivotPoint(poseStack, cube);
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
            lowest = lowest(poseStack, child, lowest);
        }
        poseStack.popPose();
        return lowest;
    }

    static void rest(PoseStack poseStack, GeoBone bone) {
        BoneSnapshot rest = bone.getInitialSnapshot();
        poseStack.translate(-rest.getOffsetX() / 16.0F, rest.getOffsetY() / 16.0F, rest.getOffsetZ() / 16.0F);
        poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
        if (rest.getRotZ() != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotation(rest.getRotZ()));
        }
        if (rest.getRotY() != 0.0F) {
            poseStack.mulPose(Axis.YP.rotation(rest.getRotY()));
        }
        if (rest.getRotX() != 0.0F) {
            poseStack.mulPose(Axis.XP.rotation(rest.getRotX()));
        }
        poseStack.scale(rest.getScaleX(), rest.getScaleY(), rest.getScaleZ());
        poseStack.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
    }

    private record Piece(GeoBone root, List<GeoBone> ancestors, Vector3f pivot, float lift) {
    }

    private static final class Model extends GeoModel<QueenHeadEntity> {
        @Override
        public ResourceLocation getModelResource(QueenHeadEntity animatable) {
            return QueenModel.GEOMETRY;
        }

        @Override
        public ResourceLocation getTextureResource(QueenHeadEntity animatable) {
            return animatable.glimmer() ? QueenModel.GLIMMER_TEXTURE : QueenModel.TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(QueenHeadEntity animatable) {
            return QueenModel.ANIMATIONS;
        }
    }
}
