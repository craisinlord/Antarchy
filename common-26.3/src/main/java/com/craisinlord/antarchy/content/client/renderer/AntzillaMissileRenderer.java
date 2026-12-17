package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.AntzillaMissileModel;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaMissileEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class AntzillaMissileRenderer extends GeoEntityRenderer<AntzillaMissileEntity, AntzillaMissileRenderer.MissileRenderState> {
    private static final float GLOW_LOW = -1.8F;
    private static final float GLOW_SMALL = 3.0F;
    private static final float GLOW_GROWS = 6.0F;
    private static final int GLOW_CORE = 0xC8F06A;
    private static final int GLOW_OUTER = 0x7ED23A;
    private static final Identifier[] ROCKS = {rock(1), rock(2), rock(3)};
    private static final float ROCK_SIZE = 1.9F;
    private static final float ROCK_SPIN = 9.0F;
    private static final double ROCK_CULL_MARGIN = 7.5D;

    public AntzillaMissileRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaMissileModel());
        this.withRenderLayer(new EmissiveLayer(this));
    }

    private static Identifier rock(int which) {
        return Antarchy.id("textures/particle/vfx/antzilla_death/rock_" + which + ".png");
    }

    @Override
    public MissileRenderState createRenderState(AntzillaMissileEntity entity, Void relatedObject) {
        return new MissileRenderState();
    }

    @Override
    protected AABB getBoundingBoxForCulling(AntzillaMissileEntity entity, float partialTick) {
        AABB box = super.getBoundingBoxForCulling(entity, partialTick);
        return entity.kind().rock() ? box.inflate(ROCK_CULL_MARGIN) : box;
    }

    @Override
    public void extractRenderState(AntzillaMissileEntity entity, MissileRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.kind = entity.kind();
        state.waiting = entity.waiting();
        state.hanging = entity.hanging(partialTick);
        state.tick = entity.tickCount + partialTick;
        state.entityId = entity.getId();
    }

    @Override
    public RenderType getRenderType(MissileRenderState state, Identifier texture) {
        return RenderTypes.entityCutout(texture);
    }

    @Override
    public void submit(MissileRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.kind == null || !state.kind.rock()) {
            super.submit(state, poseStack, collector, camera);
        } else {
            submitRock(state, poseStack, collector, camera);
        }
        if (state.hanging >= 0.0F && state.kind != null && state.kind.rock()) {
            float flicker = 0.85F + 0.15F * Mth.sin(state.tick * 1.7F);
            glow(collector, poseStack, GLOW_LOW, (GLOW_SMALL + state.hanging * GLOW_GROWS) * 1.6F,
                    state.hanging * 0.55F * flicker, GLOW_OUTER);
            glow(collector, poseStack, GLOW_LOW, GLOW_SMALL + state.hanging * GLOW_GROWS,
                    (0.35F + state.hanging * 0.65F) * flicker, GLOW_CORE);
        }
    }

    private static void submitRock(MissileRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0D, AntzillaMissileEntity.ROCK_UP, 0.0D);
        poseStack.rotate(camera.orientation);
        float turn = state.entityId * 47.0F;
        if (!state.waiting) {
            turn += state.tick * ROCK_SPIN;
        }
        poseStack.rotate(Axis.ZP.rotationDegrees(turn % 360.0F));
        Identifier texture = ROCKS[Math.floorMod(state.entityId, ROCKS.length)];
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, consumer) -> {
            corner(consumer, pose, -ROCK_SIZE, -ROCK_SIZE, 0.0F, 1.0F);
            corner(consumer, pose, ROCK_SIZE, -ROCK_SIZE, 1.0F, 1.0F);
            corner(consumer, pose, ROCK_SIZE, ROCK_SIZE, 1.0F, 0.0F);
            corner(consumer, pose, -ROCK_SIZE, ROCK_SIZE, 0.0F, 0.0F);
        });
        poseStack.popPose();
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static void glow(SubmitNodeCollector collector, PoseStack poseStack, float y, float size, float strength, int rgb) {
        int color = ARGB.color(Math.clamp((int) (strength * 255.0F), 0, 255), rgb);
        float half = size * 0.5F;
        collector.submitCustomGeometry(poseStack, AntzillaRenderTypes.blast(AntzillaStormCloud.GLOW), (pose, consumer) -> {
            consumer.addVertex(pose, -half, y, -half).setColor(color).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, -1.0F, 0.0F);
            consumer.addVertex(pose, half, y, -half).setColor(color).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, -1.0F, 0.0F);
            consumer.addVertex(pose, half, y, half).setColor(color).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, -1.0F, 0.0F);
            consumer.addVertex(pose, -half, y, half).setColor(color).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, -1.0F, 0.0F);
        });
    }

    private static final class EmissiveLayer extends GeoRenderLayer<AntzillaMissileEntity, Void, MissileRenderState> {
        private EmissiveLayer(GeoRenderer<AntzillaMissileEntity, Void, MissileRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<MissileRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            AntzillaMissileEntity.Kind kind = pass.renderState().kind;
            if (kind == null || kind.rock()) {
                return;
            }
            RenderType type = RenderTypes.eyes(AntzillaMissileModel.texture(kind, "_emissive"));
            PoseStack poseStack = pass.poseStack();
            collector.order(1).submitCustomGeometry(poseStack, type, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                pass.renderPosed(() -> pass.model().render(pass, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY, -1));
                poseStack.popPose();
            });
        }
    }

    public static final class MissileRenderState extends EntityRenderState {
        private AntzillaMissileEntity.Kind kind;
        private boolean waiting;
        private float hanging;
        private float tick;
        private int entityId;
    }
}
