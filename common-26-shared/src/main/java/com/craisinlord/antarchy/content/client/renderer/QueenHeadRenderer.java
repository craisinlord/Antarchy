package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.QueenModel;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenHeadEntity;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class QueenHeadRenderer extends EntityRenderer<QueenHeadEntity, QueenHeadRenderer.HeadRenderState> {
    private static final float HANGING_PITCH = -35.0F;
    private static final Vector3f NO_TURN = new Vector3f();
    private static final int GLIMMER_COLOUR = 0xC7FFFFFF;

    private final QueenModel model = new QueenModel();
    private final Map<QueenHead, Piece> pieces = new EnumMap<>(QueenHead.class);
    private BakedGeoModel measured;

    public QueenHeadRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public HeadRenderState createRenderState() {
        return new HeadRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenHeadEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(QueenHeadEntity entity, HeadRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        double time = BossClock.renderTime(partialTick);
        state.piece = this.piece(this.model.getBakedModel(QueenModel.GEOMETRY), entity.head());
        state.fallen = entity.fallen(time);
        state.waiting = entity.waiting(time);
        state.tumble = entity.tumble(time);
        state.pose = QueenDeadPose.at(entity.head(), state.fallen, entity.landedFor(time));
        state.place = entity.placeAt(time).subtract(entity.getPosition(partialTick));
        state.yaw = entity.yaw();
        state.scale = entity.scale();
        state.glimmer = entity.glimmer();
        state.upsideDown = entity.upsideDown();
    }

    @Override
    public void submit(HeadRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Piece piece = state.piece;
        if (piece == null || state.waiting) {
            return;
        }
        float settle = state.fallen * state.fallen * (3.0F - 2.0F * state.fallen);
        Identifier texture = state.glimmer ? QueenModel.GLIMMER_TEXTURE : QueenModel.TEXTURE;
        RenderType type = state.glimmer ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
        int colour = state.glimmer ? GLIMMER_COLOUR : 0xFFFFFFFF;
        int light = state.lightCoords;

        poseStack.pushPose();
        poseStack.translate(state.place.x, state.place.y, state.place.z);
        if (state.upsideDown) {
            poseStack.last().rotate(Axis.ZP.rotationDegrees(180.0F));
            poseStack.last().rotate(Axis.YP.rotationDegrees(state.yaw - 180.0F));
        } else {
            poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - state.yaw));
        }
        float scale = QueenModel.RENDER_SCALE * state.scale;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-piece.middle().x * state.fallen, state.pose.lift(piece.lifts()) * state.fallen, -piece.middle().z * state.fallen);
        poseStack.last().rotate(Axis.XP.rotationDegrees(HANGING_PITCH * (1.0F - settle) + state.tumble));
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
            lifts[step] = pivot.y - bounds(measure, root, QueenDeadPose.held((float) step / DeadPose.LIFT_STEPS), new Bounds()).low.y;
        }
        Bounds settled = bounds(measure, root, QueenDeadPose.SETTLED, new Bounds());
        Vector3f middle = new Vector3f(settled.low).add(settled.high).mul(0.5F).sub(pivot);
        return new Piece(root, List.copyOf(ancestors), pivot, lifts, middle);
    }

    private static Bounds bounds(PoseStack poseStack, GeoBone bone, DeadPose pose, Bounds bounds) {
        poseStack.pushPose();
        rest(poseStack, bone, pose.of(bone.name()));
        if (bone instanceof CuboidGeoBone cuboid) {
            Vector3f point = new Vector3f();
            for (GeoCube cube : cuboid.cubes) {
                poseStack.pushPose();
                cube.translateToPivotPoint(poseStack);
                cube.rotate(poseStack);
                cube.translateAwayFromPivotPoint(poseStack);
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) {
                        continue;
                    }
                    for (GeoVertex vertex : quad.vertices()) {
                        bounds.add(poseStack.last().pose().transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), point));
                    }
                }
                poseStack.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            bounds(poseStack, child, pose, bounds);
        }
        poseStack.popPose();
        return bounds;
    }

    private static void rest(PoseStack poseStack, GeoBone bone, Vector3f turn) {
        bone.translateToPivotPoint(poseStack);
        poseStack.last().rotate(new Quaternionf().rotationZYX(bone.baseRotZ() + turn.z, bone.baseRotY() - turn.y, bone.baseRotX() - turn.x));
        bone.translateAwayFromPivotPoint(poseStack);
    }

    private record Piece(GeoBone root, List<GeoBone> ancestors, Vector3f pivot, float[] lifts, Vector3f middle) {
    }

    private static final class Bounds {
        private final Vector3f low = new Vector3f(Float.MAX_VALUE);
        private final Vector3f high = new Vector3f(-Float.MAX_VALUE);

        private void add(Vector3f point) {
            this.low.min(point);
            this.high.max(point);
        }
    }

    public static final class HeadRenderState extends EntityRenderState {
        private Piece piece;
        private DeadPose pose = QueenDeadPose.SETTLED;
        private Vec3 place = Vec3.ZERO;
        private float fallen;
        private float tumble;
        private boolean waiting;
        private float yaw;
        private float scale = 1.0F;
        private boolean glimmer;
        private boolean upsideDown;
    }
}
