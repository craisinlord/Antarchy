package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.StatueBones;
import com.craisinlord.antarchy.content.item.StatueBoneSync;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.StatueBonePosePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;
import software.bernie.geckolib.renderer.GeoRenderer;

public final class StatueGeckoPoses {
    private static final Map<Entity, Map<String, StatueBones.Bone>> TRACKED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final List<CoreGeoBone> HIDDEN_RESTORE = new ArrayList<>();
    private static final List<Boolean> HIDDEN_RESTORE_VALUES = new ArrayList<>();
    private static final MultiBufferSource DISCARD = renderType -> DiscardingVertexConsumer.INSTANCE;

    private StatueGeckoPoses() {
    }

    public static void bind() {
        StatueBoneSync.bindClientCapture(StatueGeckoPoses::captureAndSend);
    }

    public static void track(Entity entity, @Nullable CompoundTag bones) {
        if (entity == null || bones == null || TRACKED.containsKey(entity)) {
            return;
        }
        Map<String, StatueBones.Bone> parsed = StatueBones.read(bones);
        if (!parsed.isEmpty()) {
            TRACKED.put(entity, parsed);
        }
    }

    public static void applyIfStatue(Object animatable, AnimationProcessor<?> processor) {
        if (TRACKED.isEmpty() || !(animatable instanceof Entity entity) || processor == null) {
            return;
        }
        Map<String, StatueBones.Bone> bones = TRACKED.get(entity);
        if (bones == null) {
            return;
        }
        for (CoreGeoBone bone : processor.getRegisteredBones()) {
            StatueBones.Bone saved = bones.get(bone.getName());
            if (saved == null) {
                continue;
            }
            float[] v = saved.values();
            bone.updateRotation(v[0], v[1], v[2]);
            bone.updatePosition(v[3], v[4], v[5]);
            bone.updateScale(v[6], v[7], v[8]);
            bone.resetStateChanges();
            if (bone.isHidden() != saved.hidden()) {
                HIDDEN_RESTORE.add(bone);
                HIDDEN_RESTORE_VALUES.add(bone.isHidden());
                bone.setHidden(saved.hidden());
            }
        }
    }

    public static void restoreSharedBones() {
        for (int i = HIDDEN_RESTORE.size() - 1; i >= 0; i--) {
            HIDDEN_RESTORE.get(i).setHidden(HIDDEN_RESTORE_VALUES.get(i));
        }
        HIDDEN_RESTORE.clear();
        HIDDEN_RESTORE_VALUES.clear();
    }

    private static void captureAndSend(Mob mob) {
        CompoundTag bones = capture(mob);
        if (bones != null) {
            AntarchyNetwork.sendToServer(new StatueBonePosePayload(mob.getId(), bones));
        }
    }

    @Nullable
    private static CompoundTag capture(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        EntityRenderer<? super Entity> renderer = dispatcher.getRenderer(entity);
        if (!(renderer instanceof GeoRenderer<?> geoRenderer)) {
            return null;
        }

        float partialTick = minecraft.getPartialTick();
        try {
            dispatcher.render(entity, 0.0D, 0.0D, 0.0D, entity.getYRot(), partialTick, new PoseStack(), DISCARD, 0xF000F0);
        } catch (RuntimeException exception) {
            Antarchy.LOGGER.warn("Could not capture the statue pose of {}", entity.getType(), exception);
            return null;
        }

        AnimationProcessor<?> processor = geoRenderer.getGeoModel().getAnimationProcessor();
        StatueBones.Builder builder = new StatueBones.Builder();
        for (CoreGeoBone bone : processor.getRegisteredBones()) {
            builder.add(bone.getName(), new float[]{
                    bone.getRotX(), bone.getRotY(), bone.getRotZ(),
                    bone.getPosX(), bone.getPosY(), bone.getPosZ(),
                    bone.getScaleX(), bone.getScaleY(), bone.getScaleZ()
            }, bone.isHidden());
        }
        return builder.build();
    }

    private enum DiscardingVertexConsumer implements VertexConsumer {
        INSTANCE;

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }
}
