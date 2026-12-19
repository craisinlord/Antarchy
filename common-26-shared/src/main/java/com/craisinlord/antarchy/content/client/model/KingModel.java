package com.craisinlord.antarchy.content.client.model;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.renderer.GlimmerEchoRendering;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import java.util.Collection;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.Identifier;

public class KingModel extends GeoModel<KingEntity> {
    public static final DataTicket<Boolean> GLIMMER_ECHO = DataTicket.create("antarchy_king_glimmer_echo", Boolean.class);
    public static final Identifier GEOMETRY = Antarchy.id("king");
    public static final Identifier ANIMATIONS = Antarchy.id("king");
    public static final Identifier TEXTURE = Antarchy.id("textures/entity/king/king.png");
    public static final Identifier EMISSIVE_TEXTURE = Antarchy.id("textures/entity/king/king_emissive.png");
    public static final Identifier GLIMMER_TEXTURE = GlimmerEchoRendering.texture("king");
    public static final float RENDER_SCALE = 2.0F;

    private final Map<KingEntity, KingPose> poses = new WeakHashMap<>();

    @Override
    public void addAdditionalStateData(KingEntity animatable, Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(GLIMMER_ECHO, animatable.isGlimmerEcho());
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return GEOMETRY;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(GLIMMER_ECHO, false) ? GLIMMER_TEXTURE : TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(KingEntity animatable) {
        return ANIMATIONS;
    }

    public void pose(KingEntity king, Collection<GeoBone> bones, BoneSnapshots snapshots, float partialTick) {
        this.poses.computeIfAbsent(king, ignored -> new KingPose()).apply(king, bones, snapshots, partialTick);
    }
}
