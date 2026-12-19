package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.RollyPollyModel;
import com.craisinlord.antarchy.content.entity.RollyPollyEntity;
import com.craisinlord.antarchy.content.entity.rolly.RollySpin;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class RollyPollyRenderer extends GeoEntityRenderer<RollyPollyEntity, LivingEntityRenderState> {
    private static final DataTicket<Boolean> WALKS = DataTicket.create("antarchy_rolly_polly_walks", Boolean.class);
    private static final DataTicket<Boolean> CURLED = DataTicket.create("antarchy_rolly_polly_curled", Boolean.class);
    private static final DataTicket<Float> TURN = DataTicket.create("antarchy_rolly_polly_turn", Float.class);
    private static final DataTicket<Float> SWAY = DataTicket.create("antarchy_rolly_polly_sway", Float.class);
    private static final DataTicket<Float> HEIGHT = DataTicket.create("antarchy_rolly_polly_height", Float.class);

    public RollyPollyRenderer(EntityRendererProvider.Context context) {
        super(context, new RollyPollyModel());
        this.shadowRadius = 0.5F;
    }

    @Override
    public void addRenderData(RollyPollyEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        RollySpin spin = animatable.roll().spin();
        GeoRenderState state = (GeoRenderState) renderState;
        state.addGeckolibData(WALKS, spin.hidesShell());
        state.addGeckolibData(CURLED, spin.shows());
        state.addGeckolibData(TURN, spin.turn(partialTick));
        state.addGeckolibData(SWAY, spin.sway(partialTick));
        state.addGeckolibData(HEIGHT, spin.height(partialTick));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        if (pass.getOrDefaultGeckolibData(WALKS, false)) {
            snapshots.get(RollySpin.BONE).ifPresent(shell -> shell.setScale(0.0F, 0.0F, 0.0F));
            return;
        }
        if (!pass.getOrDefaultGeckolibData(CURLED, false)) {
            return;
        }
        snapshots.get(RollySpin.BONE).ifPresent(shell -> {
            shell.setRotation(pass.getOrDefaultGeckolibData(TURN, 0.0F), 0.0F, 0.0F);
            shell.setTranslation(pass.getOrDefaultGeckolibData(SWAY, 0.0F), pass.getOrDefaultGeckolibData(HEIGHT, 0.0F), 0.0F);
        });
    }
}
