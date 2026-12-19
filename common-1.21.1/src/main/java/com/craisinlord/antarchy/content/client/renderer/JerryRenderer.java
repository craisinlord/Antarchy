package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.model.JerryModel;
import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.antarchy.content.entity.jerry.JerryGrip;
import com.craisinlord.antarchy.content.entity.jerry.JerryMove;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JerryRenderer extends GeoEntityRenderer<JerryEntity> {
    private static final float[][] ARROWS = {{35.0F, 12.0F}, {-50.0F, -18.0F}, {5.0F, 34.0F}, {-20.0F, 8.0F}, {70.0F, 26.0F}};
    private static final float ARROW_MIDDLE = 1.15F;
    private static final float ARROW_OUT = 0.62F;

    private final ItemRenderer items;
    private final EntityRenderDispatcher entities;
    private ItemStack nucleus = ItemStack.EMPTY;
    private Arrow arrow;

    public JerryRenderer(EntityRendererProvider.Context context) {
        super(context, new JerryModel());
        this.shadowRadius = 0.7F;
        this.items = context.getItemRenderer();
        this.entities = context.getEntityRenderDispatcher();
    }

    @Override
    public RenderType getRenderType(JerryEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    public Vec3 getRenderOffset(JerryEntity jerry, float partialTick) {
        Vec3 offset = super.getRenderOffset(jerry, partialTick);
        LivingEntity host = jerry.host();
        return host == null ? offset : offset.add(JerryGrip.anchor(jerry, host, jerry.slot(), partialTick)).subtract(jerry.getPosition(partialTick));
    }

    @Override
    public void render(JerryEntity jerry, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        this.shadowRadius = jerry.getBbWidth() * 0.5F;
        boolean swallows = jerry.move() == JerryMove.SWALLOW;
        if (swallows) {
            this.drawNucleus(jerry, partialTick, pose, buffers, light);
        }
        if (jerry.caughtArrows() > 0) {
            this.drawArrows(jerry, partialTick, pose, buffers, light);
        }
        if ((swallows || jerry.caughtArrows() > 0) && buffers instanceof MultiBufferSource.BufferSource source) {
            source.endBatch();
        }
        super.render(jerry, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, JerryEntity jerry, BakedGeoModel model, boolean isReRender, float partialTick, int light, int overlay) {
        float tall = jerry.body().height(partialTick);
        float wide = 1.0F / Mth.sqrt(tall);
        super.scaleModelForRender(width * wide, height * tall, pose, jerry, model, isReRender, partialTick, light, overlay);
    }

    private void drawNucleus(JerryEntity jerry, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (this.nucleus.isEmpty()) {
            this.nucleus = new ItemStack(BuiltInRegistries.ITEM.get(Antarchy.id("jerry_nucleus")));
        }
        float age = jerry.tickCount + partialTick;
        pose.pushPose();
        boolean adult = jerry.isAdultStage();
        float sunk = jerry.swallowed(partialTick);
        pose.translate(0.0F, jerry.getBbHeight() * (adult ? 0.24F : 1.12F - 0.35F * sunk) * jerry.body().height(partialTick), 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(age * 5.0F));
        pose.translate(0.0F, 0.0F, adult ? 0.62F - 0.29F * sunk : 0.0F);
        float size = jerry.getBbWidth() * (adult ? 0.36F : 0.62F);
        pose.scale(size, size, size);
        this.items.renderStatic(this.nucleus, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, jerry.level(), jerry.getId());
        pose.popPose();
    }

    private void drawArrows(JerryEntity jerry, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (this.arrow == null || this.arrow.level() != jerry.level()) {
            this.arrow = new Arrow(EntityType.ARROW, jerry.level());
        }
        pose.pushPose();
        pose.translate(0.0F, ARROW_MIDDLE - jerry.body().dip(partialTick), 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, jerry.yBodyRotO, jerry.yBodyRot)));
        pose.mulPose(Axis.ZP.rotation(jerry.body().roll(partialTick)));
        for (int i = 0; i < Math.min(jerry.caughtArrows(), ARROWS.length); i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(ARROWS[i][0]));
            pose.mulPose(Axis.XP.rotationDegrees(-ARROWS[i][1]));
            pose.translate(0.0F, 0.0F, ARROW_OUT);
            this.arrow.setYRot(180.0F);
            this.arrow.yRotO = 180.0F;
            this.entities.getRenderer(this.arrow).render(this.arrow, 180.0F, partialTick, pose, buffers, light);
            pose.popPose();
        }
        pose.popPose();
    }
}
