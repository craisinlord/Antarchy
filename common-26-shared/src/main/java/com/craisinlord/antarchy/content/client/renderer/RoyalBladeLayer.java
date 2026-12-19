package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordItem;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

public final class RoyalBladeLayer extends GeoRenderLayer<RoyalGuardianSwordItem, GeoItemRenderer.RenderData, GeoRenderState> {
    private static final DataTicket<RoyalGuardianSwordItem.Mode> MODE = DataTicket.create("antarchy_royal_blade_mode", RoyalGuardianSwordItem.Mode.class);
    private static final DataTicket<Double> TIME = DataTicket.create("antarchy_royal_blade_time", Double.class);
    private static final DataTicket<Double> POWER = DataTicket.create("antarchy_royal_blade_power", Double.class);
    private static final String BLADE = "blade";
    private static final double BOTTOM = -0.3D;
    private static final double TOP = 1.75D;
    private static final double SMALLER = 0.2D;
    private static final double FLARE_TICKS = 12.0D;
    private static final double RESTING = 0.3D;
    private static final double NO_FLOOR = -1000.0D;
    private static final double GLOW = 0.45D;
    private static final double GLOW_PULSE = 0.1D;
    private static final double GLOW_SPEED = 0.2D;
    private static final int FLAMES = 6;
    private static final double FLAME_WIDTH = 0.15D;
    private static final double FLAME_HEIGHT = 0.34D;
    private static final double FLAME_FLICKER = 0.08D;
    private static final double FLICKER_SPEED = 0.5D;
    private static final double FLICKER_OFFSET = 1.7D;
    private static final double SWAY = 0.03D;
    private static final double SWAY_SPEED = 0.35D;
    private static final double SWAY_OFFSET = 2.1D;
    private static final int SPIKES = 7;
    private static final double SPIKE_WIDTH = 0.06D;
    private static final double SPIKE_HEIGHT = 0.07D;
    private static final double SPIKE_HEIGHT_EXTRA = 0.03D;
    private static final float SPIKE_LEAN = 48.0F;

    public RoyalBladeLayer(GeoItemRenderer<RoyalGuardianSwordItem> sword) {
        super(sword);
    }

    @Override
    public void addRenderData(RoyalGuardianSwordItem item, GeoItemRenderer.RenderData data, GeoRenderState state, float partialTick) {
        boolean shown = data != null && Minecraft.getInstance().level != null;
        state.addGeckolibData(MODE, shown ? RoyalGuardianSwordItem.getMode(data.itemStack()) : RoyalGuardianSwordItem.Mode.NONE);
        if (shown) {
            double time = BossClock.renderTime(partialTick);
            state.addGeckolibData(TIME, time);
            state.addGeckolibData(POWER, power(time - RoyalGuardianSwordItem.dischargeReadyAt(data.itemStack())));
        }
    }

    @Override
    public void submitRenderTask(RenderPassInfo<GeoRenderState> pass, SubmitNodeCollector collector) {
        RoyalGuardianSwordItem.Mode mode = pass.getOrDefaultGeckolibData(MODE, RoyalGuardianSwordItem.Mode.NONE);
        if (!pass.willRender() || mode == RoyalGuardianSwordItem.Mode.NONE) {
            return;
        }
        double time = pass.getOrDefaultGeckolibData(TIME, 0.0D);
        double power = pass.getOrDefaultGeckolibData(POWER, RESTING);
        KingHead head = switch (mode) {
            case FIRE -> KingHead.FIRE;
            case FROST -> KingHead.ICE;
            default -> KingHead.CROWN;
        };
        double strength = power * (GLOW + GLOW_PULSE * Math.sin(time * GLOW_SPEED));
        BoneSubmits.bones(pass, collector, RenderTypes.energySwirl(this.getTextureResource(pass.renderState()), 0.0F, 0.0F), 1,
                bone -> BLADE.equals(bone.name()), tint(KingLightning.glow(head, false), strength));
        PoseStack poseStack = pass.poseStack();
        switch (mode) {
            case FIRE -> flames(poseStack, collector, time, power);
            case FROST -> spikes(poseStack, collector, pass.packedLight(), power);
            default -> lightning(poseStack, collector, time, power);
        }
    }

    private static double power(double sinceReady) {
        return sinceReady < 0.0D ? RESTING : 1.0D + 0.7D * Math.max(0.0D, 1.0D - sinceReady / FLARE_TICKS);
    }

    private static int tint(float[] colour, double strength) {
        return ARGB.color(255, channel(colour[0] * strength), channel(colour[1] * strength), channel(colour[2] * strength));
    }

    private static int channel(double value) {
        return Math.clamp((int) (value * 255.0D), 0, 255);
    }

    private static void lightning(PoseStack poseStack, SubmitNodeCollector collector, double time, double power) {
        poseStack.pushPose();
        poseStack.scale((float) SMALLER, (float) SMALLER, (float) SMALLER);
        KingLightning lightning = new KingLightning(time, NO_FLOOR);
        double bottom = BOTTOM / SMALLER;
        double top = TOP / SMALLER;
        if (power >= 1.0D || lightning.flickers(1, 0.35D)) {
            lightning.zap(new Vec3(-0.3D, bottom, 0.0D), new Vec3(0.2D, top, 0.0D), 0.11D * power, 0.7D, 0.9D, 0);
        }
        if (power >= 1.0D && lightning.flickers(2, 0.7D)) {
            lightning.zap(new Vec3(0.4D, bottom, 0.1D), new Vec3(-0.1D, top, -0.1D), 0.07D * power, 0.9D, 0.6D, 9);
        }
        lightning.submit(poseStack, collector, KingLightning.glow(KingHead.CROWN, false), (float) Math.min(1.0D, power));
        poseStack.popPose();
    }

    private static void flames(PoseStack poseStack, SubmitNodeCollector collector, double time, double power) {
        RoyalSheets sheets = new RoyalSheets(LightCoordsUtil.FULL_BRIGHT);
        for (int i = 0; i < FLAMES; i++) {
            double up = BOTTOM + (TOP - BOTTOM) * i / FLAMES;
            double sway = Math.sin(time * SWAY_SPEED + i * SWAY_OFFSET) * SWAY;
            double tall = (FLAME_HEIGHT + FLAME_FLICKER * Math.sin(time * FLICKER_SPEED + i * FLICKER_OFFSET)) * power;
            sheets.flame(i & 1, sway, up, 0.0D, FLAME_WIDTH * Math.min(1.0D, power + 0.2D), tall);
        }
        sheets.submit(poseStack, collector);
    }

    private static void spikes(PoseStack poseStack, SubmitNodeCollector collector, int light, double power) {
        double size = Math.min(1.3D, power);
        for (int i = 0; i < SPIKES; i++) {
            int side = (i & 1) == 0 ? 1 : -1;
            poseStack.pushPose();
            poseStack.translate(side * 0.1D, BOTTOM + 0.1D + (TOP - BOTTOM - 0.3D) * i / SPIKES, 0.0D);
            poseStack.last().rotate(Axis.ZP.rotationDegrees(side * -SPIKE_LEAN));
            double tall = SPIKE_HEIGHT + SPIKE_HEIGHT_EXTRA * KingLightning.random(i);
            KingSpikes spike = new KingSpikes(light);
            spike.put(0.0D, 0.0D, 0.0D, SPIKE_WIDTH * size, tall * size);
            spike.submit(poseStack, collector);
            poseStack.popPose();
        }
    }
}
