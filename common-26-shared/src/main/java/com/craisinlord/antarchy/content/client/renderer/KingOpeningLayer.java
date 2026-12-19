package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;

final class KingOpeningLayer extends GeoRenderLayer<KingEntity, Void, KingRenderer.KingRenderState> {
    private static final Identifier MASK = Antarchy.id("textures/entity/king/king_mask.png");

    KingOpeningLayer(GeoRenderer<KingEntity, Void, KingRenderer.KingRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<KingRenderer.KingRenderState> pass, SubmitNodeCollector collector) {
        KingRenderer.KingRenderState state = pass.renderState();
        if (!pass.willRender() || state.opening == KingOpening.NONE) {
            return;
        }
        BoneSubmits.bones(pass, collector, QueenBeamRenderer.swirl(MASK), 1, bone -> opens(state.opening, bone), OpeningGlow.gold(state.clockTime));
    }

    private static boolean opens(KingOpening opening, GeoBone bone) {
        if (opening == KingOpening.ALL) {
            for (KingHead head : KingHead.values()) {
                if (under(head, bone)) {
                    return true;
                }
            }
            return false;
        }
        return opening.head() != null && under(opening.head(), bone);
    }

    private static boolean under(KingHead head, GeoBone bone) {
        for (GeoBone link = bone; link != null; link = link.parent()) {
            if (link.name().equals(head.stumpBone())) {
                return true;
            }
        }
        return false;
    }
}
