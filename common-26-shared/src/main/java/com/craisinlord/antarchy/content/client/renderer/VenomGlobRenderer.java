package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.emperor.VenomGlobEntity;
import com.craisinlord.antarchy.content.entity.emperor.VenomLook;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class VenomGlobRenderer extends EntityRenderer<VenomGlobEntity, VenomGlobRenderer.GlobRenderState> {
    private static final Identifier GLOB = texture("venom_glob");
    private static final Identifier GLIMMER_GLOB = texture("venom_glob_glimmer");
    private static final Identifier LOBE = texture("venom_lobe");
    private static final Identifier GLIMMER_LOBE = texture("venom_lobe_glimmer");
    private static final float SIZE = 0.5F;
    private static final float WOBBLE = 0.08F;
    private static final double WOBBLE_SPEED = 0.9D;
    private static final int LOBES = 4;
    private static final float LOBE_SIZE = 0.17F;
    private static final double LOBE_REACH = 0.42D;
    private static final double LOBE_SPEED = 0.35D;

    public VenomGlobRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public GlobRenderState createRenderState() {
        return new GlobRenderState();
    }

    @Override
    protected boolean affectedByCulling(VenomGlobEntity glob) {
        return false;
    }

    @Override
    public void extractRenderState(VenomGlobEntity glob, GlobRenderState state, float partialTick) {
        super.extractRenderState(glob, state, partialTick);
        state.time = BossClock.renderTime(partialTick);
        Vec3 at = glob.placeAt(state.time);
        state.drawn = at == null ? null : at.subtract(glob.getPosition(partialTick));
        state.glimmer = isGlimmer(glob);
    }

    @Override
    public void submit(GlobRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.drawn == null) {
            return;
        }
        float squash = WOBBLE * (float) Math.sin(state.time * WOBBLE_SPEED);
        sprite(poseStack, collector, camera, state.glimmer ? GLIMMER_GLOB : GLOB, state.drawn, SIZE + squash, SIZE - squash);
        for (int i = 0; i < LOBES; i++) {
            double turn = state.time * LOBE_SPEED + i * Math.PI * 2.0D / LOBES;
            double lift = Math.sin(turn * 2.0D + i) * LOBE_REACH * 0.6D;
            sprite(poseStack, collector, camera, state.glimmer ? GLIMMER_LOBE : LOBE,
                    state.drawn.add(Math.cos(turn) * LOBE_REACH, lift, Math.sin(turn) * LOBE_REACH), LOBE_SIZE, LOBE_SIZE);
        }
    }

    private static void sprite(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, Identifier texture, Vec3 at,
                               float halfWidth, float halfHeight) {
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.last().rotate(camera.orientation);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> {
            corner(buffer, pose, -halfWidth, -halfHeight, 0.0F, 1.0F);
            corner(buffer, pose, halfWidth, -halfHeight, 1.0F, 1.0F);
            corner(buffer, pose, halfWidth, halfHeight, 1.0F, 0.0F);
            corner(buffer, pose, -halfWidth, halfHeight, 0.0F, 0.0F);
        });
        poseStack.popPose();
    }

    private static boolean isGlimmer(VenomGlobEntity glob) {
        return glob.color() == VenomLook.GLIMMER_COLOR;
    }

    private static Identifier texture(String name) {
        return Antarchy.id("textures/particle/vfx/emperor/" + name + ".png");
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0.0F).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    public static final class GlobRenderState extends EntityRenderState {
        private Vec3 drawn;
        private double time;
        private boolean glimmer;
    }
}
