package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;

final class KrakenGlowBatch {
    private static final RenderType GLOW = RenderType.eyes(KrakenGlows.PLAIN);
    private static final int FULL_BRIGHT = 0xF000F0;

    private final List<Lit> lit = new ArrayList<>();
    private int count;
    private int colour;
    private boolean open;

    void begin(int colour) {
        this.count = 0;
        this.colour = colour;
        this.open = true;
    }

    void skip() {
        this.count = 0;
        this.open = false;
    }

    boolean open() {
        return this.open;
    }

    void note(PoseStack poseStack, GeoBone bone) {
        if (!this.open) {
            return;
        }
        if (this.count == this.lit.size()) {
            this.lit.add(new Lit());
        }
        Lit entry = this.lit.get(this.count++);
        PoseStack.Pose pose = poseStack.last();
        entry.pose.set(pose.pose());
        entry.normal.set(pose.normal());
        entry.bone = bone;
    }

    <T extends GeoAnimatable> void draw(GeoRenderer<T> renderer, PoseStack poseStack, MultiBufferSource bufferSource) {
        if (!this.open || this.count == 0) {
            this.skip();
            return;
        }
        VertexConsumer buffer = bufferSource.getBuffer(GLOW);
        for (int i = 0; i < this.count; i++) {
            Lit entry = this.lit.get(i);
            poseStack.pushPose();
            poseStack.last().pose().set(entry.pose);
            poseStack.last().normal().set(entry.normal);
            renderer.renderCubesOfBone(poseStack, entry.bone, buffer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.red(this.colour) / 255.0F, FastColor.ARGB32.green(this.colour) / 255.0F, FastColor.ARGB32.blue(this.colour) / 255.0F, 1.0F);
            poseStack.popPose();
            entry.bone = null;
        }
        this.skip();
    }

    private static final class Lit {
        private final Matrix4f pose = new Matrix4f();
        private final Matrix3f normal = new Matrix3f();
        private GeoBone bone;
    }
}
