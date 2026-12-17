package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.KrakenPropModel;
import com.craisinlord.antarchy.content.entity.kraken.KrakenLimb;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class KrakenLimbRenderer extends KrakenPropRenderer<KrakenLimb> {
    public KrakenLimbRenderer(EntityRendererProvider.Context context) {
        super(context, new KrakenPropModel<>("tentacle", "tentacle", "tenctacle"), null);
        this.withScale(KrakenLimb.RISEN_SCALE);
    }
}
