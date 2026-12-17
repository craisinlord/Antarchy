package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KingModel;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingHeadEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class KingHeadRenderer extends EntityRenderer<KingHeadEntity, KingHeadRenderer.HeadRenderState> {
    private static final float HANGING_PITCH = -35.0F;
    private static final double CULL_REACH = 16.0D;
    private static final double FLAT = 0.01D;
    private static final Vector3f NO_TURN = new Vector3f();
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    private final KingModel model = new KingModel();
    private final Map<KingHead, Piece> pieces = new EnumMap<>(KingHead.class);
    private BakedGeoModel measured;

    public KingHeadRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public HeadRenderState createRenderState() {
        return new HeadRenderState();
    }

    protected AABB getBoundingBoxForCulling(KingHeadEntity entity) {
        return entity.getBoundingBox().inflate(CULL_REACH);
    }

    protected AABB getBoundingBoxForCulling(KingHeadEntity entity, float partialTick) {
        return this.getBoundingBoxForCulling(entity);
    }

    @Override
    public void extractRenderState(KingHeadEntity entity, HeadRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        double time = BossClock.renderTime(partialTick);
        state.piece = this.piece(this.model.getBakedModel(KingModel.GEOMETRY), entity.head());
        state.fallen = entity.fallen(time);
        state.pose = KingDeadPose.at(entity.head(), state.fallen, entity.landedFor(time));
        state.place = entity.placeAt(time).subtract(entity.getPosition(partialTick));
        state.yaw = entity.yaw();
        state.glimmer = entity.glimmer();
    }

    @Override
    public void submit(HeadRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Piece piece = state.piece;
        if (piece == null) {
            return;
        }
        float settle = state.fallen * state.fallen * (3.0F - 2.0F * state.fallen);
        Identifier texture = state.glimmer ? KingModel.GLIMMER_TEXTURE : KingModel.TEXTURE;
        RenderType type = state.glimmer ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
        int colour = state.glimmer ? GLIMMER_COLOUR : 0xFFFFFFFF;
        int light = state.lightCoords;

        poseStack.pushPose();
        poseStack.translate(state.place.x, state.place.y, state.place.z);
        poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - state.yaw));
        poseStack.scale(KingModel.RENDER_SCALE, KingModel.RENDER_SCALE, KingModel.RENDER_SCALE);
        poseStack.translate(0.0F, state.pose.lift(piece.lifts()) * state.fallen, 0.0F);
        poseStack.last().rotate(Axis.XP.rotationDegrees(HANGING_PITCH * (1.0F - settle)));
        poseStack.translate(-piece.pivot().x, -piece.pivot().y, -piece.pivot().z);
        for (GeoBone ancestor : piece.ancestors()) {
            rest(poseStack, ancestor, NO_TURN);
        }
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            PoseStack posed = new PoseStack();
            posed.last().set(pose);
            draw(posed, piece.root(), buffer, light, colour, state.pose);
        });
        poseStack.popPose();
    }

    private static void draw(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int light, int colour, DeadPose pose) {
        poseStack.pushPose();
        rest(poseStack, bone, pose.of(bone.name()));
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                poseStack.pushPose();
                cube.render(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, colour);
                poseStack.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            draw(poseStack, child, buffer, light, colour, pose);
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
        for (GeoBone bone = root.parent(); bone != null; bone = bone.parent()) {
            ancestors.addFirst(bone);
        }
        PoseStack measure = new PoseStack();
        for (GeoBone ancestor : ancestors) {
            rest(measure, ancestor, NO_TURN);
        }
        Vector3f pivot = measure.last().pose().transformPosition(root.pivotX() / 16.0F, root.pivotY() / 16.0F, root.pivotZ() / 16.0F, new Vector3f());
        float[] lifts = new float[DeadPose.LIFT_STEPS + 1];
        for (int step = 0; step <= DeadPose.LIFT_STEPS; step++) {
            lifts[step] = pivot.y - lowest(measure, root, KingDeadPose.held((float) step / DeadPose.LIFT_STEPS), Float.MAX_VALUE);
        }
        return new Piece(root, List.copyOf(ancestors), pivot, lifts);
    }

    private static float lowest(PoseStack poseStack, GeoBone bone, DeadPose pose, float lowest) {
        poseStack.pushPose();
        rest(poseStack, bone, pose.of(bone.name()));
        if (bone instanceof CuboidGeoBone cuboid) {
            Vector3f point = new Vector3f();
            for (GeoCube cube : cuboid.cubes) {
                if (cube.size().x < FLAT || cube.size().y < FLAT || cube.size().z < FLAT) {
                    continue;
                }
                poseStack.pushPose();
                cube.translateToPivotPoint(poseStack);
                cube.rotate(poseStack);
                cube.translateAwayFromPivotPoint(poseStack);
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) {
                        continue;
                    }
                    for (GeoVertex vertex : quad.vertices()) {
                        lowest = Math.min(lowest, poseStack.last().pose().transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), point).y);
                    }
                }
                poseStack.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            lowest = lowest(poseStack, child, pose, lowest);
        }
        poseStack.popPose();
        return lowest;
    }

    private static void rest(PoseStack poseStack, GeoBone bone, Vector3f turn) {
        bone.translateToPivotPoint(poseStack);
        poseStack.last().rotate(new Quaternionf().rotationZYX(bone.baseRotZ() + turn.z, bone.baseRotY() - turn.y, bone.baseRotX() - turn.x));
        bone.translateAwayFromPivotPoint(poseStack);
    }

    private record Piece(GeoBone root, List<GeoBone> ancestors, Vector3f pivot, float[] lifts) {
    }

    public static final class HeadRenderState extends EntityRenderState {
        private Piece piece;
        private DeadPose pose = KingDeadPose.held(1.0F);
        private Vec3 place = Vec3.ZERO;
        private float fallen;
        private float yaw;
        private boolean glimmer;
    }
}
