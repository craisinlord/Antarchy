package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.item.antzilla.AntzillaArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class AntzillaArmorGlowLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    private static final Identifier INNER = Antarchy.id("textures/models/armor/radiant_layer_2_emissive.png");
    private static final Identifier OUTER = Antarchy.id("textures/models/armor/radiant_layer_1_emissive.png");

    private final Map<EquipmentSlot, HumanoidModel<S>> armorModels = new EnumMap<>(EquipmentSlot.class);

    private AntzillaArmorGlowLayer(RenderLayerParent<S, M> renderer, EntityModelSet models, ArmorModelSet<ModelLayerLocation> layers) {
        super(renderer);
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            this.armorModels.put(slot, new HumanoidModel<>(models.bakeLayer(layers.get(slot))));
        }
    }

    public static <S extends HumanoidRenderState, M extends HumanoidModel<S>> AntzillaArmorGlowLayer<S, M> humanoid(
            RenderLayerParent<S, M> renderer, EntityModelSet models) {
        if (renderer instanceof ZombieVillagerRenderer) {
            return new AntzillaArmorGlowLayer<>(renderer, models, ModelLayers.ZOMBIE_VILLAGER_ARMOR);
        }
        return new AntzillaArmorGlowLayer<>(renderer, models, ModelLayers.PLAYER_ARMOR);
    }

    public static <S extends HumanoidRenderState, M extends HumanoidModel<S>> AntzillaArmorGlowLayer<S, M> armorStand(
            RenderLayerParent<S, M> renderer, EntityModelSet models) {
        return new AntzillaArmorGlowLayer<>(renderer, models, ModelLayers.ARMOR_STAND_ARMOR);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, S state, float yRot, float xRot) {
        if (state.isInvisible) {
            return;
        }
        this.renderPiece(poseStack, collector, state, EquipmentSlot.CHEST, state.chestEquipment);
        this.renderPiece(poseStack, collector, state, EquipmentSlot.LEGS, state.legsEquipment);
        this.renderPiece(poseStack, collector, state, EquipmentSlot.FEET, state.feetEquipment);
        this.renderPiece(poseStack, collector, state, EquipmentSlot.HEAD, state.headEquipment);
    }

    private void renderPiece(PoseStack poseStack, SubmitNodeCollector collector, S state, EquipmentSlot slot, ItemStack stack) {
        if (!(stack.getItem() instanceof AntzillaArmorItem)) {
            return;
        }
        HumanoidModel<S> model = this.armorModels.get(slot);
        showOnly(model, slot);
        model.setupAnim(state);
        collector.submitModel(model, state, poseStack, RenderTypes.eyes(slot == EquipmentSlot.LEGS ? INNER : OUTER),
                0xF000F0, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
    }

    private static void showOnly(HumanoidModel<?> model, EquipmentSlot slot) {
        model.head.visible = false;
        model.hat.visible = false;
        model.body.visible = false;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
        model.rightLeg.visible = false;
        model.leftLeg.visible = false;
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
