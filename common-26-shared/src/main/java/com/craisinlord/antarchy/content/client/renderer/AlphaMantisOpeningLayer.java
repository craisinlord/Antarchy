package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;

final class AlphaMantisOpeningLayer extends GeoRenderLayer<AlphaMantisEntity, Void, LivingEntityRenderState> {
    private static final Set<String> BODY = Set.of("body", "torso2", "torso", "abdomen", "neck", "head");
    private static final String CLAW = "left_razor";
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.28F;
    private static final float PULSE = 0.62F;
    private static final float GOLD_GREEN = 0.72F;
    private static final float GOLD_BLUE = 0.16F;

    AlphaMantisOpeningLayer(AlphaMantisRenderer renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector collector) {
        MantisAction.Opening opening = pass.getOrDefaultGeckolibData(AlphaMantisRenderer.OPENING, MantisAction.Opening.NONE);
        if (!pass.willRender() || opening == MantisAction.Opening.NONE) {
            return;
        }
        double tick = pass.getOrDefaultGeckolibData(AlphaMantisRenderer.ACTION_TICK, 0.0D);
        BoneSubmits.bones(pass, collector, RenderTypes.eyes(this.renderer.getTextureLocation(pass.renderState())), 1, bone -> glows(opening, bone.name()), gold(tick));
    }

    private static boolean glows(MantisAction.Opening opening, String bone) {
        return opening == MantisAction.Opening.CLAW ? CLAW.equals(bone) : BODY.contains(bone);
    }

    private static int gold(double tick) {
        double beat = Math.floor((0.5D + 0.5D * Math.sin(tick * PULSE_SPEED)) * PULSE_STEPS) / PULSE_STEPS;
        float strength = DIMMEST + PULSE * (float) beat;
        return ARGB.color(255, channel(strength), channel(strength * GOLD_GREEN), channel(strength * GOLD_BLUE));
    }

    private static int channel(float value) {
        return Math.clamp((int) (value * 255.0F), 0, 255);
    }
}
