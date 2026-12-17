package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import com.craisinlord.antarchy.content.entity.hercules.HerculesAction;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.Set;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;

final class HerculesOpeningLayer extends GeoRenderLayer<HerculesBeetleEntity, Void, LivingEntityRenderState> {
    private static final Set<String> HEAD = Set.of("head", "upper_mandibule", "lower_mandibule");
    private static final String BELLY = "torso";
    private static final double PULSE_SPEED = 0.4D;
    private static final int PULSE_STEPS = 4;
    private static final float DIMMEST = 0.28F;
    private static final float PULSE = 0.62F;
    private static final float GOLD_GREEN = 0.72F;
    private static final float GOLD_BLUE = 0.16F;

    HerculesOpeningLayer(HerculesBeetleRenderer renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector collector) {
        HerculesAction.Opening opening = pass.getOrDefaultGeckolibData(HerculesBeetleRenderer.OPENING, HerculesAction.Opening.NONE);
        if (!pass.willRender() || opening == HerculesAction.Opening.NONE) {
            return;
        }
        double tick = pass.getOrDefaultGeckolibData(HerculesBeetleRenderer.ACTION_TICK, 0.0D);
        BoneSubmits.bones(pass, collector, RenderTypes.eyes(this.renderer.getTextureLocation(pass.renderState())), 1, bone -> glows(opening, bone.name()), gold(tick));
    }

    private static boolean glows(HerculesAction.Opening opening, String bone) {
        return opening == HerculesAction.Opening.HEAD ? HEAD.contains(bone) : BELLY.equals(bone);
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
