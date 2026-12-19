package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.client.model.KingBannerModel;
import com.craisinlord.antarchy.content.entity.king.KingBannerEntity;
import com.craisinlord.antarchy.content.entity.king.KingDecree;
import com.craisinlord.anthology.boss.BossClock;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class KingBannerRenderer extends GeoEntityRenderer<KingBannerEntity, KingBannerRenderer.BannerRenderState> {
    private static final Identifier[] CLOTHS = Arrays.stream(KingDecree.values())
            .map(decree -> Antarchy.id("textures/entity/king/banner/" + decree.id() + ".png")).toArray(Identifier[]::new);
    private static final String CLOTH_BONE = "cloth";
    private static final String CROWN_BONE = "crown";
    private static final float CROWN_SIZE = 1.5F;
    private static final float ARC = 5.0F;
    private static final float LEANS_IN_FLIGHT = 65.0F;
    private static final float HELD_SIZE = 1.0F;
    private static final float HELD_ASIDE = 0.36F;
    private static final float HELD_UP = 0.65F;
    private static final float HELD_AHEAD = 0.55F;
    private static final float HELD_LEANS = 6.0F;
    private static final float OWN_SIZE = 0.2F;
    private static final float OWN_ASIDE = 0.92F;
    private static final float OWN_DOWN = 0.95F;
    private static final float OWN_AHEAD = 1.0F;
    private static final float OWN_TURNS = 20.0F;
    private static final float OWN_LEANS = 5.0F;
    private static final int GLIMMER = ARGB.colorFromFloat(1.0F, 0.6F, 0.85F, 1.0F);

    private final BlockModelResolver blockModelResolver;

    public KingBannerRenderer(EntityRendererProvider.Context context) {
        super(context, new KingBannerModel());
        this.shadowRadius = 0.0F;
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public BannerRenderState createRenderState(KingBannerEntity banner, Void relatedObject) {
        return new BannerRenderState();
    }

    protected AABB getBoundingBoxForCulling(KingBannerEntity banner) {
        return banner.getBoundingBoxForCulling().inflate(ARC);
    }

    protected AABB getBoundingBoxForCulling(KingBannerEntity banner, float partialTick) {
        return this.getBoundingBoxForCulling(banner);
    }

    @Override
    public void addRenderData(KingBannerEntity banner, Void relatedObject, BannerRenderState state, float partialTick) {
        super.addRenderData(banner, relatedObject, state, partialTick);
        state.flight = banner.flight(BossClock.renderTime(partialTick));
        state.thrown = banner.thrownFrom().subtract(banner.position());
        state.yaw = banner.getYRot();
        state.cloth = CLOTHS[banner.decree().ordinal()];
        state.held = hold(banner, partialTick);
        this.blockModelResolver.update(state.crown, AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState(), BlockDisplayContext.create());
    }

    @Nullable
    private static Held hold(KingBannerEntity banner, float partialTick) {
        Player carrier = banner.carrier();
        if (carrier == null) {
            return null;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 origin = banner.getPosition(partialTick);
        return new Held(origin, carrier.getPosition(partialTick).subtract(origin), Mth.rotLerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot),
                carrier.getMainArm() == HumanoidArm.RIGHT ? -1.0F : 1.0F,
                carrier == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson());
    }

    @Override
    protected void applyRotations(RenderPassInfo<BannerRenderState> pass, PoseStack poseStack, float nativeScale) {
        BannerRenderState state = pass.renderState();
        Held held = state.held;
        if (held != null && held.own()) {
            Vec3 eye = pass.cameraState().pos.subtract(held.origin());
            poseStack.translate(eye.x, eye.y, eye.z);
            poseStack.last().rotate(pass.cameraState().orientation);
            poseStack.translate(held.side() * OWN_ASIDE, -OWN_DOWN, -OWN_AHEAD);
            poseStack.last().rotate(Axis.ZP.rotationDegrees(-held.side() * OWN_LEANS));
            poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - held.side() * OWN_TURNS));
            poseStack.scale(OWN_SIZE, OWN_SIZE, OWN_SIZE);
            return;
        }
        if (held != null) {
            poseStack.translate(held.at().x, held.at().y, held.at().z);
            poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - held.yaw()));
            poseStack.translate(held.side() * HELD_ASIDE, HELD_UP, -HELD_AHEAD);
            poseStack.last().rotate(Axis.XP.rotationDegrees(-HELD_LEANS));
            poseStack.scale(HELD_SIZE, HELD_SIZE, HELD_SIZE);
            return;
        }
        if (state.flight < 1.0F) {
            Vec3 from = state.thrown.scale(1.0D - state.flight);
            poseStack.translate(from.x, from.y + ARC * Mth.sin(state.flight * Mth.PI), from.z);
        }
        poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F - state.yaw));
        poseStack.last().rotate(Axis.XP.rotationDegrees((1.0F - state.flight) * LEANS_IN_FLIGHT));
    }

    @Override
    public void preRenderPass(RenderPassInfo<BannerRenderState> pass, SubmitNodeCollector collector) {
        super.preRenderPass(pass, collector);
        pass.model().getBone(CROWN_BONE).ifPresent(bone -> pass.addPerBoneRender(bone, (posed, part, tasks) -> crown(posed, tasks)));
    }

    private static void crown(RenderPassInfo<BannerRenderState> pass, SubmitNodeCollector collector) {
        PoseStack poseStack = pass.poseStack();
        BannerRenderState state = pass.renderState();
        poseStack.pushPose();
        poseStack.last().rotate(Axis.YP.rotationDegrees(180.0F));
        poseStack.translate(-CROWN_SIZE * 0.5F, 0.0F, -CROWN_SIZE * 0.5F);
        poseStack.scale(CROWN_SIZE, CROWN_SIZE, CROWN_SIZE);
        state.crown.submit(poseStack, collector, pass.packedLight(), OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<BannerRenderState> pass, OrderedSubmitNodeCollector collector, @Nullable RenderType type) {
        if (type == null) {
            return;
        }
        int light = pass.packedLight();
        int overlay = pass.packedOverlay();
        int colour = pass.renderColor();
        BoneSubmits.bones(pass, collector, type, bone -> !cloth(bone), light, overlay, colour);
        BoneSubmits.bones(pass, collector, RenderTypes.entityCutout(pass.renderState().cloth), KingBannerRenderer::cloth, light, overlay, colour);
    }

    private static boolean cloth(GeoBone bone) {
        for (GeoBone link = bone; link != null; link = link.parent()) {
            if (link.name().equals(CLOTH_BONE)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public RenderType getRenderType(BannerRenderState state, Identifier texture) {
        return RenderTypes.entitySolid(texture);
    }

    @Override
    public int getRenderColor(KingBannerEntity banner, Void relatedObject, float partialTick) {
        return banner.glimmer() ? GLIMMER : 0xFFFFFFFF;
    }

    private record Held(Vec3 origin, Vec3 at, float yaw, float side, boolean own) {
    }

    public static final class BannerRenderState extends EntityRenderState {
        private final BlockModelRenderState crown = new BlockModelRenderState();
        private Identifier cloth = CLOTHS[0];
        private Vec3 thrown = Vec3.ZERO;
        @Nullable
        private Held held;
        private float flight = 1.0F;
        private float yaw;
    }
}
