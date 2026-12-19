package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.queen.QueenHead;
import com.craisinlord.antarchy.content.entity.queen.QueenOpening;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;

final class QueenOpeningLayer extends GeoRenderLayer<QueenEntity, Void, QueenRenderer.QueenRenderState> {
    private static final Set<String> BODY = Set.of("Torso", "R_tight", "R_leg", "R_foot", "L_tight", "L_leg", "L_foot");
    private static final Identifier MASK = Antarchy.id("textures/entity/queen/queen_mask.png");

    QueenOpeningLayer(GeoRenderer<QueenEntity, Void, QueenRenderer.QueenRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<QueenRenderer.QueenRenderState> pass, SubmitNodeCollector collector) {
        QueenRenderer.QueenRenderState state = pass.renderState();
        if (!pass.willRender() || state.opening == QueenOpening.NONE) {
            return;
        }
        BoneSubmits.bones(pass, collector, QueenBeamRenderer.swirl(MASK), 1, bone -> opens(state.opening, bone), OpeningGlow.gold(state.clockTime));
    }

    private static boolean opens(QueenOpening opening, GeoBone bone) {
        QueenHead head = opening.head();
        return head == null ? BODY.contains(bone.name()) : under(head, bone);
    }

    private static boolean under(QueenHead head, GeoBone bone) {
        for (GeoBone link = bone; link != null; link = link.parent()) {
            if (link.name().equals(head.stumpBone())) {
                return true;
            }
        }
        return false;
    }
}
