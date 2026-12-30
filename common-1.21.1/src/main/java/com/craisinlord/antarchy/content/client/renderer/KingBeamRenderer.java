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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class KingBeamRenderer extends EntityRenderer<KingBeamEntity> {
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

    private record Look(ResourceLocation inner, ResourceLocation outer, ResourceLocation[] ends, float[] core, float[] glow) {
    }

    public KingBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    private static Look look(String name, boolean glimmer, float[] core, float[] glow) {
        return new Look(texture(name, "inner", glimmer), texture(name, "outer", glimmer), new ResourceLocation[]{texture(name, "end_1", glimmer), texture(name, "end_2", glimmer)}, core, glow);
    }

    private static ResourceLocation texture(String name, String part, boolean glimmer) {
        return glimmer ? GlimmerEchoRendering.texture("king_" + name + "_beam_" + part) : Antarchy.id("textures/entity/king/" + name + "_beam_" + part + ".png");
    }

    @Override
    public boolean shouldRender(KingBeamEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(KingBeamEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        KingChargePainting.open(entity);
        double time = BossClock.renderTime(partialTick);
        float width = entity.width(time);
        if (width <= 0.01F) {
            return;
        }
        Vec3 at = entity.getPosition(partialTick);
        Vec3 throat = KingRenderer.throat(entity.king(), entity.head(), time);
        Vec3 start = (throat == null ? entity.from(partialTick) : throat).subtract(at);
        Vec3 end = entity.to(partialTick).subtract(at);
        Vec3 axis = end.subtract(start);
        double length = axis.length();
        if (length < 0.05D) {
            return;
        }
        Look look = (entity.glimmer() ? GLIMMER_LOOKS : LOOKS).get(entity.head());
        poseStack.pushPose();
        poseStack.translate(start.x, start.y, start.z);
        poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - (float) Math.atan2(axis.z, axis.x)));
        poseStack.mulPose(Axis.XP.rotation(-Mth.HALF_PI + (float) Math.acos(Mth.clamp(axis.y / length, -1.0D, 1.0D))));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
        Matrix4f pose = poseStack.last().pose();
        float radius = entity.half() * WIDER_THAN_IT_HITS * width;
        float scroll = (float) (time % SCROLL_LOOP_TICKS);
        QueenBeamRenderer.drawTube(buffers.getBuffer(QueenBeamRenderer.swirl(look.inner())), pose, (float) length, CORE_RADIUS * radius, CORE_REPEAT, -scroll * CORE_SCROLL, look.core(), width);
        QueenBeamRenderer.drawTube(buffers.getBuffer(QueenBeamRenderer.swirl(look.outer())), pose, (float) length, radius, GLOW_REPEAT, -scroll * GLOW_SCROLL, look.glow(), width);
        RenderType splash = BeamRenderTypes.beam(look.ends()[(Mth.floor(time) / 2) % 2]);
        QueenBeamRenderer.drawBeamImpact(buffers.getBuffer(splash), pose, (float) length - END_BACK, END_SIZE * Mth.sqrt(entity.half()) * width);
        poseStack.popPose();
        if (entity.head() == KingHead.CROWN) {
            KingLightning thread = new KingLightning(time, Math.min(start.y, end.y));
            thread.zap(start, end, THREAD * width, 2.4D, 0.6D, 0);
            thread.draw(poseStack.last(), buffers, KingLightning.glow(KingHead.CROWN, entity.glimmer()), width);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(KingBeamEntity entity) {
        return LOOKS.get(entity.head()).inner();
    }
}
