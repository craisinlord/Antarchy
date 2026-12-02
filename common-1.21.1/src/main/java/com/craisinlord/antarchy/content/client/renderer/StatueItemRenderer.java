package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatueBones;
import com.craisinlord.antarchy.content.block.entity.StatuePose;
import com.craisinlord.antarchy.content.item.StatueItem;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class StatueItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final int CACHE_SIZE = 64;
    private static final float ITEM_BODY_YAW = 200.0F;
    private static final float FIT_SIZE = 0.9F;
    private static final Cache<CustomData, CachedStatue> CACHE = CacheBuilder.newBuilder().weakKeys().maximumSize(CACHE_SIZE).build();

    private static ClientLevel cachedLevel;

    public StatueItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        render(stack, displayContext, poseStack, buffer, packedLight, packedOverlay);
    }

    public static void render(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        if (level != cachedLevel) {
            CACHE.invalidateAll();
            cachedLevel = level;
        }
        CustomData data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) {
            return;
        }
        CachedStatue cached = CACHE.getIfPresent(data);
        if (cached == null) {
            CompoundTag tag = StatueItem.statueData(stack);
            cached = tag == null ? CachedStatue.EMPTY : createCached(level, tag);
            CACHE.put(data, cached);
        }
        if (cached.entity == null) {
            return;
        }

        StatueGeckoPoses.track(cached.entity, cached.bones);
        StatuePose pose = cached.pose;
        float size = Math.max(Math.max(pose.width(), pose.height()), 0.25F);
        float scale = FIT_SIZE / size;

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D - pose.height() * scale * 0.5D, 0.5D);
        poseStack.scale(scale, scale, scale);
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        StatueRenderer.renderFrozen(cached.entity, pose, ITEM_BODY_YAW, poseStack, buffer, packedLight);
        dispatcher.setRenderShadow(true);
        poseStack.popPose();
    }

    private static CachedStatue createCached(ClientLevel level, CompoundTag tag) {
        ResourceLocation typeId = ResourceLocation.tryParse(tag.getString(StatueBlockEntity.ENTITY_TYPE_TAG));
        CompoundTag entityData = tag.getCompound(StatueBlockEntity.ENTITY_DATA_TAG);
        StatuePose pose = StatuePose.load(tag.getCompound(StatueBlockEntity.POSE_TAG));
        CompoundTag bones = tag.contains(StatueBlockEntity.BONES_TAG) ? StatueBones.sanitize(tag.getCompound(StatueBlockEntity.BONES_TAG)) : null;
        return new CachedStatue(StatueBlockEntity.createDisplayEntity(level, typeId, entityData, pose), pose, bones);
    }

    private record CachedStatue(Entity entity, StatuePose pose, CompoundTag bones) {
        static final CachedStatue EMPTY = new CachedStatue(null, StatuePose.DEFAULT, null);
    }
}
