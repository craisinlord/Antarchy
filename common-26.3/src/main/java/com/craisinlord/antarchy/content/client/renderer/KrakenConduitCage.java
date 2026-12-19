package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

final class KrakenConduitCage {
    private KrakenConduitCage() {
    }

    static void submit(SubmitNodeCollector collector, ModelPart cage, PoseStack poseStack, RenderType type, int light, int overlay,
                       TextureAtlasSprite sprite, int cracks) {
        collector.submitModelPart(cage, poseStack, type, light, overlay, sprite);
        if (cracks >= 0) {
            collector.order(1).submitCrumblingOverlay(cage, poseStack, type, light, overlay, -1,
                    new ModelFeatureRenderer.CrumblingOverlay(cracks, poseStack.last().copy()));
        }
    }
}
