package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.SkulkingFrightModel;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import com.craisinlord.antarchy.content.entity.cavaryn.BugLegs;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SkulkingFrightRenderer extends GeoEntityRenderer<SkulkingFrightEntity, LivingEntityRenderState> {
    private final CavarynBugRig rig = new CavarynBugRig(BugLegs.SIX);

    public SkulkingFrightRenderer(EntityRendererProvider.Context context) {
        super(context, new SkulkingFrightModel());
        this.shadowRadius = 0.5F;
        this.withScale(0.85F);
    }

    @Override
    public void addRenderData(SkulkingFrightEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        this.rig.extract(animatable, renderState, partialTick);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        this.rig.pose(pass, snapshots);
    }
}
