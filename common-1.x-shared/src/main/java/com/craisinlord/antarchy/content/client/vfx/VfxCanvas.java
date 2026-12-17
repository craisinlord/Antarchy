package com.craisinlord.antarchy.content.client.vfx;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class VfxCanvas extends Particle {
    static final String PREFIX = "@";
    private static final double REACH = 110.0D;
    private static final int FORGOTTEN_TICKS = 5;
    private static final VfxPen PEN = new VfxPen();
    private static final Map<Entity, VfxCanvas> FOLLOWING = new MapMaker().weakKeys().weakValues().makeMap();

    private final VfxPainting painting;
    private final VfxRenderType layer;
    private long lastTick;

    private VfxCanvas(ClientLevel level, VfxPainting painting, VfxRenderType layer) {
        super(level, painting.center().x, painting.center().y, painting.center().z);
        this.painting = painting;
        this.layer = layer;
        this.lastTick = level.getGameTime();
        this.follow();
    }

    @Nullable
    static Particle open(ClientLevel level, double x, double y, double z, VfxOptions options) {
        String name = options.effect().substring(PREFIX.length());
        if (options.key() == 0) {
            VfxPainting painting = AntzillaBursts.create(name, new Vec3(x, y, z), options.scale());
            return painting == null ? null : hang(level, painting);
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
        VfxCanvas canvas = hang(level, painting);
        FOLLOWING.put(entity, canvas);
        return canvas;
    }

    private static VfxCanvas hang(ClientLevel level, VfxPainting painting) {
        Minecraft.getInstance().particleEngine.add(new VfxCanvas(level, painting, VfxRenderType.SOFT));
        Minecraft.getInstance().particleEngine.add(new VfxCanvas(level, painting, VfxRenderType.GLOW));
        return new VfxCanvas(level, painting, VfxRenderType.SOLID);
    }

    @Override
    public void tick() {
        this.lastTick = this.level.getGameTime();
        if (this.layer == VfxRenderType.SOLID) {
            this.painting.tick();
        }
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
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        if (!this.painting.over()) {
            PEN.begin(this.level, consumer, camera, this.layer);
            this.painting.paint(PEN, partialTick);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return this.layer;
    }
}
