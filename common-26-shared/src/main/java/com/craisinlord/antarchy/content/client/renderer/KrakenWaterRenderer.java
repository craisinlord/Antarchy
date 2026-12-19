package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.craisinlord.antarchy.content.entity.kraken.KrakenWater;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

final class KrakenWaterRenderer {
    private static final Identifier STILL = Identifier.withDefaultNamespace("block/water_still");
    private static final Identifier FLOWING = Identifier.withDefaultNamespace("block/water_flow");
    private static final int RIM = 0xB4DCFF;
    private static final int POOL_ALPHA = 170;
    private static final int CLEAR_ALPHA = 40;
    private static final float CLEAR_RIM = 0.12F;
    private static final float DARKEST = 0.25F;
    private static final float RIM_TINT = 0.35F;
    private static final float RIM_OPACITY = 0.3F;
    private static final int RIM_GLOW = 6;
    private static final float SURFACE = 0.875F;
    private static final double SHOWN = 0.01D;
    private static final int GROWTH_STEPS = 32;
    private static final long RELIGHT_TICKS = 40L;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Map<KrakenEntity, Cache> CACHES = new WeakHashMap<>();

    private KrakenWaterRenderer() {
    }

    @Nullable
    static Frame extract(KrakenEntity kraken, float partialTick) {
        KrakenWater water = kraken.water();
        if (water.isEmpty()) {
            CACHES.remove(kraken);
            return null;
        }
        ClientLevel level = (ClientLevel) kraken.level();
        double time = BossClock.renderTime(partialTick);
        long now = (long) Math.floor(time);
        Vec3 origin = new Vec3(Mth.lerp(partialTick, kraken.xo, kraken.getX()), Mth.lerp(partialTick, kraken.yo, kraken.getY()), Mth.lerp(partialTick, kraken.zo, kraken.getZ()));
        int tint = BiomeColors.getAverageWaterColor(level, BlockPos.containing(origin)) & 0xFFFFFF;
        Cache cache = CACHES.computeIfAbsent(kraken, key -> new Cache());
        long bodyKey = bodyKey(water, now);
        if (cache.body == null || cache.bodyKey != bodyKey || now - cache.bodyBuilt >= RELIGHT_TICKS || now < cache.bodyBuilt) {
            cache.body = Mesh.build(level, bodyCells(level, water, now));
            cache.bodyKey = bodyKey;
            cache.bodyBuilt = now;
        }
        AABB bounds = water.bounds().inflate(1.0D);
        float daylight = level.environmentAttributes().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR, origin);
        KrakenWater.Whirl whirl = water.whirl();
        if (whirl == null) {
            cache.wall = null;
            return new Frame(cache.body, null, 0.0D, origin, tint, bounds, water, now, daylight);
        }
        double strength = whirl.strength(now);
        if (strength <= SHOWN) {
            return new Frame(cache.body, null, 0.0D, origin, tint, bounds, water, now, daylight);
        }
        long wallKey = Math.round(strength * GROWTH_STEPS) * 31L + Double.hashCode(whirl.center.x) * 17L + Double.hashCode(whirl.center.z);
        if (cache.wall == null || cache.wallKey != wallKey || now - cache.wallBuilt >= RELIGHT_TICKS || now < cache.wallBuilt) {
            cache.wall = Mesh.build(level, wallCells(level, whirl, strength));
            cache.wallKey = wallKey;
            cache.wallBuilt = now;
        }
        return new Frame(cache.body, cache.wall, strength, origin, tint, bounds, water, now, daylight);
    }

    static void submit(Frame frame, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 eye = camera.pos;
        boolean inside = frame.water.swimmable(eye.x, eye.y, eye.z, frame.now);
        int alpha = inside ? CLEAR_ALPHA : POOL_ALPHA;
        Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(camera.orientation);
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite still = atlas.getSprite(STILL);
        TextureAtlasSprite flowing = atlas.getSprite(FLOWING);
        RenderType type = inside ? RenderTypes.entityTranslucentEmissive(TextureAtlas.LOCATION_BLOCKS) : RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            Painter painter = new Painter(pose, buffer, frame.origin, eye, look, still, flowing, frame.tint, inside, frame.daylight);
            painter.draw(frame.body, alpha);
            if (frame.wall != null) {
                painter.draw(frame.wall, (int) (alpha * frame.wallStrength));
            }
        });
    }

    private static long bodyKey(KrakenWater water, long now) {
        long key = water.pools().size() * 7919L + water.streams().size() * 104729L + water.spouts().size() * 1299709L;
        for (KrakenWater.Pool pool : water.pools()) {
            key = (key * 31L + pool.center.hashCode()) * 31L + Math.round(pool.fill(now) * GROWTH_STEPS);
        }
        for (KrakenWater.Spout spout : water.spouts()) {
            key = key * 31L + Math.round(spout.growth.fill(now) * GROWTH_STEPS);
        }
        KrakenWater.Swell swell = water.swell();
        if (swell != null) {
            key = key * 31L + Math.round(swell.heightAt(now) * 4.0D);
        }
        return key;
    }

    private static LongOpenHashSet bodyCells(Level level, KrakenWater water, long now) {
        LongOpenHashSet cells = new LongOpenHashSet();
        List<KrakenWater.Pool> pools = water.pools();
        for (KrakenWater.Pool pool : pools) {
            double fill = pool.fill(now);
            if (fill > SHOWN) {
                pool(cells, pool.center, pool.width * fill, pool.depth * fill);
            }
        }
        for (KrakenWater.Stream stream : water.streams()) {
            if (stream.from() >= pools.size() || stream.to() >= pools.size()) {
                continue;
            }
            KrakenWater.Pool from = pools.get(stream.from());
            KrakenWater.Pool to = pools.get(stream.to());
            double fill = Math.min(from.fill(now), to.fill(now));
            if (fill > SHOWN) {
                stream(cells, from.center, to.center, KrakenWater.STREAM_RADIUS * fill);
            }
        }
        for (KrakenWater.Spout spout : water.spouts()) {
            double fill = spout.growth.fill(now);
            if (fill > SHOWN) {
                column(level, cells, spout.x, spout.z, KrakenWater.SPOUT_RADIUS, spout.bottom, Mth.lerp(fill, spout.bottom, spout.top));
            }
        }
        KrakenWater.Swell swell = water.swell();
        double heave = swell == null ? 0.0D : swell.heightAt(now);
        if (heave > 0.3D) {
            mound(level, cells, swell.center, swell.radius, heave);
        }
        return cells;
    }

    private static void mound(Level level, LongOpenHashSet cells, Vec3 center, double radius, double height) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(center.x - radius); x <= Mth.floor(center.x + radius); x++) {
            double dx = (x + 0.5D - center.x) / radius;
            for (int z = Mth.floor(center.z - radius); z <= Mth.floor(center.z + radius); z++) {
                double dz = (z + 0.5D - center.z) / radius;
                double flat = dx * dx + dz * dz;
                if (flat >= 1.0D) {
                    continue;
                }
                double top = center.y + height * Math.sqrt(1.0D - flat);
                for (int y = Mth.floor(center.y); y + 0.5D <= top; y++) {
                    if (!level.getFluidState(pos.set(x, y, z)).is(FluidTags.WATER)) {
                        cells.add(BlockPos.asLong(x, y, z));
                    }
                }
            }
        }
    }

    private static void pool(LongOpenHashSet cells, Vec3 center, double width, double depth) {
        for (int x = Mth.floor(center.x - width); x <= Mth.floor(center.x + width); x++) {
            double dx = (x + 0.5D - center.x) / width;
            for (int z = Mth.floor(center.z - width); z <= Mth.floor(center.z + width); z++) {
                double dz = (z + 0.5D - center.z) / width;
                double flat = dx * dx + dz * dz;
                if (flat >= 1.0D) {
                    continue;
                }
                for (int y = Mth.floor(center.y - depth); y <= Mth.floor(center.y + depth); y++) {
                    double dy = (y + 0.5D - center.y) / depth;
                    if (flat + dy * dy < 1.0D) {
                        cells.add(BlockPos.asLong(x, y, z));
                    }
                }
            }
        }
    }

    private static void stream(LongOpenHashSet cells, Vec3 from, Vec3 to, double radius) {
        Vec3 axis = to.subtract(from);
        double length = axis.lengthSqr();
        for (int x = Mth.floor(Math.min(from.x, to.x) - radius); x <= Mth.floor(Math.max(from.x, to.x) + radius); x++) {
            for (int y = Mth.floor(Math.min(from.y, to.y) - radius); y <= Mth.floor(Math.max(from.y, to.y) + radius); y++) {
                for (int z = Mth.floor(Math.min(from.z, to.z) - radius); z <= Mth.floor(Math.max(from.z, to.z) + radius); z++) {
                    double px = x + 0.5D - from.x;
                    double py = y + 0.5D - from.y;
                    double pz = z + 0.5D - from.z;
                    double t = length < 1.0E-6D ? 0.0D : Math.clamp((px * axis.x + py * axis.y + pz * axis.z) / length, 0.0D, 1.0D);
                    double ox = px - axis.x * t;
                    double oy = py - axis.y * t;
                    double oz = pz - axis.z * t;
                    if (ox * ox + oy * oy + oz * oz < radius * radius) {
                        cells.add(BlockPos.asLong(x, y, z));
                    }
                }
            }
        }
    }

    private static void column(Level level, LongOpenHashSet cells, double cx, double cz, double radius, double bottom, double top) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(cx - radius); x <= Mth.floor(cx + radius); x++) {
            for (int z = Mth.floor(cz - radius); z <= Mth.floor(cz + radius); z++) {
                double dx = x + 0.5D - cx;
                double dz = z + 0.5D - cz;
                if (dx * dx + dz * dz >= radius * radius) {
                    continue;
                }
                for (int y = Mth.floor(bottom); y <= Mth.floor(top); y++) {
                    double cy = y + 0.5D;
                    if (cy >= bottom && cy <= top && !level.getFluidState(pos.set(x, y, z)).is(FluidTags.WATER)) {
                        cells.add(BlockPos.asLong(x, y, z));
                    }
                }
            }
        }
    }

    private static LongOpenHashSet wallCells(Level level, KrakenWater.Whirl whirl, double strength) {
        LongOpenHashSet cells = new LongOpenHashSet();
        Vec3 center = whirl.center;
        double height = KrakenWater.Whirl.WALL_HEIGHT * strength;
        double spread = Math.max(1.0D, height);
        double reach = whirl.wall * 1.3D + 1.0D;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(center.y - 1.0D); y <= Mth.floor(center.y - 1.0D + height); y++) {
            double cy = y + 0.5D;
            if (cy > center.y - 1.0D + height) {
                continue;
            }
            double ring = whirl.wall * (1.0D + KrakenWater.Whirl.FLARE * (cy - center.y) / spread);
            double inner = ring - 0.5D;
            double outer = ring + 0.5D;
            for (int x = Mth.floor(center.x - reach); x <= Mth.floor(center.x + reach); x++) {
                double dx = x + 0.5D - center.x;
                double outerDz = Math.sqrt(Math.max(0.0D, outer * outer - dx * dx));
                double innerDz = inner > 0.0D && inner * inner - dx * dx > 0.0D ? Math.sqrt(inner * inner - dx * dx) : 0.0D;
                int zFrom = Math.max(Mth.floor(center.z - reach), Mth.floor(center.z - 0.5D - outerDz) - 1);
                int zTo = Math.min(Mth.floor(center.z + reach), Mth.floor(center.z - 0.5D + outerDz) + 1);
                int holeFrom = Mth.floor(center.z - 0.5D - innerDz) + 2;
                int holeTo = Mth.floor(center.z - 0.5D + innerDz) - 1;
                for (int z = zFrom; z <= zTo; z++) {
                    if (z >= holeFrom && z <= holeTo) {
                        z = holeTo;
                        continue;
                    }
                    double dz = z + 0.5D - center.z;
                    double off = Math.sqrt(dx * dx + dz * dz) - ring;
                    if (off >= -0.5D && off < 0.5D && !level.getFluidState(pos.set(x, y, z)).is(FluidTags.WATER)) {
                        cells.add(BlockPos.asLong(x, y, z));
                    }
                }
            }
        }
        return cells;
    }

    record Frame(Mesh body, @Nullable Mesh wall, double wallStrength, Vec3 origin, int tint, AABB bounds, KrakenWater water, long now, float daylight) {
    }

    private static final class Cache {
        private Mesh body;
        private long bodyKey;
        private long bodyBuilt;
        private Mesh wall;
        private long wallKey;
        private long wallBuilt;
    }

    static final class Mesh {
        private static final int STRIDE = 6;
        private static final int CAPPED = 1;

        private final IntArrayList faces;

        private Mesh(IntArrayList faces) {
            this.faces = faces;
        }

        private static Mesh build(ClientLevel level, LongOpenHashSet cells) {
            IntArrayList faces = new IntArrayList();
            BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
            for (LongIterator it = cells.iterator(); it.hasNext(); ) {
                long key = it.nextLong();
                int x = BlockPos.getX(key);
                int y = BlockPos.getY(key);
                int z = BlockPos.getZ(key);
                boolean capped = !cells.contains(BlockPos.asLong(x, y + 1, z));
                for (Direction direction : DIRECTIONS) {
                    next.set(x + direction.getStepX(), y + direction.getStepY(), z + direction.getStepZ());
                    if (cells.contains(next.asLong()) || !level.isLoaded(next) || level.getFluidState(next).is(FluidTags.WATER)
                            || level.getBlockState(next).isSolidRender()) {
                        continue;
                    }
                    faces.add(x);
                    faces.add(y);
                    faces.add(z);
                    faces.add(direction.ordinal());
                    faces.add(capped ? CAPPED : 0);
                    faces.add(BlockLight.at(level, next));
                }
            }
            return new Mesh(faces);
        }
    }

    private static final class Painter {
        private final PoseStack.Pose pose;
        private final Matrix4fc matrix;
        private final VertexConsumer buffer;
        private final double ox;
        private final double oy;
        private final double oz;
        private final float eyeX;
        private final float eyeY;
        private final float eyeZ;
        private final Vector3f look;
        private final TextureAtlasSprite still;
        private final TextureAtlasSprite flowing;
        private final int water;
        private final boolean inside;
        private final float daylight;
        private int alpha;
        private int blockLight;
        private int skyLight;

        private Painter(PoseStack.Pose pose, VertexConsumer buffer, Vec3 origin, Vec3 camera, Vector3f look, TextureAtlasSprite still, TextureAtlasSprite flowing, int water, boolean inside, float daylight) {
            this.pose = pose;
            this.matrix = pose.pose();
            this.buffer = buffer;
            this.ox = origin.x;
            this.oy = origin.y;
            this.oz = origin.z;
            this.eyeX = (float) (camera.x - origin.x);
            this.eyeY = (float) (camera.y - origin.y);
            this.eyeZ = (float) (camera.z - origin.z);
            this.look = look;
            this.still = still;
            this.flowing = flowing;
            this.water = water;
            this.inside = inside;
            this.daylight = daylight;
        }

        private void draw(Mesh mesh, int alpha) {
            this.alpha = Math.clamp(alpha, 0, 255);
            int[] faces = mesh.faces.elements();
            for (int i = 0; i < mesh.faces.size(); i += Mesh.STRIDE) {
                if (this.behindCamera(faces[i], faces[i + 1], faces[i + 2])) {
                    continue;
                }
                int light = faces[i + 5];
                this.blockLight = LightCoordsUtil.block(light);
                this.skyLight = LightCoordsUtil.sky(light);
                this.face(faces[i], faces[i + 1], faces[i + 2], DIRECTIONS[faces[i + 3]], (faces[i + 4] & Mesh.CAPPED) != 0);
            }
        }

        private boolean behindCamera(int bx, int by, int bz) {
            double x = bx + 0.5D - this.ox - this.eyeX;
            double y = by + 0.5D - this.oy - this.eyeY;
            double z = bz + 0.5D - this.oz - this.eyeZ;
            return x * this.look.x() + y * this.look.y() + z * this.look.z() < -1.0D;
        }

        private void face(int bx, int by, int bz, Direction direction, boolean capped) {
            float x0 = (float) (bx - this.ox);
            float y0 = (float) (by - this.oy);
            float z0 = (float) (bz - this.oz);
            float x1 = x0 + 1.0F;
            float z1 = z0 + 1.0F;
            float top = capped ? SURFACE : 1.0F;
            float y1 = y0 + top;
            float nx = direction.getStepX();
            float ny = direction.getStepY();
            float nz = direction.getStepZ();
            switch (direction) {
                case UP -> {
                    float u0 = this.still.getU(0.0F);
                    float u1 = this.still.getU(1.0F);
                    float v0 = this.still.getV(0.0F);
                    float v1 = this.still.getV(1.0F);
                    this.vertex(x0, y1, z0, u0, v0, nx, ny, nz);
                    this.vertex(x0, y1, z1, u0, v1, nx, ny, nz);
                    this.vertex(x1, y1, z1, u1, v1, nx, ny, nz);
                    this.vertex(x1, y1, z0, u1, v0, nx, ny, nz);
                }
                case DOWN -> {
                    float u0 = this.still.getU(0.0F);
                    float u1 = this.still.getU(1.0F);
                    float v0 = this.still.getV(0.0F);
                    float v1 = this.still.getV(1.0F);
                    this.vertex(x0, y0, z0, u0, v0, nx, ny, nz);
                    this.vertex(x1, y0, z0, u1, v0, nx, ny, nz);
                    this.vertex(x1, y0, z1, u1, v1, nx, ny, nz);
                    this.vertex(x0, y0, z1, u0, v1, nx, ny, nz);
                }
                default -> {
                    float u0 = this.flowing.getU(0.0F);
                    float u1 = this.flowing.getU(0.5F);
                    float v0 = this.flowing.getV((1.0F - top) * 0.5F);
                    float v1 = this.flowing.getV(0.5F);
                    float ax = direction == Direction.EAST ? x1 : x0;
                    float az = direction == Direction.SOUTH ? z1 : z0;
                    if (direction == Direction.NORTH || direction == Direction.SOUTH) {
                        this.vertex(x0, y1, az, u0, v0, nx, ny, nz);
                        this.vertex(x0, y0, az, u0, v1, nx, ny, nz);
                        this.vertex(x1, y0, az, u1, v1, nx, ny, nz);
                        this.vertex(x1, y1, az, u1, v0, nx, ny, nz);
                    } else {
                        this.vertex(ax, y1, z0, u0, v0, nx, ny, nz);
                        this.vertex(ax, y0, z0, u0, v1, nx, ny, nz);
                        this.vertex(ax, y0, z1, u1, v1, nx, ny, nz);
                        this.vertex(ax, y1, z1, u1, v0, nx, ny, nz);
                    }
                }
            }
        }

        private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
            float vx = x - this.eyeX;
            float vy = y - this.eyeY;
            float vz = z - this.eyeZ;
            float distance = Mth.sqrt(vx * vx + vy * vy + vz * vz);
            float facing = distance < 1.0E-3F ? 1.0F : Math.abs(nx * vx + ny * vy + nz * vz) / distance;
            float rim = (1.0F - facing) * (1.0F - facing);
            float tint = rim * RIM_TINT;
            float lit = this.inside ? Math.max(DARKEST, Math.max(this.blockLight, this.skyLight * this.daylight) / 15.0F) : 1.0F;
            int colour = ARGB.color(
                    Math.clamp((int) (this.alpha + (255 - this.alpha) * rim * (this.inside ? CLEAR_RIM : RIM_OPACITY)), 0, 255),
                    (int) (Mth.lerp(tint, ARGB.red(this.water), ARGB.red(RIM)) * lit),
                    (int) (Mth.lerp(tint, ARGB.green(this.water), ARGB.green(RIM)) * lit),
                    (int) (Mth.lerp(tint, ARGB.blue(this.water), ARGB.blue(RIM)) * lit));
            int light = LightCoordsUtil.pack(Math.max(this.blockLight, Math.round(rim * RIM_GLOW)), this.skyLight);
            this.buffer.addVertex(this.matrix, x, y, z)
                    .setColor(colour)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(this.pose, nx, ny, nz);
        }
    }
}
