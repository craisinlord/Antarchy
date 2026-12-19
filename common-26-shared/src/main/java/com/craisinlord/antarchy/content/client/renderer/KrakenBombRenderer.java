package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.kraken.KrakenBomb;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class KrakenBombRenderer extends KrakenPropRenderer<KrakenBomb> {
    private static final DataTicket<Integer> HELD_GLOW = DataTicket.create("antarchy_kraken_bomb_held_glow", Integer.class);
    private static final int NOT_HELD = 0;

    public KrakenBombRenderer(EntityRendererProvider.Context context) {
        super(context, "octopus_bomb", "octopus_bomb", "octopus_bomb", "octopus_bomb");
        this.withRenderLayer(new HeldGlow(this));
    }

    @Override
    public void addRenderData(KrakenBomb entity, Void relatedObject, EntityRenderState state, float partialTick) {
        super.addRenderData(entity, relatedObject, state, partialTick);
        double time = BossClock.renderTime(partialTick);
        state.addGeckolibData(HELD_GLOW, entity.held((long) Math.floor(time)) ? KrakenGlows.gold(time) : NOT_HELD);
    }

    private static final class HeldGlow extends GeoRenderLayer<KrakenBomb, Void, EntityRenderState> {
        private static final RenderType GLOW = RenderTypes.energySwirl(KrakenGlows.PLAIN, 0.0F, 0.0F);

        private HeldGlow(KrakenBombRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<EntityRenderState> pass, SubmitNodeCollector collector) {
            int colour = pass.getOrDefaultGeckolibData(HELD_GLOW, NOT_HELD);
            if (pass.willRender() && colour != NOT_HELD) {
                BoneSubmits.model(pass, collector, GLOW, 1, 0xF000F0, OverlayTexture.NO_OVERLAY, colour);
            }
        }
    }
}
