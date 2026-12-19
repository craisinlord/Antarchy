package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.king.KingCourt;
import com.craisinlord.antarchy.content.entity.king.KingHazardEntity;
import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.entity.king.KingShape;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KingHazardRenderer extends EntityRenderer<KingHazardEntity> {
    private static final ResourceLocation RING = Antarchy.id("textures/entity/king/ring.png");
    private static final ResourceLocation[] ICE = {block("packed_ice"), block("blue_ice")};
    private static final ResourceLocation MAGMA = block("magma");
    private static final ResourceLocation[] FLAMES = {block("fire_0"), block("fire_1")};
    private static final ResourceLocation[] GLIMMER_FLAMES = {block("soul_fire_0"), block("soul_fire_1")};
    private static final double BURNT = 6.0D;
    private static final double SKY = 46.0D;
    private static final double ARM_UP = 0.4D;
    private static final double CROWN_TALL = 1.4D;
    private static final float CROWN_SIZE = 2.6F;
    private static final double CROWNS_FLY = 0.7D;
    private static final double BANNER_TOP = 6.4D;
    private static final double CAGE = 15.0D;
    private static final double DEEPEST = 8.0D;
    private static final double LOW_TOP = 12.0D;
    private static final double LEAN = 12.0D;
    private static final double SPREAD = 24.0D;
    private static final double KING_REACH = 40.0D;
    private static final double FIRE_REACH = 90.0D;
    private static final double WALL_REACH = 100.0D;

    private final Map<KingHazardEntity, Floor> floors = new WeakHashMap<>();

    public KingHazardRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    private static ResourceLocation block(String name) {
        return new ResourceLocation("block/" + name);
    }

    @Override
    public boolean shouldRender(KingHazardEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(reach(entity));
    }

    private static AABB reach(KingHazardEntity entity) {
        KingShape shape = entity.shape();
        Vec3 at = entity.position();
        boolean low = shape instanceof KingShape.Patch || shape instanceof KingShape.Frost;
        AABB reach = new AABB(at.x, at.y - DEEPEST, at.z, at.x, at.y + (low ? LOW_TOP : SKY + LEAN), at.z);
        if (shape instanceof KingShape.Patch) {
            return reach.inflate(KingShape.Patch.WIDE + LOW_TOP, 0.0D, KingShape.Patch.WIDE + LOW_TOP);
        }
        if (shape instanceof KingShape.Frost) {
            return reach.inflate(KingShape.Frost.WIDE + LOW_TOP, 0.0D, KingShape.Frost.WIDE + LOW_TOP);
        }
        reach = reach.inflate(SPREAD, 0.0D, SPREAD);
        if (shape instanceof KingShape.Cage) {
            return reach;
        }
        if (shape instanceof KingShape.Star || shape instanceof KingShape.Chains) {
            KingEntity king = entity.king();
            return king == null ? reach : reach.minmax(king.getBoundingBox().inflate(KING_REACH));
        }
        double half = KingCourt.HALF + SPREAD;
        Vec3 court = entity.court();
        return reach.minmax(new AABB(court.x - half, at.y, court.z - half, court.x + half, at.y, court.z + half));
    }

    @Override
    public ResourceLocation getTextureLocation(KingHazardEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(KingHazardEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        float strength = entity.strength(time);
        if (strength <= 0.0F) {
            return;
        }
        Floor floor = this.floors.computeIfAbsent(entity, Floor::new);
        new Drawing(entity, floor, poseStack, buffers, time, partialTick, strength).draw(entity.shape());
    }

    private static final class Floor {
        private static final float UNKNOWN = Float.POSITIVE_INFINITY;
        private final Long2FloatOpenHashMap known = new Long2FloatOpenHashMap();
        private final List<Spot> spots = new ArrayList<>();
        private final int light;
        private Vec3 middle = Vec3.ZERO;
        private Vec3 court = Vec3.ZERO;
        private double reach = -1.0D;

        private Floor(KingHazardEntity entity) {
            this.known.defaultReturnValue(UNKNOWN);
            this.light = LevelRenderer.getLightColor(entity.level(), BlockPos.containing(entity.position()).above());
        }

        private float at(KingHazardEntity entity, int blockX, int blockZ) {
            long column = ChunkPos.asLong(blockX, blockZ);
            float height = this.known.get(column);
            if (height == UNKNOWN) {
                height = (float) (GroundSurface.height(entity.level(), blockX, blockZ, entity.getY()) - entity.getY());
                this.known.put(column, height);
            }
            return height;
        }

        private List<Spot> spots(KingHazardEntity entity, double most) {
            if (most > this.reach || !entity.position().equals(this.middle) || !entity.court().equals(this.court)) {
                this.middle = entity.position();
                this.court = entity.court();
                this.reach = most;
                this.gather(entity);
            }
            return this.spots;
        }

        private void gather(KingHazardEntity entity) {
            this.spots.clear();
            int middleX = Mth.floor(this.middle.x);
            int middleZ = Mth.floor(this.middle.z);
            int edge = Mth.ceil(this.reach) + 1;
            int fromX = Math.max(-edge, Mth.floor(this.court.x - KingCourt.HALF) - middleX - 1);
            int toX = Math.min(edge, Mth.ceil(this.court.x + KingCourt.HALF) - middleX + 1);
            int fromZ = Math.max(-edge, Mth.floor(this.court.z - KingCourt.HALF) - middleZ - 1);
            int toZ = Math.min(edge, Mth.ceil(this.court.z + KingCourt.HALF) - middleZ + 1);
            for (int dx = fromX; dx <= toX; dx++) {
                for (int dz = fromZ; dz <= toZ; dz++) {
                    double x = middleX + dx + 0.5D - this.middle.x;
                    double z = middleZ + dz + 0.5D - this.middle.z;
                    if (x * x + z * z <= this.reach * this.reach && entity.onCourt(x, z)) {
                        this.spots.add(new Spot(middleX + dx, middleZ + dz, x, z));
                    }
                }
            }
        }

        private float under(KingHazardEntity entity, double x, double z) {
            float height = this.at(entity, Mth.floor(entity.getX() + x), Mth.floor(entity.getZ() + z));
            return Float.isNaN(height) ? 0.0F : height;
        }
    }

    private static final class Spot {
        private final int blockX;
        private final int blockZ;
        private final double x;
        private final double z;
        private final double squared;
        private final double out;
        private final double random;
        private float floor = Floor.UNKNOWN;

        private Spot(int blockX, int blockZ, double x, double z) {
            this.blockX = blockX;
            this.blockZ = blockZ;
            this.x = x;
            this.z = z;
            this.squared = x * x + z * z;
            this.out = Math.hypot(x, z);
            this.random = hash(blockX, blockZ);
        }

        private static double hash(int x, int z) {
            int mixed = (x * 73856093 ^ z * 19349663) * 0x9E3779B9;
            return ((mixed ^ mixed >>> 15) & 0xFFFF) / 65536.0D;
        }
    }

    private interface Column {
        void draw(double x, float floor, double z, double random, double out);
    }

    private static final class Drawing {
        private final KingHazardEntity entity;
        private final Floor floor;
        private final PoseStack poseStack;
        private final MultiBufferSource buffers;
        private final double time;
        private final float partialTick;
        private float strength;
        private final double age;
        private final KingLightning lightning;

        private Drawing(KingHazardEntity entity, Floor floor, PoseStack poseStack, MultiBufferSource buffers, double time, float partialTick, float strength) {
            this.entity = entity;
            this.floor = floor;
            this.poseStack = poseStack;
            this.buffers = buffers;
            this.time = time;
            this.partialTick = partialTick;
            this.strength = strength;
            this.age = entity.age(time);
            this.lightning = new KingLightning(time, 0.0D);
        }

        private void draw(KingShape shape) {
            if (shape instanceof KingShape.Ring ring) {
                this.ring(ring);
            } else if (shape instanceof KingShape.Fire fire) {
                this.fire(fire);
            } else if (shape instanceof KingShape.Wall wall) {
                this.wall(wall);
            } else if (shape instanceof KingShape.Star star) {
                this.star(star);
            } else if (shape instanceof KingShape.Wheel wheel) {
                this.wheel(wheel);
            } else if (shape instanceof KingShape.Ranks ranks) {
                this.ranks(ranks);
            } else if (shape instanceof KingShape.Patch patch) {
                this.patch(patch);
            } else if (shape instanceof KingShape.Chains) {
                this.chains();
            } else if (shape instanceof KingShape.Cage) {
                this.cage();
            } else if (shape instanceof KingShape.Frost) {
                this.frost();
            }
            this.lightning.draw(this.poseStack.last(), this.buffers, KingLightning.glow(KingHead.CROWN, this.entity.glimmer()), this.strength);
        }

        private static TextureAtlasSprite sprite(ResourceLocation name) {
            return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(name);
        }

        private Pen pen(int light) {
            return new Pen(this.poseStack.last(), this.buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), light);
        }

        private KingSpikes spikes() {
            return new KingSpikes(this.poseStack.last(), this.buffers, this.floor.light);
        }

        private void columns(double from, double to, double most, Column column) {
            for (Spot spot : this.floor.spots(this.entity, most)) {
                if (spot.squared > to * to || from > 0.0D && spot.squared < from * from) {
                    continue;
                }
                if (spot.floor == Floor.UNKNOWN) {
                    spot.floor = this.floor.at(this.entity, spot.blockX, spot.blockZ);
                }
                if (!Float.isNaN(spot.floor)) {
                    column.draw(spot.x, spot.floor, spot.z, spot.random, spot.out);
                }
            }
        }

        private void ring(KingShape.Ring ring) {
            double radius = ring.radius(this.age);
            if (radius <= KingShape.Ring.INNERMOST || radius >= ring.reach) {
                return;
            }
            this.strength *= (float) Mth.clamp(Math.min(radius - KingShape.Ring.INNERMOST, (ring.reach - radius) / 3.0D), 0.0D, 1.0D);
            if (!ring.law) {
                this.glow(radius, KingLightning.glow(ring.head, this.entity.glimmer()));
            }
            switch (ring.head) {
                case ICE -> this.iceRing(ring, radius);
                case FIRE -> this.fireRing(ring, radius);
                case CROWN -> this.stormRing(radius);
            }
        }

        private void iceRing(KingShape.Ring ring, double radius) {
            Pen pen = this.pen(this.floor.light);
            TextureAtlasSprite[] ice = {sprite(ICE[0]), sprite(ICE[1])};
            this.columns(Math.max(0.0D, radius - 3.3D), radius + 1.2D, ring.reach + 1.2D, (x, floor, z, random, out) -> {
                double back = radius - out + (random - 0.5D) * 0.5D;
                if (back < -0.9D || back > 3.0D || ring.gap(Math.atan2(x, z), radius)) {
                    return;
                }
                double up = Math.abs(back) < 1.1D ? 0.38D : 0.04D;
                TextureAtlasSprite sprite = ice[random < 0.3D || this.entity.glimmer() ? 1 : 0];
                pen.top(sprite, x, floor + up, z);
                if (up > 0.1D) {
                    pen.sides(sprite, x, floor, z, up);
                }
            });
            KingSpikes spikes = this.spikes();
            double spacing = ring.law ? 1.7D : 2.4D;
            int count = Mth.ceil(ring.reach * Mth.TWO_PI / spacing);
            int every = 1;
            while (every * 2 < count && radius * Mth.TWO_PI * every / count < spacing * 0.75D) {
                every *= 2;
            }
            for (int i = 0; i < count; i += every) {
                double angle = Mth.TWO_PI * i / count;
                double x = Math.sin(angle) * radius;
                double z = Math.cos(angle) * radius;
                if (this.entity.onCourt(x, z) && !ring.gap(angle, radius)) {
                    double tall = ring.law ? 0.45D + KingLightning.random(i) * 0.22D : 0.3D;
                    spikes.put(x, this.floor.under(this.entity, x, z) + 0.3D, z, ring.law ? 0.62D : 0.5D, tall * this.strength);
                }
            }
        }

        private void fireRing(KingShape.Ring ring, double radius) {
            Pen pen = this.pen(LightTexture.FULL_BRIGHT);
            TextureAtlasSprite magma = sprite(MAGMA);
            TextureAtlasSprite[] flames = this.flames();
            this.columns(Math.max(0.0D, radius - 1.6D), radius + 1.0D, ring.reach + 1.0D, (x, floor, z, random, out) -> {
                pen.top(magma, x, floor + 0.04D, z);
                if (random < 0.6D && Math.abs(out - radius) < 1.0D) {
                    pen.flame(flames[random < 0.3D ? 0 : 1], x, floor, z, 0.5D, (0.6D + random * 0.5D) * this.strength);
                }
            });
        }

        private void stormRing(double radius) {
            int count = Mth.clamp((int) (radius * 1.1D), 6, 26);
            for (int i = 0; i < count; i++) {
                double a = Mth.TWO_PI * i / count;
                double b = Mth.TWO_PI * (i + 1) / count;
                Vec3 from = new Vec3(Math.sin(a) * radius, 0.3D, Math.cos(a) * radius);
                Vec3 to = new Vec3(Math.sin(b) * radius, 0.3D, Math.cos(b) * radius);
                if (this.entity.onCourt(from.x, from.z) && this.entity.onCourt(to.x, to.z)) {
                    this.lightning.zap(from, to, 0.16D, 0.45D, 0.0D, i);
                }
            }
        }

        private void glow(double radius, float[] colour) {
            VertexConsumer buffer = this.buffers.getBuffer(RenderType.eyes(RING));
            PoseStack.Pose pose = this.poseStack.last();
            int pieces = 96;
            for (int i = 0; i < pieces; i++) {
                double a = Mth.TWO_PI * i / pieces;
                double b = Mth.TWO_PI * (i + 1) / pieces;
                double middle = (a + b) * 0.5D;
                if (!this.entity.onCourt(Math.sin(middle) * radius, Math.cos(middle) * radius)) {
                    continue;
                }
                float y = this.floor.under(this.entity, Math.sin(middle) * radius, Math.cos(middle) * radius) + 0.15F;
                double[][] corners = {{a, 1.07D, 0.5D}, {b, 1.07D, 0.5D}, {b, 0.8D, 0.374D}, {a, 0.8D, 0.374D}};
                for (double[] corner : corners) {
                    double sin = Math.sin(corner[0]);
                    double cos = Math.cos(corner[0]);
                    buffer.vertex(pose.pose(), (float) (sin * corner[1] * radius), y, (float) (cos * corner[1] * radius))
                            .color(colour[0] * this.strength, colour[1] * this.strength, colour[2] * this.strength, 1.0F)
                            .uv((float) (0.5D + sin * corner[2]), (float) (0.5D + cos * corner[2]))
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
                }
            }
        }

        private TextureAtlasSprite[] flames() {
            ResourceLocation[] names = this.entity.glimmer() ? GLIMMER_FLAMES : FLAMES;
            return new TextureAtlasSprite[]{sprite(names[0]), sprite(names[1])};
        }

        private void fire(KingShape.Fire fire) {
            double radius = fire.radius(this.age);
            Pen pen = this.pen(LightTexture.FULL_BRIGHT);
            TextureAtlasSprite magma = sprite(MAGMA);
            TextureAtlasSprite[] flames = this.flames();
            this.columns(radius - 0.7D, FIRE_REACH, FIRE_REACH, (x, floor, z, random, out) -> {
                double past = out - radius + random * 1.4D - 0.7D;
                if (past <= 0.0D || random > this.strength) {
                    return;
                }
                pen.top(magma, x, floor + 0.04D, z);
                if (past < 1.6D ? random < 0.55D : random < 0.05D) {
                    pen.flame(flames[(int) (random * 997.0D) & 1], x, floor, z, 0.5D, 0.9D + random);
                }
            });
        }

        private void wall(KingShape.Wall wall) {
            Pen pen = this.pen(LightTexture.FULL_BRIGHT);
            TextureAtlasSprite magma = sprite(MAGMA);
            TextureAtlasSprite[] flames = this.flames();
            for (int i = 0; i < wall.waves.length; i++) {
                double edge = wall.edge(i, this.age);
                if (edge < 0.0D || edge > 112.0D) {
                    continue;
                }
                this.columns(0.0D, WALL_REACH, WALL_REACH, (x, floor, z, random, out) -> {
                    double behind = edge - wall.along(x, z);
                    if (behind < -1.5D || behind > BURNT || wall.sheltered(x, z)) {
                        return;
                    }
                    pen.top(magma, x, floor + 0.04D, z);
                    if (behind > 2.0D) {
                        if (random < 0.12D) {
                            pen.flame(flames[0], x, floor, z, 0.5D, 1.2D);
                        }
                        return;
                    }
                    double size = 1.1D + random * 0.5D;
                    for (int layer = 0; layer < 4; layer++) {
                        double sway = Math.sin(this.time * 0.9D + random * 40.0D + layer * 2.0D) * 0.35D * layer;
                        if (KingLightning.random(random * 999.0D + layer) > layer * 0.22D) {
                            pen.flame(flames[layer + (random < 0.5D ? 0 : 1) & 1], x + sway, floor + layer * 1.6D, z - sway, size * 0.7D, size * 1.7D);
                        }
                    }
                });
            }
        }

        private void star(KingShape.Star star) {
            Vec3 hand = this.throat(KingHead.CROWN);
            Vec3[] crowns = new Vec3[KingShape.Star.CROWNS];
            for (int i = 0; i < crowns.length; i++) {
                Vec3 rests = star.crown(i, this.age);
                double flown = Mth.clamp((this.age - i * 0.06D) / CROWNS_FLY, 0.0D, 1.0D);
                double floats = this.floor.under(this.entity, rests.x, rests.z) + CROWN_TALL + Math.sin(this.age * 3.0D + i) * 0.25D;
                crowns[i] = new Vec3(rests.x, floats, rests.z);
                Vec3 at = flown < 1.0D ? hand.lerp(crowns[i], flown).add(0.0D, Math.sin(flown * Math.PI) * 9.0D, 0.0D) : crowns[i];
                this.crown(at, this.age * 2.5D + i);
            }
            for (int i = 0; i < star.links(); i++) {
                KingShape.Star.Link link = star.link(i);
                Vec3 from = crowns[link.from()];
                Vec3 to = crowns[link.to()];
                if (this.age > link.on() && this.age < link.off()) {
                    this.lightning.zap(from, to, 0.34D, 0.8D, 0.8D, i);
                } else if (this.age > 0.9D && this.age < link.on() && link.on() - this.age < 0.85D && this.lightning.flickers(i, 0.5D)) {
                    this.lightning.zap(from, to, 0.06D, 1.1D, 0.0D, i);
                }
            }
            for (int i = 0; i < star.rounds; i++) {
                double left = star.heart(i) - this.age;
                if (left > 0.0D && left < KingShape.Star.GATHERS) {
                    double share = 1.0D - left / KingShape.Star.GATHERS;
                    this.glow(KingShape.Star.HEART * (1.5D - share * 0.5D), KingLightning.glow(KingHead.CROWN, this.entity.glimmer()));
                    for (int k = 0; k < 6; k++) {
                        if (this.lightning.flickers(k + 60, 0.15D + share * 0.5D)) {
                            double angle = KingLightning.random(k + Math.floor(this.age * 20.0D)) * Mth.TWO_PI;
                            Vec3 at = new Vec3(Math.sin(angle) * 3.4D, 0.1D, Math.cos(angle) * 3.4D);
                            this.lightning.zap(at, at.add(0.0D, 1.5D + share * 3.0D, 0.0D), 0.1D, 0.4D, 0.0D, k);
                        }
                    }
                } else if (left <= 0.0D && left > -0.26D) {
                    this.lightning.zap(new Vec3(5.0D, SKY, -4.0D), Vec3.ZERO, 1.2D * Math.sqrt(1.0D + left / 0.26D), 2.6D, 1.4D, 90 + i);
                }
            }
        }

        private void crown(Vec3 at, double spin) {
            float size = CROWN_SIZE * this.strength;
            this.poseStack.pushPose();
            this.poseStack.translate(at.x, at.y, at.z);
            this.poseStack.mulPose(Axis.YP.rotation((float) spin));
            this.poseStack.scale(size, size, size);
            this.poseStack.translate(-0.5F, 0.0F, -0.5F);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(AntarchyObjects.FALLEN_KING_CROWN_BLOCK.get().defaultBlockState(), this.poseStack,
                    this.buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            this.poseStack.popPose();
        }

        private void wheel(KingShape.Wheel wheel) {
            Vec3 hub = new Vec3(0.0D, 5.0D, 0.0D);
            boolean turning = this.age >= KingShape.Wheel.WARM;
            if (turning) {
                this.lightning.zap(new Vec3(0.0D, SKY, 0.0D), hub, 0.55D, 3.0D, 1.2D, 70);
                this.lightning.zap(hub, Vec3.ZERO, 0.8D, 0.8D, 0.0D, 71);
            }
            for (int i = 0; i < KingShape.Wheel.ARMS; i++) {
                double angle = wheel.angle(this.age) + Mth.TWO_PI * i / KingShape.Wheel.ARMS;
                double x = Math.sin(angle);
                double z = Math.cos(angle);
                double far = 10.0D;
                while (far < 60.0D && this.entity.onCourt(x * far, z * far)) {
                    far += 1.0D;
                }
                Vec3 end = new Vec3(x * far, this.floor.under(this.entity, x * (far - 1.0D), z * (far - 1.0D)) + ARM_UP, z * far);
                if (!turning) {
                    if (this.lightning.flickers(i, 0.6D)) {
                        this.lightning.zap(new Vec3(0.0D, ARM_UP, 0.0D), end, 0.07D, 0.6D, 0.0D, i);
                    }
                    continue;
                }
                this.lightning.zap(new Vec3(0.0D, ARM_UP, 0.0D), end, 0.42D, 0.5D, 0.0D, i);
                this.lightning.zap(new Vec3(0.0D, ARM_UP, 0.0D), end, 0.24D, 0.7D, 0.0D, i + 5);
            }
        }

        private void ranks(KingShape.Ranks ranks) {
            for (int row = 0; row < ranks.gaps.length; row++) {
                double left = ranks.falls(row) - this.age;
                if (left > KingShape.Ranks.SHOWS || left < -0.26D) {
                    continue;
                }
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 last = null;
                    int shape = row * 40 + (side + 1) * 10;
                    for (double across = ranks.gaps[row] + side * KingShape.Ranks.GAP; Math.abs(across) <= 36.0D; across += side * 4.5D) {
                        shape++;
                        Vec3 at = ranks.at(row, across);
                        if (!this.entity.onCourt(at.x, at.z)) {
                            last = null;
                            continue;
                        }
                        at = at.add(0.0D, this.floor.under(this.entity, at.x, at.z) + 0.2D, 0.0D);
                        if (left > 0.0D) {
                            if (this.lightning.flickers(shape, 0.25D + 0.5D * (1.0D - left))) {
                                this.lightning.zap(at, at.add(0.0D, 2.5D, 0.0D), 0.1D, 0.5D, 0.0D, shape);
                            }
                        } else {
                            double fades = Math.sqrt(1.0D + left / 0.26D);
                            Vec3 sky = at.add(KingLightning.random(shape) * 14.0D - 7.0D, SKY, KingLightning.random(shape + 0.5D) * 14.0D - 7.0D);
                            this.lightning.zap(sky, at, 0.4D * fades, 2.4D, 0.8D, shape);
                            if (last != null) {
                                this.lightning.zap(last, at, 0.2D * fades, 1.2D, 0.0D, shape + 500);
                            }
                        }
                        last = at;
                    }
                }
            }
        }

        private void patch(KingShape.Patch patch) {
            double grown = Math.min(1.0D, this.age * 8.0D) * this.strength;
            Pen pen = this.pen(patch.ice ? this.floor.light : LightTexture.FULL_BRIGHT);
            TextureAtlasSprite ground = sprite(patch.ice ? ICE[0] : MAGMA);
            TextureAtlasSprite[] flames = this.flames();
            this.columns(0.0D, KingShape.Patch.WIDE, KingShape.Patch.WIDE, (x, floor, z, random, out) -> {
                pen.top(ground, x, floor + 0.04D, z);
                if (!patch.ice && random < 0.65D) {
                    pen.flame(flames[random < 0.3D ? 0 : 1], x, floor, z, 0.5D, (0.7D + random) * grown);
                }
            });
            if (patch.ice) {
                KingSpikes spikes = this.spikes();
                for (int i = 0; i < 7; i++) {
                    double angle = Mth.TWO_PI * i / 6.0D + this.entity.getX();
                    double out = i == 0 ? 0.0D : KingShape.Patch.WIDE * 0.68D;
                    double x = Math.sin(angle) * out;
                    double z = Math.cos(angle) * out;
                    spikes.put(x, this.floor.under(this.entity, x, z), z, 0.62D, (0.25D + KingLightning.random(i) * 0.2D) * grown);
                }
            }
        }

        private void chains() {
            KingEntity king = this.entity.king();
            if (king == null) {
                return;
            }
            for (KingHead head : KingHead.values()) {
                if (!king.broken(head)) {
                    this.lightning.zap(new Vec3(0.0D, BANNER_TOP, 0.0D), this.throat(head), 0.22D, 0.9D, 0.0D, head.ordinal());
                }
            }
        }

        private void cage() {
            for (int i = 0; i < 8; i++) {
                if (this.lightning.flickers(i, 0.55D)) {
                    double angle = Mth.TWO_PI * i / 8.0D;
                    Vec3 top = new Vec3(Math.sin(angle + 0.3D) * (CAGE - 2.0D), 22.0D, Math.cos(angle + 0.3D) * (CAGE - 2.0D));
                    this.lightning.zap(new Vec3(Math.sin(angle) * CAGE, 0.0D, Math.cos(angle) * CAGE), top, 0.2D, 1.5D, 0.4D, i);
                }
            }
        }

        private void frost() {
            KingSpikes spikes = this.spikes();
            double grown = Math.min(1.0D, this.age * 4.0D) * this.strength;
            for (int i = 0; i < 30; i++) {
                double angle = Mth.TWO_PI * i / 30.0D;
                double x = Math.sin(angle) * KingShape.Frost.WIDE;
                double z = Math.cos(angle) * KingShape.Frost.WIDE;
                spikes.put(x, this.floor.under(this.entity, x, z), z, 0.65D, (0.55D + KingLightning.random(i) * 0.3D) * grown);
            }
        }

        private Vec3 throat(KingHead head) {
            KingEntity king = this.entity.king();
            if (king == null) {
                return new Vec3(0.0D, 12.0D, 0.0D);
            }
            Vec3 throat = KingRenderer.throat(king, head, this.time);
            return (throat == null ? king.getPosition(this.partialTick).add(0.0D, 12.0D, 0.0D) : throat).subtract(this.entity.position());
        }
    }

    private record Pen(PoseStack.Pose pose, VertexConsumer buffer, int light) {
        private void top(TextureAtlasSprite sprite, double x, double y, double z) {
            this.corner(x - 0.5D, y, z - 0.5D, sprite.getU0(), sprite.getV0(), 1.0F);
            this.corner(x - 0.5D, y, z + 0.5D, sprite.getU0(), sprite.getV1(), 1.0F);
            this.corner(x + 0.5D, y, z + 0.5D, sprite.getU1(), sprite.getV1(), 1.0F);
            this.corner(x + 0.5D, y, z - 0.5D, sprite.getU1(), sprite.getV0(), 1.0F);
        }

        private void sides(TextureAtlasSprite sprite, double x, double y, double z, double height) {
            float top = sprite.getV((float) (1.0D - height));
            this.sheet(sprite, x - 0.5D, z - 0.5D, x + 0.5D, z - 0.5D, y, height, top, 0.8F);
            this.sheet(sprite, x - 0.5D, z + 0.5D, x + 0.5D, z + 0.5D, y, height, top, 0.8F);
            this.sheet(sprite, x - 0.5D, z - 0.5D, x - 0.5D, z + 0.5D, y, height, top, 0.65F);
            this.sheet(sprite, x + 0.5D, z - 0.5D, x + 0.5D, z + 0.5D, y, height, top, 0.65F);
        }

        private void flame(TextureAtlasSprite sprite, double x, double y, double z, double half, double tall) {
            this.sheet(sprite, x - half, z - half, x + half, z + half, y, tall, sprite.getV0(), 1.0F);
            this.sheet(sprite, x - half, z + half, x + half, z - half, y, tall, sprite.getV0(), 1.0F);
        }

        private void sheet(TextureAtlasSprite sprite, double ax, double az, double bx, double bz, double y, double tall, float top, float shade) {
            this.corner(ax, y, az, sprite.getU0(), sprite.getV1(), shade);
            this.corner(bx, y, bz, sprite.getU1(), sprite.getV1(), shade);
            this.corner(bx, y + tall, bz, sprite.getU1(), top, shade);
            this.corner(ax, y + tall, az, sprite.getU0(), top, shade);
        }

        private void corner(double x, double y, double z, float u, float v, float shade) {
            this.buffer.vertex(this.pose.pose(), (float) x, (float) y, (float) z).color(shade, shade, shade, 1.0F).uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(this.light).normal(this.pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
        }
    }
}
