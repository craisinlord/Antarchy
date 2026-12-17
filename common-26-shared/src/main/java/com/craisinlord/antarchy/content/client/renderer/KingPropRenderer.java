package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.king.KingPropEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.beam.client.BeamRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class KingPropRenderer extends EntityRenderer<KingPropEntity, KingPropRenderer.PropRenderState> {
    private static final Identifier INNER = Antarchy.id("textures/entity/king/bolt_inner.png");
    private static final Identifier OUTER = Antarchy.id("textures/entity/king/bolt_outer.png");
    private static final Identifier END_FIRST = Antarchy.id("textures/entity/king/bolt_end_1.png");
    private static final Identifier END_SECOND = Antarchy.id("textures/entity/king/bolt_end_2.png");
    private static final RenderType INNER_TYPE = RenderTypes.energySwirl(INNER, 0.0F, 0.0F);
    private static final RenderType OUTER_TYPE = RenderTypes.energySwirl(OUTER, 0.0F, 0.0F);
    private static final float[] CORE = {1.0F, 1.0F, 1.0F};
    private static final float[] GLOW = {1.0F, 0.95F, 0.85F};
    private static final int SIDES = 10;
    private static final float CORE_RADIUS = 0.22F;
    private static final float GLOW_RADIUS = 0.55F;
    private static final float END_SIZE = 1.0F;
    private static final float CROWN_SCALE = 0.62F;
    private static final float CROWN_ABOVE = 0.35F;
    private static final int CRACK_STAGE = 6;

    private final BlockModelResolver blockModelResolver;

    public KingPropRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public PropRenderState createRenderState() {
        return new PropRenderState();
    }

    @Override
    protected boolean affectedByCulling(KingPropEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(KingPropEntity entity, PropRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.time = BossClock.renderTime(partialTick);
        state.crown = entity.kind() == KingPropEntity.CROWN;
        state.shown = false;
        Vec3 origin = entity.getPosition(partialTick);
        if (state.crown) {
            this.extractCrown(entity, state, origin, partialTick);
        } else {
            state.width = entity.width(state.time);
            state.start = entity.from().subtract(origin);
            state.axis = entity.to().subtract(entity.from());
            state.shown = state.width > 0.01F && state.axis.length() >= 0.05D;
        }
    }

    private void extractCrown(KingPropEntity entity, PropRenderState state, Vec3 origin, float partialTick) {
        Entity owner = entity.owner();
        if (owner == null) {
            return;
        }
        state.start = owner.getPosition(partialTick).add(0.0D, owner.getBbHeight() + CROWN_ABOVE, 0.0D).subtract(origin);
        double age = entity.age(state.time);
        float leaving = (float) Math.clamp(age / KingPropEntity.CROWN_LEAVES_TICKS, 0.0D, 1.0D);
        state.width = CROWN_SCALE;
        state.lift = 0.0F;
        state.tilt = 0.0F;
        switch (entity.state()) {
            case KingPropEntity.OBEYED -> {
                state.lift = 1.5F * leaving * leaving;
                state.width *= 1.0F - leaving;
            }
            case KingPropEntity.JUDGED -> {
                state.lift = -owner.getBbHeight() * leaving * leaving;
                state.tilt = 70.0F * leaving;
                state.width *= 1.0F - 0.6F * leaving;
            }
            case KingPropEntity.BOUND -> state.width *= (float) Math.clamp(age / 4.0D, 0.0D, 1.0D);
            default -> {
            }
        }
        state.spin = (float) (state.time * 2.0D % 360.0D);
        if (entity.state() == KingPropEntity.CRACKED) {
            state.spin += (float) Math.sin(state.time * 1.3D) * 8.0F;
        }
        state.cracked = entity.state() == KingPropEntity.CRACKED || entity.state() == KingPropEntity.JUDGED;
        state.shown = state.width > 0.01F;
        this.blockModelResolver.update(state.model, AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState(), BlockDisplayContext.create());
    }

    @Override
    public void submit(PropRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.shown) {
            return;
        }
        if (state.crown) {
            crown(state, poseStack, collector);
        } else {
            bolt(state, poseStack, collector);
        }
    }

    private static void crown(PropRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.pushPose();
        poseStack.translate(state.start.x, state.start.y + state.lift, state.start.z);
        poseStack.last().rotate(Axis.YP.rotationDegrees(state.spin));
        poseStack.last().rotate(Axis.XP.rotationDegrees(state.tilt));
        poseStack.scale(state.width, state.width, state.width);
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        state.model.submit(poseStack, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        if (state.cracked) {
            CrackedBlockSubmit.submit(AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState(), CRACK_STAGE, poseStack, collector);
        }
        poseStack.popPose();
    }

    private static void bolt(PropRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        float width = state.width;
        float length = (float) state.axis.length();
        Vec3 direction = state.axis.normalize();
        float yaw = (float) Math.atan2(direction.z, direction.x);
        float pitch = (float) Math.acos(Math.clamp(direction.y, -1.0D, 1.0D));
        float scroll = (float) state.time;
        poseStack.pushPose();
        poseStack.translate(state.start.x, state.start.y, state.start.z);
        poseStack.last().rotate(Axis.YP.rotation(Mth.HALF_PI - yaw));
        poseStack.last().rotate(Axis.XP.rotation(-Mth.HALF_PI + pitch));
        collector.submitCustomGeometry(poseStack, INNER_TYPE, (pose, buffer) ->
                tube(buffer, pose.pose(), length, CORE_RADIUS * width, 3.0F, -scroll * 0.35F, CORE, width));
        collector.submitCustomGeometry(poseStack, OUTER_TYPE, (pose, buffer) ->
                tube(buffer, pose.pose(), length, GLOW_RADIUS * width, 5.0F, -scroll * 0.25F, GLOW, width));
        Identifier end = (Mth.floor(state.time) / 2) % 2 == 0 ? END_FIRST : END_SECOND;
        collector.submitCustomGeometry(poseStack, BeamRenderTypes.beam(end), (pose, buffer) ->
                BeamSubmits.drawBeamImpact(buffer, pose.pose(), length - 0.5F, END_SIZE * width));
        poseStack.popPose();
    }

    private static void tube(VertexConsumer buffer, Matrix4f pose, float length, float radius, float repeat, float scroll, float[] color, float strength) {
        float endV = scroll + length / repeat;
        for (int i = 0; i < SIDES; i++) {
            float a = Mth.TWO_PI * i / SIDES;
            float b = Mth.TWO_PI * (i + 1) / SIDES;
            float ax = Mth.cos(a) * radius;
            float ay = Mth.sin(a) * radius;
            float bx = Mth.cos(b) * radius;
            float by = Mth.sin(b) * radius;
            float u0 = (float) i / SIDES;
            float u1 = (float) (i + 1) / SIDES;
            vertex(buffer, pose, ax, ay, 0.0F, u0, scroll, color, strength);
            vertex(buffer, pose, ax, ay, length, u0, endV, color, strength);
            vertex(buffer, pose, bx, by, length, u1, endV, color, strength);
            vertex(buffer, pose, bx, by, 0.0F, u1, scroll, color, strength);
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, float x, float y, float z, float u, float v, float[] color, float strength) {
        buffer.addVertex(pose, x, y, z).setColor(color[0] * strength, color[1] * strength, color[2] * strength, 1.0F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0.0F, 1.0F, 0.0F);
    }

    public static final class PropRenderState extends EntityRenderState {
        private final BlockModelRenderState model = new BlockModelRenderState();
        private Vec3 start = Vec3.ZERO;
        private Vec3 axis = Vec3.ZERO;
        private double time;
        private float width;
        private float lift;
        private float tilt;
        private float spin;
        private boolean crown;
        private boolean cracked;
        private boolean shown;
    }
}
