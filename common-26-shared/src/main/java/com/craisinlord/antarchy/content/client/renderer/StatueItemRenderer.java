package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.StatueBlockEntity;
import com.craisinlord.antarchy.content.block.entity.StatueBones;
import com.craisinlord.antarchy.content.block.entity.StatuePose;
import com.craisinlord.antarchy.content.item.StatueItem;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class StatueItemRenderer implements SpecialModelRenderer<StatueItemRenderer.CachedStatue> {
    private static final int CACHE_SIZE = 64;
    private static final float ITEM_BODY_YAW = 200.0F;
    private static final float FIT_SIZE = 0.9F;
    private static final CameraRenderState CAMERA = new CameraRenderState();
    private static final Cache<TypedEntityData<?>, CachedStatue> CACHE = CacheBuilder.newBuilder().weakKeys().maximumSize(CACHE_SIZE).build();

    @Nullable
    private static ClientLevel cachedLevel;

    @Override
    @Nullable
    public CachedStatue extractArgument(ItemStack stack) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        if (level != cachedLevel) {
            CACHE.invalidateAll();
            cachedLevel = level;
        }
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) {
            return null;
        }
        CachedStatue cached = CACHE.getIfPresent(data);
        if (cached == null) {
            CompoundTag tag = StatueItem.statueData(stack);
            cached = tag == null ? CachedStatue.EMPTY : createCached(level, tag);
            CACHE.put(data, cached);
        }
        return cached.entity == null ? null : cached;
    }

    @Override
    public void submit(@Nullable CachedStatue cached, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (cached == null || cached.entity == null) {
            return;
        }
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        StatuePose pose = cached.pose;
        EntityRenderState state = StatueRenderer.extractFrozen(dispatcher, cached.entity, pose, ITEM_BODY_YAW, cached.bones);
        if (state == null) {
            return;
        }
        state.lightCoords = light;
        state.shadowRadius = 0.0F;
        state.shadowPieces.clear();

        float size = Math.max(Math.max(pose.width(), pose.height()), 0.25F);
        float scale = FIT_SIZE / size;
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D - pose.height() * scale * 0.5D, 0.5D);
        poseStack.scale(scale, scale, scale);
        StatueRenderer.submitFrozen(dispatcher, state, poseStack, collector, CAMERA);
        poseStack.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0.0F, 0.0F, 0.0F));
        output.accept(new Vector3f(1.0F, 1.0F, 1.0F));
    }

    private static CachedStatue createCached(ClientLevel level, CompoundTag tag) {
        Identifier typeId = tag.getString(StatueBlockEntity.ENTITY_TYPE_TAG).map(Identifier::tryParse).orElse(null);
        CompoundTag entityData = tag.getCompoundOrEmpty(StatueBlockEntity.ENTITY_DATA_TAG);
        StatuePose pose = StatuePose.load(tag.getCompoundOrEmpty(StatueBlockEntity.POSE_TAG));
        Map<String, StatueBones.Bone> bones = tag.getCompound(StatueBlockEntity.BONES_TAG).map(StatueBones::read).orElse(null);
        return new CachedStatue(StatueBlockEntity.createDisplayEntity(level, typeId, entityData, pose), pose, bones);
    }

    public record CachedStatue(@Nullable Entity entity, StatuePose pose, @Nullable Map<String, StatueBones.Bone> bones) {
        static final CachedStatue EMPTY = new CachedStatue(null, StatuePose.DEFAULT, null);
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<CachedStatue> {
        public static final Identifier ID = Antarchy.id("statue");
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<CachedStatue> bake(SpecialModelRenderer.BakingContext context) {
            return new StatueItemRenderer();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
