package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.effect.LumenSoakedHooks;
import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

public final class LumenSoakedLivingLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    public static final Identifier SPOTS_TEXTURE = Antarchy.id("textures/entity/lumen_spots.png");
    private static final DataTicket<Boolean> SOAKED = DataTicket.create("antarchy_living_lumen_soaked", Boolean.class);

    public LumenSoakedLivingLayer(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    public static <S extends LivingEntityRenderState> void extract(LivingEntity entity, S state) {
        state.getDataMap().remove(SOAKED);
        if (!entity.isInvisible() && LumenSoakedHooks.isSoaked(entity)) {
            state.addGeckolibData(SOAKED, true);
        }
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state,
                       float yRot, float xRot) {
        if (!state.getOrDefaultGeckolibData(SOAKED, false)) {
            return;
        }
        submitNodeCollector.order(1).submitModel(this.getParentModel(), state, poseStack,
                RenderTypes.entityTranslucentEmissive(SPOTS_TEXTURE), 0xF000F0,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F), 0xFFFFFFFF, null, state.outlineColor, null);
    }
}
