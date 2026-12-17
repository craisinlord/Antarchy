package com.craisinlord.antarchy.content.client.vfx;

import com.google.common.collect.MapMaker;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class VfxCanvas extends NoRenderParticle implements VfxRenderable {
    static final String PREFIX = "@";
    private static final double REACH = 110.0D;
    private static final int FORGOTTEN_TICKS = 5;
    private static final List<VfxRenderType.Layer> LAYERS = List.of(VfxRenderType.SOFT, VfxRenderType.GLOW, VfxRenderType.SOLID);
    private static final VfxPen PEN = new VfxPen();
    private static final Map<Entity, VfxCanvas> FOLLOWING = new MapMaker().weakKeys().weakValues().makeMap();

    private final VfxPainting painting;
    private long lastTick;

    private VfxCanvas(ClientLevel level, VfxPainting painting) {
        super(level, painting.center().x, painting.center().y, painting.center().z);
        this.painting = painting;
        this.lastTick = level.getGameTime();
        this.lifetime = Integer.MAX_VALUE;
        this.follow();
    }

    @Nullable
    static VfxCanvas open(ClientLevel level, double x, double y, double z, VfxOptions options) {
        if (options.key() == 0) {
            VfxPainting painting = AntzillaBursts.create(options.effect().substring(PREFIX.length()), new Vec3(x, y, z), options.scale());
            return painting == null ? null : new VfxCanvas(level, painting);
        }
        Entity entity = level.getEntity(options.key());
        if (entity == null) {
            return null;
        }
        return follow(level, entity, () -> AntzillaPainting.follow(entity));
    }

    @Nullable
    static VfxCanvas follow(ClientLevel level, Entity entity, Supplier<VfxPainting> paintings) {
        VfxCanvas open = FOLLOWING.get(entity);
        if (open != null && open.isAlive() && level.getGameTime() - open.lastTick < FORGOTTEN_TICKS) {
            return null;
        }
        VfxPainting painting = paintings.get();
        if (painting == null) {
            return null;
        }
        VfxCanvas canvas = new VfxCanvas(level, painting);
        FOLLOWING.put(entity, canvas);
        return canvas;
    }

    @Override
    public void tick() {
        this.lastTick = this.level.getGameTime();
        this.painting.tick();
        if (this.painting.over()) {
            this.remove();
            return;
        }
        this.follow();
    }

    private void follow() {
        Vec3 at = this.painting.center();
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
        this.setBoundingBox(AABB.ofSize(at, REACH, REACH, REACH));
    }

    @Override
    public void extract(VfxRenderState state, Camera camera, float partialTick) {
        if (this.painting.over()) {
            return;
        }
        for (VfxRenderType.Layer layer : LAYERS) {
            PEN.begin(this.level, state, camera, layer);
            this.painting.paint(PEN, partialTick);
        }
    }

    @Override
    public ParticleRenderType getGroup() {
        return VfxParticleTypes.GROUP;
    }
}
