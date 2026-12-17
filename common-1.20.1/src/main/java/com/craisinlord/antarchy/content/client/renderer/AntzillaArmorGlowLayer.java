package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.item.antzilla.AntzillaArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

public final class AntzillaArmorGlowLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation INNER = Antarchy.id("textures/models/armor/radiant_layer_2_emissive.png");
    private static final ResourceLocation OUTER = Antarchy.id("textures/models/armor/radiant_layer_1_emissive.png");

    private final HumanoidModel<T> innerModel;
    private final HumanoidModel<T> outerModel;

    private AntzillaArmorGlowLayer(RenderLayerParent<T, M> renderer, EntityModelSet models,
                                   ModelLayerLocation inner, ModelLayerLocation outer) {
        super(renderer);
        this.innerModel = new HumanoidModel<>(models.bakeLayer(inner));
        this.outerModel = new HumanoidModel<>(models.bakeLayer(outer));
    }

    public static <T extends LivingEntity, M extends HumanoidModel<T>> AntzillaArmorGlowLayer<T, M> humanoid(
            RenderLayerParent<T, M> renderer, EntityModelSet models) {
        if (renderer instanceof ZombieVillagerRenderer) {
            return new AntzillaArmorGlowLayer<>(renderer, models, ModelLayers.ZOMBIE_VILLAGER_INNER_ARMOR, ModelLayers.ZOMBIE_VILLAGER_OUTER_ARMOR);
        }
        return new AntzillaArmorGlowLayer<>(renderer, models, ModelLayers.PLAYER_INNER_ARMOR, ModelLayers.PLAYER_OUTER_ARMOR);
    }

    public static <T extends LivingEntity, M extends HumanoidModel<T>> AntzillaArmorGlowLayer<T, M> armorStand(
            RenderLayerParent<T, M> renderer, EntityModelSet models) {
        return new AntzillaArmorGlowLayer<>(renderer, models, ModelLayers.ARMOR_STAND_INNER_ARMOR, ModelLayers.ARMOR_STAND_OUTER_ARMOR);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        this.renderPiece(poseStack, buffer, entity, EquipmentSlot.CHEST);
        this.renderPiece(poseStack, buffer, entity, EquipmentSlot.LEGS);
        this.renderPiece(poseStack, buffer, entity, EquipmentSlot.FEET);
        this.renderPiece(poseStack, buffer, entity, EquipmentSlot.HEAD);
    }

    private void renderPiece(PoseStack poseStack, MultiBufferSource buffer, T entity, EquipmentSlot slot) {
        if (!(entity.getItemBySlot(slot).getItem() instanceof AntzillaArmorItem)) {
            return;
        }
        boolean legs = slot == EquipmentSlot.LEGS;
        HumanoidModel<T> model = legs ? this.innerModel : this.outerModel;
        this.getParentModel().copyPropertiesTo(model);
        showOnly(model, slot);
        model.renderToBuffer(poseStack, buffer.getBuffer(AntzillaRenderTypes.glow(legs ? INNER : OUTER)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void showOnly(HumanoidModel<?> model, EquipmentSlot slot) {
        model.setAllVisible(false);
        switch (slot) {
            case HEAD -> {
                model.head.visible = true;
                model.hat.visible = true;
            }
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
            }
        }
    }
}
