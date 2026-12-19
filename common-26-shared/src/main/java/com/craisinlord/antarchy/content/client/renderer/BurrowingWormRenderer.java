package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.entity.worm.WormAct;
import com.craisinlord.antarchy.content.entity.worm.WormClods;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BurrowingWormRenderer extends WormRenderer {
    private static final DataTicket<Look> LOOK = DataTicket.create("antarchy_worm_look", Look.class);
    private static final BlockDisplayContext LYING_LOOSE = BlockDisplayContext.create();

    private final BlockModelResolver blocks;

    public BurrowingWormRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockModelResolver();
    }

    @Override
    public void addRenderData(WormEntity worm, Void relatedObject, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(worm, relatedObject, state, partialTick);
        WormAct act = worm.act();
        state.addGeckolibData(LOOK, new Look(act == WormAct.BURIED, act.isAbove(), act.isAbove() || !worm.isLarge() && act != WormAct.POP,
                worm.crawl().lift(partialTick), worm.crawl().pitch(partialTick), worm.crawl().bend(partialTick) * Mth.DEG_TO_RAD,
                this.clods(worm, partialTick)));
    }

    private List<Lump> clods(WormEntity worm, float partialTick) {
        Vec3 here = worm.getPosition(partialTick);
        Map<BlockState, BlockModelRenderState> models = new HashMap<>();
        List<Lump> lumps = new ArrayList<>();
        for (WormClods.Clod clod : worm.clods().all()) {
            BlockModelRenderState model = models.computeIfAbsent(clod.state, shown -> {
                BlockModelRenderState made = new BlockModelRenderState();
                this.blocks.update(made, shown, LYING_LOOSE);
                return made;
            });
            lumps.add(new Lump(clod.at.subtract(here).add(0.0D, clod.lift(partialTick), 0.0D), clod.yaw, clod.tilt, clod.size,
                    light(worm.level(), clod.at), model));
        }
        return lumps;
    }

    private static int light(Level level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 0.3D, at.z);
        return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
    }

    @Override
    public void submit(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Look look = state.getOrDefaultGeckolibData(LOOK, Look.PLAIN);
        for (Lump lump : look.lumps) {
            pose.pushPose();
            pose.translate(lump.at.x, lump.at.y, lump.at.z);
            pose.last().rotate(Axis.YP.rotationDegrees(lump.yaw));
            pose.last().rotate(Axis.XP.rotationDegrees(lump.tilt));
            pose.scale(lump.size, lump.size, lump.size);
            pose.translate(-0.5F, 0.0F, -0.5F);
            lump.model.submit(pose, collector, lump.light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
        if (!look.hidden) {
            super.submit(state, pose, collector, camera);
        }
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> pass, PoseStack pose, float nativeScale) {
        Look look = pass.getOrDefaultGeckolibData(LOOK, Look.PLAIN);
        float facing = pass.renderState().bodyRot;
        pose.translate(0.0F, look.lift, 0.0F);
        pose.last().rotate(Axis.YP.rotationDegrees(-facing));
        pose.last().rotate(Axis.XP.rotationDegrees(-look.pitch));
        pose.last().rotate(Axis.YP.rotationDegrees(facing));
        super.applyRotations(pass, pose, nativeScale);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        float bend = pass.getOrDefaultGeckolibData(LOOK, Look.PLAIN).bend;
        if (bend != 0.0F) {
            snapshots.ifPresent("head", head -> head.setRotZ(head.getRotZ() - bend));
            snapshots.ifPresent("tail", tail -> tail.setRotZ(tail.getRotZ() + bend));
        }
    }

    @Override
    protected float getShadowRadius(LivingEntityRenderState state) {
        return state.getOrDefaultGeckolibData(LOOK, Look.PLAIN).above ? super.getShadowRadius(state) : 0.0F;
    }

    protected AABB getBoundingBoxForCulling(WormEntity worm) {
        return drawnBox(worm);
    }

    protected AABB getBoundingBoxForCulling(WormEntity worm, float partialTick) {
        return drawnBox(worm);
    }

    private static AABB drawnBox(WormEntity worm) {
        return worm.getBoundingBox().inflate(worm.isLarge() ? 11.0D : 1.0D);
    }

    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return state.getOrDefaultGeckolibData(LOOK, Look.PLAIN).tips ? super.getDeathMaxRotation(state) : 0.0F;
    }

    private record Look(boolean hidden, boolean above, boolean tips, float lift, float pitch, float bend, List<Lump> lumps) {
        private static final Look PLAIN = new Look(false, true, true, 0.0F, 0.0F, 0.0F, List.of());
    }

    private record Lump(Vec3 at, float yaw, float tilt, float size, int light, BlockModelRenderState model) {
    }
}
