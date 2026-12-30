package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.brood.BroodBirth;
import com.craisinlord.antarchy.content.client.model.BroodWombModel;
import com.craisinlord.antarchy.content.util.DisplayEntities;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class BroodWombRenderer extends GeoBlockRenderer<BroodWombBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<Float> FILL = DataTicket.create("antarchy_womb_fill", Float.class);
    private static final DataTicket<Integer> EGGS = DataTicket.create("antarchy_womb_eggs", Integer.class);
    private static final DataTicket<Unborn> UNBORN = DataTicket.create("antarchy_womb_unborn", Unborn.class);
    private static final Unborn NONE = new Unborn(null, Vec3.ZERO, 0.0F, new Quaternionf(), 1.0F, false, 1.0F);
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int MAX_EGGS = 6;
    private static final Identifier RED_FILL = Antarchy.id("textures/block/brood_womb_ready.png");
    private static final Identifier GREEN_FILL = Antarchy.id("textures/block/brood_womb_green_ready.png");

    private final EntityRenderDispatcher entityRenderer;
    @Nullable
    private Identifier bugType;
    @Nullable
    private LivingEntity bug;

    private record Unborn(@Nullable EntityRenderState bug, Vec3 feet, float middle, Quaternionf tilt, float scale, boolean insideSac, float eggSwell) {
    }

    public BroodWombRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new BroodWombModel());
        this.entityRenderer = context.entityRenderer();
        this.withRenderLayer(new FillLayer(this));
    }

    public AABB getRenderBoundingBox(BroodWombBlockEntity womb) {
        BlockPos pos = womb.getBlockPos();
        if (womb.birth(0.0F) != null) {
            return new AABB(pos).inflate(12.0D, 8.0D, 12.0D);
        }
        return new AABB(pos.getX() - 0.25D, pos.getY(), pos.getZ() - 0.25D, pos.getX() + 1.25D, pos.getY() + 2.85D, pos.getZ() + 1.25D);
    }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public RenderType getRenderType(BlockEntityRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    @Override
    public void extractRenderState(BroodWombBlockEntity womb, BlockEntityRenderState state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        super.extractRenderState(womb, state, partialTick, camera, breaking);
        BroodBirth birth = womb.birth(partialTick);
        LivingEntity shown = birth == null ? null : this.bug(womb.getLevel(), womb.unborn());
        if (shown == null) {
            state.addGeckolibData(UNBORN, NONE);
            return;
        }
        float yaw = birth.yaw();
        shown.tickCount = (int) (womb.getLevel().getGameTime() & Integer.MAX_VALUE);
        shown.setYRot(yaw);
        shown.yRotO = yaw;
        shown.yBodyRot = yaw;
        shown.yBodyRotO = yaw;
        shown.yHeadRot = yaw;
        shown.yHeadRotO = yaw;
        EntityRenderState drawn = this.entityRenderer.extractEntity(shown, partialTick);
        drawn.lightCoords = birth.insideSac() ? FULL_BRIGHT : state.lightCoords;
        drawn.shadowPieces.clear();
        float scale = birth.scale(shown.getBbWidth(), shown.getBbHeight());
        state.addGeckolibData(UNBORN, new Unborn(drawn, birth.feet(shown.getBbWidth(), shown.getBbHeight()),
                shown.getBbHeight() * scale * 0.5F, birth.tilt(), scale, birth.insideSac(), birth.eggSwell()));
    }

    @Nullable
    private LivingEntity bug(@Nullable Level level, @Nullable Identifier wanted) {
        if (level == null || wanted == null) {
            return null;
        }
        if (this.bug == null || this.bug.level() != level || !wanted.equals(this.bugType)) {
            this.bugType = wanted;
            this.bug = BuiltInRegistries.ENTITY_TYPE.getOptional(wanted).map(found -> DisplayEntities.withId(found.create(level, EntitySpawnReason.LOAD)))
                    .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
        }
        return this.bug;
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Unborn unborn = state.getOrDefaultGeckolibData(UNBORN, NONE);
        if (unborn.bug() != null) {
            poseStack.pushPose();
            poseStack.translate(unborn.feet().x, unborn.feet().y + unborn.middle(), unborn.feet().z);
            poseStack.last().rotate(unborn.tilt());
            poseStack.translate(0.0F, -unborn.middle(), 0.0F);
            poseStack.scale(unborn.scale(), unborn.scale(), unborn.scale());
            this.entityRenderer.submit(unborn.bug(), camera, 0.0D, 0.0D, 0.0D, poseStack, collector);
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<BlockEntityRenderState> pass, OrderedSubmitNodeCollector collector, @Nullable RenderType renderType) {
        if (renderType == null || !pass.getOrDefaultGeckolibData(UNBORN, NONE).insideSac()) {
            super.submitRenderTasks(pass, collector, renderType);
            return;
        }
        PoseStack stack = pass.poseStack();
        collector.submitCustomGeometry(stack, renderType, (pose, buffer) -> {
            stack.pushPose();
            stack.last().set(pose);
            try {
                pass.renderPosed(() -> {
                    var hollow = new BroodWombHollowConsumer(buffer);
                    pass.model().render(pass, hollow, pass.packedLight(), pass.packedOverlay(), pass.renderColor());
                    hollow.finish();
                });
            } finally {
                stack.popPose();
            }
        });
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<BlockEntityRenderState> pass, com.geckolib.renderer.base.BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(pass, snapshots);
        int eggs = pass.getOrDefaultGeckolibData(EGGS, 0);
        for (int egg = 1; egg <= MAX_EGGS; egg++) {
            boolean hidden = egg > eggs;
            float swell = egg == eggs ? pass.getOrDefaultGeckolibData(UNBORN, NONE).eggSwell() : 1.0F;
            snapshots.ifPresent("egg_" + egg, bone -> {
                bone.skipRender(hidden);
                bone.setScale(swell, swell, swell);
            });
        }
    }

    private static final class FillLayer extends GeoRenderLayer<BroodWombBlockEntity, Void, BlockEntityRenderState> {
        private FillLayer(GeoRenderer<BroodWombBlockEntity, Void, BlockEntityRenderState> renderer) { super(renderer); }

        @Override
        public void addRenderData(BroodWombBlockEntity womb, @Nullable Void related, BlockEntityRenderState state, float partialTick) {
            state.addGeckolibData(FILL, womb.renderedProgress(partialTick) * 22F / 16F);
            BroodBirth birth = womb.birth(partialTick);
            state.addGeckolibData(EGGS, womb.eggs() - (birth != null && birth.fromEgg() && birth.flying() ? 1 : 0));
        }

        @Override
        public void submitRenderTask(RenderPassInfo<BlockEntityRenderState> pass, SubmitNodeCollector collector) {
            float fill = pass.getOrDefaultGeckolibData(FILL, 0F);
            if (!pass.willRender() || fill <= 0) { return; }
            PoseStack stack = pass.poseStack();
            Matrix4f inverse = new Matrix4f(pass.getPreRenderMatrixState()).invert();
            collector.order(1).submitCustomGeometry(stack, RenderTypes.entityTranslucent(pass.getOrDefaultGeckolibData(BroodWombModel.HOSTILE, false) ? RED_FILL : GREEN_FILL), (pose, buffer) -> {
                stack.pushPose();
                stack.last().set(pose);
                try {
                    pass.renderPosed(() -> {
                        var hollow = pass.getOrDefaultGeckolibData(UNBORN, NONE).insideSac() ? new BroodWombHollowConsumer(buffer) : null;
                        var clipped = new BroodWombFillConsumer(hollow == null ? buffer : hollow, inverse, fill, pass.packedOverlay(), pass.renderColor());
                        pass.model().render(pass, clipped, 0xF000F0, pass.packedOverlay(), pass.renderColor());
                        clipped.finish();
                        if (hollow != null) {
                            hollow.finish();
                        }
                    });
                } finally {
                    stack.popPose();
                }
            });
        }
    }
}
