package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.MolewormModel;
import com.craisinlord.antarchy.content.entity.MolewormEntity;
import com.craisinlord.antarchy.content.entity.mole.MoleClods;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MolewormRenderer extends GeoEntityRenderer<MolewormEntity, LivingEntityRenderState> {
    private static final DataTicket<Look> LOOK = DataTicket.create("antarchy_moleworm_look", Look.class);
    private static final BlockDisplayContext LYING_LOOSE = BlockDisplayContext.create();
    private static final double CULLING_MARGIN = 4.0D;
    private static final float BODY_MIDDLE = 0.15F;

    private final BlockModelResolver blocks;

    public MolewormRenderer(EntityRendererProvider.Context context) {
        super(context, new MolewormModel());
        this.shadowRadius = 0.25F;
        this.blocks = context.getBlockModelResolver();
    }

    @Override
    public void addRenderData(MolewormEntity moleworm, Void relatedObject, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(moleworm, relatedObject, state, partialTick);
        state.addGeckolibData(LOOK, new Look(moleworm.moves().isUnder(), moleworm.moves().tumble(partialTick), this.lumps(moleworm, partialTick)));
    }

    private List<Lump> lumps(MolewormEntity moleworm, float partialTick) {
        Vec3 here = moleworm.getPosition(partialTick);
        Map<BlockState, BlockModelRenderState> models = new HashMap<>();
        List<Lump> lumps = new ArrayList<>();
        for (MoleClods.Clod clod : moleworm.moves().clods().all()) {
            BlockModelRenderState model = models.computeIfAbsent(clod.state, shown -> {
                BlockModelRenderState made = new BlockModelRenderState();
                this.blocks.update(made, shown, LYING_LOOSE);
                return made;
            });
            lumps.add(new Lump(clod.at.subtract(here).add(0.0D, clod.lift(partialTick), 0.0D), clod.yaw, clod.tilt, clod.size, light(moleworm.level(), clod.at), model));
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
        if (!look.under) {
            super.submit(state, pose, collector, camera);
        }
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> pass, PoseStack pose, float nativeScale) {
        float tumble = pass.getOrDefaultGeckolibData(LOOK, Look.PLAIN).tumble;
        if (tumble != 0.0F) {
            float facing = pass.renderState().bodyRot;
            pose.translate(0.0F, BODY_MIDDLE, 0.0F);
            pose.last().rotate(Axis.YP.rotationDegrees(-facing));
            pose.last().rotate(Axis.XP.rotationDegrees(tumble));
            pose.last().rotate(Axis.YP.rotationDegrees(facing));
            pose.translate(0.0F, -BODY_MIDDLE, 0.0F);
        }
        super.applyRotations(pass, pose, nativeScale);
    }

    @Override
    protected float getShadowRadius(LivingEntityRenderState state) {
        return state.getOrDefaultGeckolibData(LOOK, Look.PLAIN).under ? 0.0F : super.getShadowRadius(state);
    }

    protected AABB getBoundingBoxForCulling(MolewormEntity moleworm) {
        return moleworm.getBoundingBox().inflate(CULLING_MARGIN);
    }

    protected AABB getBoundingBoxForCulling(MolewormEntity moleworm, float partialTick) {
        return moleworm.getBoundingBox().inflate(CULLING_MARGIN);
    }

    private record Look(boolean under, float tumble, List<Lump> lumps) {
        private static final Look PLAIN = new Look(false, 0.0F, List.of());
    }

    private record Lump(Vec3 at, float yaw, float tilt, float size, int light, BlockModelRenderState model) {
    }
}
