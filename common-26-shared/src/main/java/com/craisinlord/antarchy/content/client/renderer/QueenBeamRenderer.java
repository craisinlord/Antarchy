package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.vfx.QueenChargePainting;
import com.craisinlord.antarchy.content.entity.queen.QueenBeamEntity;
import com.craisinlord.anthology.beam.client.BeamRenderTypes;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class QueenBeamRenderer extends EntityRenderer<QueenBeamEntity, QueenBeamRenderer.BeamRenderState> {
    private static final int SIDES = 14;
    private static final float CORE_RADIUS = 0.42F;
    private static final float CORE_REPEAT = 4.0F;
    private static final float GLOW_REPEAT = 6.0F;
    private static final float CORE_SCROLL = 0.2F;
    private static final float GLOW_SCROLL = 0.15F;
    private static final float END_SIZE = 1.5F;
    private static final float END_BACK = 1.5F;
    private static final Look RED = new Look("red", new float[]{1.0F, 0.94F, 0.86F}, new float[]{1.0F, 0.23F, 0.14F});
    private static final Look PURPLE = new Look("purple", new float[]{0.94F, 0.85F, 1.0F}, new float[]{0.65F, 0.3F, 1.0F});
    private static final Look BLACK = new Look("black", new float[]{1.0F, 0.89F, 0.93F}, new float[]{0.64F, 0.07F, 0.18F});
    private static final float[] GLIMMER_CORE = {0.3F, 0.82F, 0.84F};
    private static final float[] GLIMMER_GLOW = {0.06F, 0.46F, 0.52F};
    private static final Look GLIMMER_RED = Look.glimmer("red");
    private static final Look GLIMMER_PURPLE = Look.glimmer("purple");
    private static final Look GLIMMER_BLACK = Look.glimmer("black");
    private static final Map<Identifier, RenderType> SWIRLS = new HashMap<>();

    public QueenBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public BeamRenderState createRenderState() {
        return new BeamRenderState();
    }

    @Override
    protected boolean affectedByCulling(QueenBeamEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(QueenBeamEntity entity, BeamRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        QueenChargePainting.open(entity);
        state.time = BossClock.renderTime(partialTick);
        state.width = entity.width(state.time);
        state.radius = entity.radius();
        Vec3 at = entity.getPosition(partialTick);
        Vec3 throat = QueenRenderer.throat(entity.head(), at.add(entity.start(partialTick)), state.time);
        state.start = throat == null ? entity.start(partialTick) : throat.subtract(at);
        state.axis = entity.end(partialTick).subtract(state.start);
        state.span = entity.span();
        state.look = look(entity);
    }

    @Override
    public void submit(BeamRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        double reach = state.axis.length();
        if (state.width <= 0.01F || reach < 0.05D || !camera.cullFrustum.isVisible(state.span)) {
            return;
        }
        Vec3 direction = state.axis.scale(1.0D / reach);
        Look look = state.look;
        float length = (float) reach;
        float width = state.width;
        float radius = state.radius;
        float yaw = (float) Math.atan2(direction.z, direction.x);
        float pitch = (float) Math.acos(Math.clamp(direction.y, -1.0D, 1.0D));
        float scroll = (float) state.time;
        poseStack.pushPose();
        poseStack.translate(state.start.x, state.start.y, state.start.z);
        poseStack.last().rotate(Axis.YP.rotation(Mth.HALF_PI - yaw));
        poseStack.last().rotate(Axis.XP.rotation(-Mth.HALF_PI + pitch));
        poseStack.last().rotate(Axis.ZP.rotationDegrees(45.0F));
        collector.submitCustomGeometry(poseStack, swirl(look.inner()), (pose, buffer) ->
                drawTube(buffer, pose.pose(), length, CORE_RADIUS * radius * width, CORE_REPEAT, -scroll * CORE_SCROLL, look.core(), width));
        collector.submitCustomGeometry(poseStack, swirl(look.outer()), (pose, buffer) ->
                drawTube(buffer, pose.pose(), length, radius * width, GLOW_REPEAT, -scroll * GLOW_SCROLL, look.glow(), width));
        Identifier end = (Mth.floor(state.time) / 2) % 2 == 0 ? look.endFirst() : look.endSecond();
        collector.submitCustomGeometry(poseStack, BeamRenderTypes.beam(end), (pose, buffer) ->
                BeamSubmits.drawBeamImpact(buffer, pose.pose(), length - END_BACK, END_SIZE * width));
        poseStack.popPose();
    }

    private static RenderType swirl(Identifier texture) {
        return SWIRLS.computeIfAbsent(texture, location -> RenderTypes.energySwirl(location, 0.0F, 0.0F));
    }

    private static Look look(QueenBeamEntity entity) {
        boolean glimmer = entity.isGlimmerEcho();
        return switch (entity.head()) {
            case RIGHT -> glimmer ? GLIMMER_RED : RED;
            case LEFT -> glimmer ? GLIMMER_PURPLE : PURPLE;
            case CENTER -> glimmer ? GLIMMER_BLACK : BLACK;
        };
    }

    private static void drawTube(VertexConsumer buffer, Matrix4f pose, float length, float radius, float repeat, float scroll,
                                 float[] color, float strength) {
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

    private record Look(Identifier inner, Identifier outer, Identifier endFirst, Identifier endSecond,
                        float[] core, float[] glow) {
        private Look(String colour, float[] core, float[] glow) {
            this(texture(colour, "inner"), texture(colour, "outer"), texture(colour, "end_1"), texture(colour, "end_2"), core, glow);
        }

        private static Look glimmer(String colour) {
            return new Look(glimmerTexture(colour, "inner"), glimmerTexture(colour, "outer"), glimmerTexture(colour, "end_1"),
                    glimmerTexture(colour, "end_2"), GLIMMER_CORE, GLIMMER_GLOW);
        }

        private static Identifier texture(String colour, String part) {
            return Antarchy.id("textures/entity/queen/queen_" + colour + "_beam_" + part + ".png");
        }

        private static Identifier glimmerTexture(String colour, String part) {
            return GlimmerEchoRendering.texture("queen_" + colour + "_beam_" + part);
        }
    }

    public static final class BeamRenderState extends EntityRenderState {
        private Vec3 start = Vec3.ZERO;
        private Vec3 axis = Vec3.ZERO;
        private AABB span = new AABB(Vec3.ZERO, Vec3.ZERO);
        private Look look = RED;
        private double time;
        private float width;
        private float radius;
    }
}
