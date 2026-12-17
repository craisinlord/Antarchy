package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingOpening;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;

final class KingOpeningLayer extends GeoRenderLayer<KingEntity, Void, KingRenderer.KingRenderState> {
    private static final Set<String> BODY = Set.of("Torso", "R_tight", "R_leg", "R_foot", "L_tight", "L_leg", "L_foot", "Tail", "Tail2", "Tail3", "Tail4");

    KingOpeningLayer(GeoRenderer<KingEntity, Void, KingRenderer.KingRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<KingRenderer.KingRenderState> pass, SubmitNodeCollector collector) {
        KingRenderer.KingRenderState state = pass.renderState();
        if (!pass.willRender() || state.opening == KingOpening.NONE) {
            return;
        }
        BoneSubmits.bones(pass, collector, OpeningGlow.TYPE, 1, bone -> opens(state.opening, bone), OpeningGlow.gold(state.clockTime));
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
        KingHead head = opening.head();
        return head == null ? BODY.contains(bone.name()) : under(head, bone);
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
