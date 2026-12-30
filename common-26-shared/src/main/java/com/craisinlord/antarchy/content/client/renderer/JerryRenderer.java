package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.JerryLegSolver;
import com.craisinlord.antarchy.content.client.model.JerryModel;
import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.antarchy.content.entity.jerry.JerryBody;
import com.craisinlord.antarchy.content.entity.jerry.JerryGrip;
import com.craisinlord.antarchy.content.entity.jerry.JerryMove;
import com.craisinlord.antarchy.content.util.DisplayEntities;
import com.craisinlord.anthology.legs.LegPose;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class JerryRenderer extends GeoEntityRenderer<JerryEntity, LivingEntityRenderState> {
    private static final DataTicket<Look> LOOK = DataTicket.create("antarchy_jerry_look", Look.class);
    private static final float[][] ARROWS = {{35.0F, 12.0F}, {-50.0F, -18.0F}, {5.0F, 34.0F}, {-20.0F, 8.0F}, {70.0F, 26.0F}};
    private static final float ARROW_MIDDLE = 1.15F;
    private static final float ARROW_OUT = 0.62F;
    private static final int BODY_ORDER = 1;

    private final EntityRenderDispatcher entities;
    private ItemStack nucleus = ItemStack.EMPTY;
    private Entity arrow;

    public JerryRenderer(EntityRendererProvider.Context context) {
        super(context, new JerryModel());
        this.shadowRadius = 0.7F;
        this.entities = context.getEntityRenderDispatcher();
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState renderState, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    @Override
    public void addRenderData(JerryEntity jerry, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(jerry, relatedObject, renderState, partialTick);
        JerryBody body = jerry.body();
        LivingEntity host = jerry.host();
        boolean gamma = jerry.getStage() == JerryEntity.Stage.GAMMA && !jerry.isDeadOrDying();
        float weight = gamma ? body.legWeight(partialTick) : 0.0F;
        ItemStackRenderState food = null;
        if (jerry.move() == JerryMove.SWALLOW) {
            if (this.nucleus.isEmpty()) {
                this.nucleus = new ItemStack(BuiltInRegistries.ITEM.getValue(Antarchy.id("jerry_nucleus")));
            }
            food = new ItemStackRenderState();
            this.itemModelResolver.updateForTopItem(food, this.nucleus, ItemDisplayContext.FIXED, jerry.level(), null, jerry.getId());
        }
        EntityRenderState arrowState = null;
        if (jerry.caughtArrows() > 0) {
            if (this.arrow == null || this.arrow.level() != jerry.level()) {
                this.arrow = DisplayEntities.withId(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("arrow")).create(jerry.level(), EntitySpawnReason.COMMAND));
            }
            if (this.arrow != null) {
                this.arrow.setYRot(180.0F);
                this.arrow.yRotO = 180.0F;
                arrowState = this.entities.extractEntity(this.arrow, partialTick);
                arrowState.lightCoords = renderState.lightCoords;
            }
        }
        renderState.addGeckolibData(LOOK, new Look(gamma, body.height(partialTick), body.dip(partialTick), body.lean(partialTick), body.roll(partialTick), weight,
                weight <= 0.0F ? null : body.legs(jerry, partialTick), jerry.getBbWidth(), jerry.getBbHeight(),
                host == null ? Vec3.ZERO : JerryGrip.anchor(jerry, host, jerry.slot(), partialTick).subtract(jerry.getPosition(partialTick)),
                Mth.rotLerp(partialTick, jerry.yBodyRotO, jerry.yBodyRot), jerry.tickCount + partialTick, food, jerry.swallowed(partialTick), arrowState, jerry.caughtArrows()));
    }

    @Override
    public Vec3 getRenderOffset(LivingEntityRenderState state) {
        Look look = state.getGeckolibData(LOOK);
        return look == null ? super.getRenderOffset(state) : super.getRenderOffset(state).add(look.offset());
    }

    @Override
    protected float getShadowRadius(LivingEntityRenderState state) {
        Look look = state.getGeckolibData(LOOK);
        return look == null ? super.getShadowRadius(state) : look.width() * 0.5F;
    }

    @Override
    public void submit(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Look look = state.getGeckolibData(LOOK);
        if (look != null && look.food() != null) {
            submitNucleus(look, state, pose, collector);
        }
        if (look != null && look.arrow() != null) {
            this.submitArrows(look, pose, collector, camera);
        }
        super.submit(state, pose, collector, camera);
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<LivingEntityRenderState> pass, OrderedSubmitNodeCollector collector, RenderType renderType) {
        super.submitRenderTasks(pass, collector instanceof SubmitNodeCollector ordered ? ordered.order(BODY_ORDER) : collector, renderType);
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> pass, float width, float height) {
        Look look = pass.getGeckolibData(LOOK);
        float tall = look == null ? 1.0F : look.height();
        super.scaleModelForRender(pass, width / Mth.sqrt(tall), height * tall);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        Look look = pass.getGeckolibData(LOOK);
        if (look == null || !look.gamma()) {
            return;
        }
        BoneSnapshot root = snapshots.get("root").orElse(null);
        if (root == null) {
            return;
        }
        LegPose feet = look.legs();
        float weight = look.legWeight();
        if (feet == null) {
            root.setRotX(root.getRotX() + look.lean());
            return;
        }
        root.setRotX(root.getRotX() + look.lean() + feet.pitch() * weight);
        root.setRotZ(root.getRotZ() + (feet.roll() + look.roll()) * weight);
        root.setTranslateY(Mth.lerp(weight, root.getTranslateY(), JerryLegSolver.STANDING_HEIGHT) + (float) ((feet.lift() - look.dip()) * JerryLegSolver.PIXELS) * weight);
        for (int i = 0; i < JerryLegSolver.LEGS.size(); i++) {
            JerryLegSolver.Leg leg = JerryLegSolver.LEGS.get(i);
            BoneSnapshot thigh = snapshots.get(leg.thigh()).orElse(null);
            BoneSnapshot shin = snapshots.get(leg.shin()).orElse(null);
            BoneSnapshot foot = snapshots.get(leg.foot()).orElse(null);
            if (thigh == null || shin == null || foot == null) {
                continue;
            }
            double[] angles = JerryLegSolver.solve(leg, joint(root), joint(thigh), joint(shin), joint(foot), feet.foot(i));
            turn(thigh, leg.thighX(), angles[0], angles[1], weight);
            turn(shin, 0.0D, 0.0D, angles[2], weight);
            turn(foot, 0.0D, 0.0D, angles[3], weight);
        }
    }

    private static JerryLegSolver.Joint joint(BoneSnapshot bone) {
        return new JerryLegSolver.Joint(bone.getTranslateX(), bone.getTranslateY(), bone.getTranslateZ(),
                bone.getBone().pivotX(), bone.getBone().pivotY(), bone.getBone().pivotZ(), bone.getRotX(), bone.getRotY(), bone.getRotZ());
    }

    private static void turn(BoneSnapshot bone, double x, double y, double z, float weight) {
        bone.setRotation(Mth.lerp(weight, bone.getRotX(), (float) x), Mth.lerp(weight, bone.getRotY(), (float) y), Mth.lerp(weight, bone.getRotZ(), (float) z));
    }

    private static void submitNucleus(Look look, LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        pose.pushPose();
        boolean adult = look.width() > 1.0F;
        pose.translate(0.0F, look.tall() * (adult ? 0.24F : 1.12F - 0.35F * look.sunk()) * look.height(), 0.0F);
        pose.last().rotate(Axis.YP.rotationDegrees(look.age() * 5.0F));
        pose.translate(0.0F, 0.0F, adult ? 0.62F - 0.29F * look.sunk() : 0.0F);
        float size = look.width() * (adult ? 0.36F : 0.62F);
        pose.scale(size, size, size);
        look.food().submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    private void submitArrows(Look look, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.0F, ARROW_MIDDLE - look.dip(), 0.0F);
        pose.last().rotate(Axis.YP.rotationDegrees(-look.yaw()));
        pose.last().rotate(Axis.ZP.rotation(look.roll()));
        for (int i = 0; i < Math.min(look.arrows(), ARROWS.length); i++) {
            pose.pushPose();
            pose.last().rotate(Axis.YP.rotationDegrees(ARROWS[i][0]));
            pose.last().rotate(Axis.XP.rotationDegrees(-ARROWS[i][1]));
            pose.translate(0.0F, 0.0F, ARROW_OUT);
            this.entities.submit(look.arrow(), camera, 0.0D, 0.0D, 0.0D, pose, collector);
            pose.popPose();
        }
        pose.popPose();
    }

    private record Look(boolean gamma, float height, float dip, float lean, float roll, float legWeight, LegPose legs, float width, float tall, Vec3 offset,
                        float yaw, float age, ItemStackRenderState food, float sunk, EntityRenderState arrow, int arrows) {
    }
}
