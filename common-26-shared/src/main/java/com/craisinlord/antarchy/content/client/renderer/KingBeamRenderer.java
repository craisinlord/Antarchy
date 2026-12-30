package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.vfx.KingChargePainting;
import com.craisinlord.antarchy.content.entity.king.KingBeamEntity;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.anthology.beam.client.BeamRenderTypes;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class KingBeamRenderer extends EntityRenderer<KingBeamEntity, KingBeamRenderer.BeamRenderState> {
    private static final float CORE_RADIUS = 0.42F;
    private static final float CORE_REPEAT = 4.0F;
    private static final float GLOW_REPEAT = 6.0F;
    private static final float CORE_SCROLL = 0.2F;
    private static final float GLOW_SCROLL = 0.15F;
    private static final double SCROLL_LOOP_TICKS = 20.0D;
    private static final float WIDER_THAN_IT_HITS = 1.1F;
    private static final float END_SIZE = 1.5F;
    private static final float END_BACK = 1.5F;
    private static final double THREAD = 0.13D;
    private static final Map<KingHead, Look> LOOKS = new EnumMap<>(KingHead.class);
    private static final Map<KingHead, Look> GLIMMER_LOOKS = new EnumMap<>(KingHead.class);

    static {
        LOOKS.put(KingHead.FIRE, look("fire", false, new float[]{1.0F, 0.95F, 0.85F}, new float[]{1.0F, 0.48F, 0.16F}));
        LOOKS.put(KingHead.CROWN, look("lightning", false, new float[]{1.0F, 0.98F, 0.88F}, new float[]{1.0F, 0.8F, 0.24F}));
        LOOKS.put(KingHead.ICE, look("ice", false, new float[]{0.92F, 0.98F, 1.0F}, new float[]{0.39F, 0.8F, 1.0F}));
        for (KingHead head : KingHead.values()) {
            String name = head == KingHead.CROWN ? "lightning" : head == KingHead.FIRE ? "fire" : "ice";
            GLIMMER_LOOKS.put(head, look(name, true, new float[]{0.3F, 0.82F, 0.84F}, new float[]{0.06F, 0.46F, 0.52F}));
        }
    }

    private record Look(Identifier inner, Identifier outer, Identifier[] ends, float[] core, float[] glow) {
    }

    public KingBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    private static Look look(String name, boolean glimmer, float[] core, float[] glow) {
        return new Look(texture(name, "inner", glimmer), texture(name, "outer", glimmer), new Identifier[]{texture(name, "end_1", glimmer), texture(name, "end_2", glimmer)}, core, glow);
    }

    private static Identifier texture(String name, String part, boolean glimmer) {
        return glimmer ? GlimmerEchoRendering.texture("king_" + name + "_beam_" + part) : Antarchy.id("textures/entity/king/" + name + "_beam_" + part + ".png");
    }

    @Override
    public BeamRenderState createRenderState() {
        return new BeamRenderState();
    }

    protected AABB getBoundingBoxForCulling(KingBeamEntity entity) {
        return entity.getBoundingBoxForCulling();
    }

    protected AABB getBoundingBoxForCulling(KingBeamEntity entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }

    @Override
    public void extractRenderState(KingBeamEntity entity, BeamRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        KingChargePainting.open(entity);
        state.thread = null;
        state.time = BossClock.renderTime(partialTick);
        state.width = entity.width(state.time);
        if (state.width <= 0.01F) {
            return;
        }
        Vec3 at = entity.getPosition(partialTick);
        Vec3 throat = KingRenderer.throat(entity.king(), entity.head(), state.time);
        state.start = (throat == null ? entity.from(partialTick) : throat).subtract(at);
        Vec3 end = entity.to(partialTick).subtract(at);
        state.axis = end.subtract(state.start);
        state.half = entity.half();
        state.look = (entity.glimmer() ? GLIMMER_LOOKS : LOOKS).get(entity.head());
        if (entity.head() == KingHead.CROWN) {
            state.thread = new KingLightning(state.time, Math.min(state.start.y, end.y));
            state.thread.zap(state.start, end, THREAD * state.width, 2.4D, 0.6D, 0);
            state.threadGlow = KingLightning.glow(KingHead.CROWN, entity.glimmer());
        }
    }

    @Override
    public void submit(BeamRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        double reach = state.axis.length();
        if (state.width <= 0.01F || reach < 0.05D) {
            return;
        }
        Look look = state.look;
        float width = state.width;
        float length = (float) reach;
        float radius = state.half * WIDER_THAN_IT_HITS * width;
        float splash = END_SIZE * Mth.sqrt(state.half) * width;
        float scroll = (float) (state.time % SCROLL_LOOP_TICKS);
        poseStack.pushPose();
        poseStack.translate(state.start.x, state.start.y, state.start.z);
        poseStack.last().rotate(Axis.YP.rotation(Mth.HALF_PI - (float) Math.atan2(state.axis.z, state.axis.x)));
        poseStack.last().rotate(Axis.XP.rotation(-Mth.HALF_PI + (float) Math.acos(Math.clamp(state.axis.y / reach, -1.0D, 1.0D))));
        poseStack.last().rotate(Axis.ZP.rotationDegrees(45.0F));
        collector.submitCustomGeometry(poseStack, QueenBeamRenderer.swirl(look.inner()), (pose, buffer) ->
                QueenBeamRenderer.drawTube(buffer, pose.pose(), length, CORE_RADIUS * radius, CORE_REPEAT, -scroll * CORE_SCROLL, look.core(), width));
        collector.submitCustomGeometry(poseStack, QueenBeamRenderer.swirl(look.outer()), (pose, buffer) ->
                QueenBeamRenderer.drawTube(buffer, pose.pose(), length, radius, GLOW_REPEAT, -scroll * GLOW_SCROLL, look.glow(), width));
        collector.submitCustomGeometry(poseStack, BeamRenderTypes.beam(look.ends()[(Mth.floor(state.time) / 2) % 2]), (pose, buffer) ->
                BeamSubmits.drawBeamImpact(buffer, pose.pose(), length - END_BACK, splash));
        poseStack.popPose();
        if (state.thread != null) {
            state.thread.submit(poseStack, collector, state.threadGlow, width);
        }
    }

    public static final class BeamRenderState extends EntityRenderState {
        private Vec3 start = Vec3.ZERO;
        private Vec3 axis = Vec3.ZERO;
        private Look look = LOOKS.get(KingHead.FIRE);
        @Nullable
        private KingLightning thread;
        private float[] threadGlow = {};
        private double time;
        private float width;
        private float half;
    }
}
