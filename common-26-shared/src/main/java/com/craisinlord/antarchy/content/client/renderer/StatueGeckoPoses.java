package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.block.entity.StatueBones;
import com.craisinlord.antarchy.content.item.StatueBoneSync;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.StatueBonePosePayload;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class StatueGeckoPoses {
    @SuppressWarnings("unchecked")
    public static final DataTicket<Map<String, StatueBones.Bone>> BONES = DataTicket.create("antarchy_statue_bones", (Class<Map<String, StatueBones.Bone>>) (Class<?>) Map.class);

    private static final CameraRenderState CAPTURE_CAMERA = new CameraRenderState();

    private StatueGeckoPoses() {
    }

    public static void bind() {
        StatueBoneSync.bindClientCapture(StatueGeckoPoses::captureAndSend);
    }

    public static void track(EntityRenderState state, @Nullable Map<String, StatueBones.Bone> bones) {
        if (bones != null && !bones.isEmpty() && state instanceof GeoRenderState geoState) {
            geoState.addGeckolibData(BONES, bones);
        }
    }

    public static void attach(RenderPassInfo<?> info) {
        if (info == null || !info.renderState().hasGeckolibData(BONES)) {
            return;
        }
        Map<String, StatueBones.Bone> bones = info.renderState().getGeckolibData(BONES);
        if (bones == null || bones.isEmpty()) {
            return;
        }
        addUpdater(info, (pass, snapshots) -> bones.forEach((name, saved) -> snapshots.ifPresent(name, snapshot -> {
            float[] v = saved.values();
            snapshot.setRotation(v[0], v[1], v[2]);
            snapshot.setTranslation(v[3], v[4], v[5]);
            snapshot.setScale(v[6], v[7], v[8]);
            snapshot.skipRender(saved.hidden());
            snapshot.skipChildrenRender(saved.childrenHidden());
        })));
    }

    @SuppressWarnings("unchecked")
    private static <R extends GeoRenderState> void addUpdater(RenderPassInfo<R> info, RenderPassInfo.BoneUpdater<?> updater) {
        info.addBoneUpdater((RenderPassInfo.BoneUpdater<R>) updater);
    }

    private static void captureAndSend(Mob mob) {
        CompoundTag bones = capture(mob);
        if (bones != null) {
            AntarchyNetwork.sendToServer(new StatueBonePosePayload(mob.getId(), bones));
        }
    }

    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static CompoundTag capture(Mob mob) {
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        EntityRenderer<? super Mob, ?> renderer = dispatcher.getRenderer(mob);
        if (!(renderer instanceof GeoRenderer geoRenderer)) {
            return null;
        }

        StatueBones.Builder builder = new StatueBones.Builder();
        try {
            float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            EntityRenderState state = dispatcher.extractEntity(mob, partialTick);
            if (!(state instanceof GeoRenderState geoState)) {
                return null;
            }
            RenderPassInfo info = RenderPassInfo.create(geoRenderer, geoState, new PoseStack(), CAPTURE_CAMERA, false);
            info.addBoneUpdater((pass, snapshots) -> {
                for (GeoBone bone : ((RenderPassInfo<?>) pass).model().topLevelBones()) {
                    collect(bone, (BoneSnapshots) snapshots, builder);
                }
            });
            info.renderPosed(() -> {
            });
        } catch (RuntimeException exception) {
            Antarchy.LOGGER.warn("Could not capture the statue pose of {}", mob.getType(), exception);
            return null;
        }
        return builder.build();
    }

    private static void collect(GeoBone bone, BoneSnapshots snapshots, StatueBones.Builder builder) {
        BoneSnapshot snapshot = snapshots.get(bone);
        builder.add(bone.name(), new float[]{
                snapshot.getRotX(), snapshot.getRotY(), snapshot.getRotZ(),
                snapshot.getTranslateX(), snapshot.getTranslateY(), snapshot.getTranslateZ(),
                snapshot.getScaleX(), snapshot.getScaleY(), snapshot.getScaleZ()
        }, snapshot.isHidden(), snapshot.areChildrenHidden());
        for (GeoBone child : bone.children()) {
            collect(child, snapshots, builder);
        }
    }
}
