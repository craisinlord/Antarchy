package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.AntzillaCarcassModel;
import com.craisinlord.antarchy.content.client.model.AntzillaModel;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaCarcassEntity;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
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
import net.minecraft.util.Mth;

public class AntzillaCarcassRenderer extends GeoEntityRenderer<AntzillaCarcassEntity, EntityRenderState> {
    private static final DataTicket<Float> BLAST_AGE = DataTicket.create("antarchy_antzilla_carcass_blast_age", Float.class);
    private static final Identifier SHELL = Antarchy.id("textures/entity/antzilla/blast_shell.png");
    private static final int[][] SHELL_COLOURS = {{0x9A, 0xD1, 0x3A}, {0xE8, 0xF2, 0x7A}, {0xFF, 0xFF, 0xFF}};
    private static final float SWELL_TICKS = 14.0F;
    private static final int SEGMENTS = 28;
    private static final int RINGS = 14;
    private static final float WRAP_U = 10.0F;
    private static final float WRAP_V = 5.0F;

    public AntzillaCarcassRenderer(EntityRendererProvider.Context context) {
        super(context, new AntzillaCarcassModel());
        this.shadowRadius = 3.5F;
        this.withRenderLayer(new EmissiveLayer(this));
    }

    @Override
    public void addRenderData(AntzillaCarcassEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(BLAST_AGE, animatable.sinceBlast(partialTick));
    }

    @Override
    protected boolean affectedByCulling(AntzillaCarcassEntity carcass) {
        return false;
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        for (String spike : AntzillaModel.SPIKES) {
            snapshots.ifPresent(spike + "_stump", bone -> bone.skipRender(true));
        }
        int mined = pass.renderState().getOrDefaultGeckolibData(AntzillaCarcassModel.MINED, 0);
        for (AntzillaCarcassEntity.Piece piece : AntzillaCarcassEntity.Piece.values()) {
            boolean gone = (mined & 1 << piece.ordinal()) != 0;
            for (String name : piece.bones()) {
                snapshots.ifPresent(name, bone -> bone.skipRender(gone).skipChildrenRender(gone && piece.takesAttachedBones()));
            }
        }
    }

    @Override
    public RenderType getRenderType(EntityRenderState renderState, Identifier texture) {
        return RenderTypes.entityCutout(texture);
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        float since = state.getOrDefaultGeckolibData(BLAST_AGE, -1.0F);
        if (since < 0.0F || since >= AntzillaCarcassEntity.BLAST_TICKS) {
            return;
        }
        float swell = smooth(since / SWELL_TICKS);
        float fade = 1.0F - since / AntzillaCarcassEntity.BLAST_TICKS;
        PoseStack shellPose = new PoseStack();
        shellPose.last().set(poseStack.last());
        collector.submitCustomGeometry(shellPose, AntzillaRenderTypes.blast(SHELL), (pose, buffer) -> {
            PoseStack base = new PoseStack();
            base.last().set(pose);
            for (int i = 0; i < SHELL_COLOURS.length; i++) {
                float radius = Math.max(0.1F, (AntzillaCarcassEntity.BLAST_REACH - i * 7.0F) * swell);
                float alpha = (0.35F + i * 0.22F) * fade;
                sphere(base, buffer, radius, SHELL_COLOURS[i], alpha, i + (float) Math.floor(since / 2.0F) * 0.1F);
            }
        });
    }

    private static float smooth(float t) {
        float x = Math.clamp(t, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static void sphere(PoseStack stack, VertexConsumer buffer, float radius, int[] colour, float alpha, float rotation) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotation(rotation));
        PoseStack.Pose rotated = stack.last();
        int a = Math.clamp((int) (alpha * 255.0F), 0, 255);
        for (int ring = 0; ring < RINGS; ring++) {
            float v0 = ring / (float) RINGS;
            float v1 = (ring + 1) / (float) RINGS;
            for (int seg = 0; seg < SEGMENTS; seg++) {
                float u0 = seg / (float) SEGMENTS;
                float u1 = (seg + 1) / (float) SEGMENTS;
                corner(rotated, buffer, radius, u0, v0, colour, a);
                corner(rotated, buffer, radius, u0, v1, colour, a);
                corner(rotated, buffer, radius, u1, v1, colour, a);
                corner(rotated, buffer, radius, u1, v0, colour, a);
            }
        }
        stack.popPose();
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float radius, float u, float v, int[] colour, int alpha) {
        float around = u * Mth.TWO_PI;
        float down = v * Mth.PI;
        float x = Mth.sin(down) * Mth.cos(around);
        float y = Mth.cos(down);
        float z = Mth.sin(down) * Mth.sin(around);
        buffer.addVertex(pose, x * radius, y * radius, z * radius)
                .setColor(colour[0], colour[1], colour[2], alpha)
                .setUv(u * WRAP_U, v * WRAP_V)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, x, y, z);
    }

    private static final class EmissiveLayer extends GeoRenderLayer<AntzillaCarcassEntity, Void, EntityRenderState> {
        private EmissiveLayer(GeoRenderer<AntzillaCarcassEntity, Void, EntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector collector) {
            if (!pass.willRender()) {
                return;
            }
            RenderType type = QueenBeamRenderer.swirl(AntzillaCarcassModel.EMISSIVE);
            PoseStack poseStack = pass.poseStack();
            collector.order(1).submitCustomGeometry(poseStack, type, (pose, buffer) -> {
                poseStack.pushPose();
                poseStack.last().set(pose);
                pass.renderPosed(() -> pass.model().render(pass, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY, -1));
                poseStack.popPose();
            });
        }
    }
}
