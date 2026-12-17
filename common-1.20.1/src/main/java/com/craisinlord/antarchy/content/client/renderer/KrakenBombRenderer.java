package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.client.model.KrakenPropModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenBomb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class KrakenBombRenderer extends KrakenPropRenderer<KrakenBomb> {
    public KrakenBombRenderer(EntityRendererProvider.Context context) {
        super(context, new KrakenPropModel<>("octopus_bomb", "octopus_bomb", "octopus_bomb"), "octopus_bomb");
        this.addRenderLayer(new HeldGlow(this));
    }

    private static final class HeldGlow extends GeoRenderLayer<KrakenBomb> {
        private static final RenderType GLOW = RenderType.eyes(KrakenGlows.PLAIN);

        private HeldGlow(KrakenBombRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, KrakenBomb animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                           MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick,
                           int packedLight, int packedOverlay) {
            double time = BossClock.renderTime(partialTick);
            if (!animatable.held((long) Math.floor(time))) {
                return;
            }
            int colour = KrakenGlows.gold(time);
            this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, GLOW, bufferSource.getBuffer(GLOW),
                    partialTick, 0xF000F0, OverlayTexture.NO_OVERLAY,
                    FastColor.ARGB32.red(colour) / 255.0F, FastColor.ARGB32.green(colour) / 255.0F, FastColor.ARGB32.blue(colour) / 255.0F, 1.0F);
        }
    }
}
