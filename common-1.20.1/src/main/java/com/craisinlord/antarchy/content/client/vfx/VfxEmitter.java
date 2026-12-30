package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.content.client.particle.GroundMistRenderType;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class VfxEmitter extends Particle implements VfxKeyed {
    private static final double STEP = 0.05D;
    private static final int LONGEST_TICKS = 20 * 30;
    private static final double BOX_PAD = 4.0D;
    private static final double BOUNCE_KEEP = 0.6D;
    private static final String ANTZILLA_PACK = "antzilla_death/";
    private static final double FEWER_PARTICLES = 0.5D;
    private static final Map<Integer, Set<VfxKeyed>> KEYED = new HashMap<>();

    private final VfxEffect fx;
    private final Quaterniond frame;
    private final double scale;
    private final int key;
    private final double share;
    private final double fat;
    private final double[] scope = new double[Molang.SLOTS];
    private final List<Bit> bits = new ArrayList<>();
    private final Long2DoubleMap floors = new Long2DoubleOpenHashMap();
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
    private final Vector3d toCam = new Vector3d();
    private final Vector3d right = new Vector3d();
    private final Vector3d upward = new Vector3d();
    private final Vector3d scratch = new Vector3d();
    private final float[] box = new float[4];
    private final float[] tint = new float[4];
    private double fadeTotal;
    private double fadeLeft = -1.0D;
    private double emitterAge;
    private double owed;
    private boolean burst;
    private boolean done;

    public static void clearClientCaches() {
        VfxEffect.clearCache();
        VfxTimeline.clearCache();
        KEYED.clear();
    }

    private static final Comparator<Bit> FARTHEST_FIRST = Comparator.comparingDouble(bit -> -bit.distance);

    private enum Space { WORLD, FREE, LOCAL }

    private static final class Bit {
        private final double[] scope;
        private final Space space;
        private final Vector3d base;
        private final Vector3d pos;
        private final Vector3d vel;
        private final double life;
        private double age;
        private double rot;
        private double rotRate;
        private double wx;
        private double wy;
        private double wz;
        private double ox;
        private double oy;
        private double oz;
        private int light;
        private double distance;
        private boolean dead;
        private boolean abovePlane;

        private Bit(double[] scope, Space space, Vector3d pos, Vector3d vel, double life) {
            this.scope = scope;
            this.space = space;
            this.base = new Vector3d(pos);
            this.pos = pos;
            this.vel = vel;
            this.life = life;
        }
    }

    VfxEmitter(ClientLevel level, double x, double y, double z, VfxEffect fx, VfxOptions options, double sizing, double share, double fat) {
        super(level, x, y, z);
        this.share = share;
        this.fat = fat;
        this.fx = fx;
        this.frame = new Quaterniond().rotateY(options.yaw() + Math.PI).rotateX(options.pitch());
        this.scale = options.scale() * sizing;
        this.key = options.key();
        this.hasPhysics = false;
        this.gravity = 0.0F;
        for (int i = 0; i < 4; i++) {
            this.scope[Molang.EMITTER_RANDOM_1 + i] = this.random.nextDouble();
        }
        this.scope[Molang.EMITTER_REACH] = options.reach();
        this.scope[Molang.EMITTER_LIFETIME] = Molang.eval(fx.active, this.scope);
        this.lifetime = LONGEST_TICKS;
        join(this.key, this);
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.finish();
            return;
        }
        if (this.fadeLeft >= 0.0D) {
            this.fadeLeft -= STEP;
            if (this.fadeLeft <= 0.0D) {
                this.finish();
                return;
            }
        }
        if (!this.done) {
            this.scope[Molang.EMITTER_AGE] = this.emitterAge;
            if (this.fx.burst != null && !this.burst) {
                this.burst = true;
                double wanted = Molang.eval(this.fx.burst, this.scope);
                int count = this.share == 1.0D ? (int) Math.round(wanted) : Math.max(1, (int) Math.round(wanted * this.share));
                for (int i = 0; i < count; i++) {
                    this.spawn();
                }
            }
            if (this.fx.rate != null && this.fx.maxParticles != null) {
                double rate = Molang.eval(this.fx.rate, this.scope);
                if (rate > 0.0D) {
                    this.owed += rate * STEP * this.share;
                    double due = Math.floor(this.owed);
                    this.owed -= due;
                    double capacity = Math.ceil(Molang.eval(this.fx.maxParticles, this.scope) * this.share);
                    int count = (int) Math.min(due, capacity - this.bits.size());
                    for (int i = 0; i < count; i++) {
                        this.spawn();
                    }
                }
            }
            this.emitterAge += STEP;
            if (this.emitterAge >= this.scope[Molang.EMITTER_LIFETIME]) {
                this.done = true;
            }
        }
        this.floors.clear();
        double minX = this.x;
        double minY = this.y;
        double minZ = this.z;
        double maxX = this.x;
        double maxY = this.y;
        double maxZ = this.z;
        double widest = 0.0D;
        Iterator<Bit> each = this.bits.iterator();
        while (each.hasNext()) {
            Bit bit = each.next();
            bit.ox = bit.wx;
            bit.oy = bit.wy;
            bit.oz = bit.wz;
            this.step(bit);
            if (bit.dead) {
                each.remove();
                continue;
            }
            minX = Math.min(minX, bit.wx);
            minY = Math.min(minY, bit.wy);
            minZ = Math.min(minZ, bit.wz);
            maxX = Math.max(maxX, bit.wx);
            maxY = Math.max(maxY, bit.wy);
            maxZ = Math.max(maxZ, bit.wz);
            widest = Math.max(widest, Math.max(Math.abs(Molang.eval(this.fx.size[0], bit.scope)), Math.abs(Molang.eval(this.fx.size[1], bit.scope))));
        }
        this.setBoundingBox(new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(BOX_PAD + widest * this.scale * this.fat));
        if (this.done && this.bits.isEmpty()) {
            this.finish();
        }
    }

    @Override
    public void moveTo(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void stop() {
        this.done = true;
    }

    @Override
    public void fade(double seconds) {
        this.done = true;
        if (this.fadeLeft < 0.0D || seconds < this.fadeLeft) {
            this.fadeTotal = Math.max(STEP, seconds);
            this.fadeLeft = this.fadeTotal;
        }
    }

    private void finish() {
        this.remove();
        leave(this.key, this);
    }

    private void spawn() {
        VfxEffect fx = this.fx;
        double[] scope = this.scope.clone();
        for (int i = 0; i < 4; i++) {
            scope[Molang.PARTICLE_RANDOM_1 + i] = this.random.nextDouble();
        }
        scope[Molang.PARTICLE_AGE] = 0.0D;
        Vector3d pos = vector(fx.offset, scope, new Vector3d()).mul(this.scale);
        Vector3d dir;
        if (fx.shape != VfxEffect.Shape.POINT) {
            double radius = Molang.eval(fx.radius, scope) * this.scale;
            Vector3d local;
            if (fx.shape == VfxEffect.Shape.SPHERE) {
                local = this.unit();
                if (!fx.surfaceOnly) {
                    local.mul(Math.cbrt(this.random.nextDouble()));
                }
                local.mul(radius);
            } else {
                Vector3d normal = fx.planeNormal == null ? new Vector3d(0.0D, 1.0D, 0.0D) : vector(fx.planeNormal, scope, new Vector3d()).normalize();
                Vector3d across = Math.abs(normal.y) < 0.9D ? new Vector3d(0.0D, 1.0D, 0.0D) : new Vector3d(1.0D, 0.0D, 0.0D);
                Vector3d t1 = normal.cross(across, new Vector3d()).normalize();
                Vector3d t2 = normal.cross(t1, new Vector3d());
                double turn = this.random.nextDouble() * Math.PI * 2.0D;
                double reach = fx.surfaceOnly ? radius : radius * Math.sqrt(this.random.nextDouble());
                local = t1.mul(Math.cos(turn) * reach).add(t2.mul(Math.sin(turn) * reach));
            }
            pos.add(local);
            dir = switch (fx.aim) {
                case INWARDS -> local.negate(new Vector3d()).normalize();
                case OUTWARDS -> local.normalize(new Vector3d());
                case CUSTOM -> vector(fx.aimDirection, scope, new Vector3d()).normalize();
            };
        } else {
            dir = fx.aim == VfxEffect.Aim.CUSTOM ? vector(fx.aimDirection, scope, new Vector3d()).normalize() : this.unit();
        }
        if (!dir.isFinite()) {
            dir.zero();
        }
        Vector3d vel = fx.velocity != null ? vector(fx.velocity, scope, new Vector3d()) : dir.mul(Molang.eval(fx.speed, scope));
        vel.mul(this.scale);
        double life = Molang.eval(fx.life, scope);
        scope[Molang.PARTICLE_LIFETIME] = life;
        Space space = !fx.localPosition ? Space.WORLD : !fx.localRotation ? Space.FREE : Space.LOCAL;
        if (space != Space.LOCAL) {
            this.frame.transform(pos);
            this.frame.transform(vel);
            if (space == Space.WORLD) {
                pos.add(this.x, this.y, this.z);
            }
        }
        Bit bit = new Bit(scope, space, pos, vel, life);
        bit.rot = fx.spin == null ? 0.0D : Molang.eval(fx.spin, scope);
        bit.rotRate = fx.spinRate == null ? 0.0D : Molang.eval(fx.spinRate, scope);
        this.place(bit);
        bit.ox = bit.wx;
        bit.oy = bit.wy;
        bit.oz = bit.wz;
        this.bits.add(bit);
    }

    private void step(Bit bit) {
        VfxEffect fx = this.fx;
        bit.age += STEP;
        double[] scope = bit.scope;
        scope[Molang.PARTICLE_AGE] = bit.age;
        scope[Molang.EMITTER_AGE] = this.emitterAge;
        if (fx.acceleration != null) {
            Vector3d push = vector(fx.acceleration, scope, this.scratch).mul(this.scale);
            if (bit.space != Space.LOCAL) {
                this.frame.transform(push);
            }
            double drag = Molang.eval(fx.drag, scope);
            bit.vel.add(push.sub(bit.vel.x * drag, bit.vel.y * drag, bit.vel.z * drag).mul(STEP));
            bit.rotRate += (Molang.eval(fx.spinAcceleration, scope) - bit.rotRate * Molang.eval(fx.spinDrag, scope)) * STEP;
        }
        bit.rot += bit.rotRate * STEP;
        if (fx.relative != null) {
            Vector3d moved = vector(fx.relative, scope, this.scratch).mul(this.scale);
            if (!fx.snowstorm) {
                moved.y = -moved.y;
            }
            if (bit.space != Space.LOCAL) {
                this.frame.transform(moved);
            }
            bit.pos.set(moved.add(bit.base));
        } else {
            bit.pos.fma(STEP, bit.vel);
        }
        if (fx.rotation != null) {
            bit.rot = Molang.eval(fx.rotation, scope);
        }
        this.place(bit);
        if (fx.collision != null && this.falling(bit) && Molang.eval(fx.collision.enabled(), scope) != 0.0D) {
            this.collide(bit, fx.collision);
        }
        if (fx.killPlane != null && this.crossedPlane(bit, fx.killPlane)) {
            bit.dead = true;
            return;
        }
        if (bit.age >= bit.life || fx.expire != null && Molang.eval(fx.expire, scope) != 0.0D) {
            bit.dead = true;
            return;
        }
        if (fx.snowstorm && !fx.lit) {
            bit.light = LightTexture.FULL_BRIGHT;
            return;
        }
        int light = LevelRenderer.getLightColor(this.level, this.probe.set(bit.wx, bit.wy, bit.wz));
        int above = LevelRenderer.getLightColor(this.level, this.probe.move(0, 1, 0));
        int least = fx.snowstorm ? VfxRenderType.DIMMEST : 0;
        bit.light = LightTexture.pack(Math.max(least, Math.max(LightTexture.block(light), LightTexture.block(above))),
                Math.max(LightTexture.sky(light), LightTexture.sky(above)));
    }

    private boolean crossedPlane(Bit bit, double[] plane) {
        Vector3d at = this.frame.transformInverse(this.scratch.set(bit.wx - this.x, bit.wy - this.y, bit.wz - this.z)).div(this.scale);
        boolean above = at.x * plane[0] + at.y * plane[1] + at.z * plane[2] + plane[3] > 0.0D;
        boolean crossed = bit.abovePlane && !above;
        bit.abovePlane = above;
        return crossed;
    }

    private boolean falling(Bit bit) {
        if (bit.space != Space.LOCAL) {
            return bit.vel.y < 0.0D;
        }
        return this.frame.transform(this.scratch.set(bit.vel)).y < 0.0D;
    }

    private void collide(Bit bit, VfxEffect.Collision collision) {
        this.probe.set(bit.wx, bit.wy, bit.wz);
        double top = this.floors.computeIfAbsent(this.probe.asLong(), at -> {
            VoxelShape shape = this.level.getBlockState(this.probe).getCollisionShape(this.level, this.probe);
            return shape.isEmpty() ? Double.NaN : this.probe.getY() + shape.max(Direction.Axis.Y);
        });
        if (Double.isNaN(top) || bit.wy > top) {
            return;
        }
        if (collision.expire()) {
            bit.dead = true;
        }
        Vector3d lift = new Vector3d(0.0D, top - bit.wy, 0.0D);
        Vector3d vel = new Vector3d(bit.vel);
        if (bit.space == Space.LOCAL) {
            this.frame.transform(vel);
        }
        vel.set(vel.x * BOUNCE_KEEP, -vel.y * collision.restitution(), vel.z * BOUNCE_KEEP);
        if (collision.restitution() == 0.0F) {
            vel.zero();
        }
        if (bit.space == Space.LOCAL) {
            this.frame.transformInverse(lift);
            this.frame.transformInverse(vel);
        }
        bit.pos.add(lift);
        bit.base.add(lift);
        bit.vel.set(vel);
        this.place(bit);
    }

    private void place(Bit bit) {
        Vector3d world = this.scratch.set(bit.pos);
        if (bit.space == Space.LOCAL) {
            this.frame.transform(world);
        }
        if (bit.space != Space.WORLD) {
            world.add(this.x, this.y, this.z);
        }
        bit.wx = world.x;
        bit.wy = world.y;
        bit.wz = world.z;
    }

    private static Vector3d vector(Molang.Expr[] exprs, double[] scope, Vector3d out) {
        return out.set(Molang.eval(exprs[0], scope), Molang.eval(exprs[1], scope), Molang.eval(exprs[2], scope));
    }

    private Vector3d unit() {
        double z = this.random.nextDouble() * 2.0D - 1.0D;
        double turn = this.random.nextDouble() * Math.PI * 2.0D;
        double ring = Math.sqrt(1.0D - z * z);
        return new Vector3d(ring * Math.cos(turn), z, ring * Math.sin(turn));
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        if (this.bits.isEmpty()) {
            return;
        }
        VfxEffect fx = this.fx;
        Vec3 eye = camera.getPosition();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        Vector3d camRight = new Vector3d(-left.x(), -left.y(), -left.z());
        Vector3d camUp = new Vector3d(up.x(), up.y(), up.z());
        if (fx.renderType != VfxRenderType.GLOW) {
            for (Bit bit : this.bits) {
                bit.distance = eye.distanceToSqr(bit.wx, bit.wy, bit.wz);
            }
            this.bits.sort(FARTHEST_FIRST);
        }
        for (Bit bit : this.bits) {
            double[] scope = bit.scope;
            int light = bit.light;
            scope[Molang.PARTICLE_AGE] = Math.max(0.0D, bit.age - STEP + partialTick * STEP);
            double px = Mth.lerp(partialTick, bit.ox, bit.wx);
            double py = Mth.lerp(partialTick, bit.oy, bit.wy);
            double pz = Mth.lerp(partialTick, bit.oz, bit.wz);
            double sx = Molang.eval(fx.size[0], scope) * this.scale * this.fat;
            double sy = Molang.eval(fx.size[1], scope) * this.scale * this.fat;
            Vector3d toCam = this.toCam.set(eye.x - px, eye.y - py, eye.z - pz).normalize();
            Vector3d right = this.right;
            Vector3d upward = this.upward;
            switch (fx.facing) {
                case LOOKAT_Y -> {
                    upward.set(0.0D, 1.0D, 0.0D);
                    right.set(toCam.z, 0.0D, -toCam.x).normalize();
                }
                case EMITTER_XZ -> {
                    this.frame.transform(right.set(1.0D, 0.0D, 0.0D));
                    this.frame.transform(upward.set(0.0D, 0.0D, -1.0D));
                }
                case EMITTER_XY -> {
                    this.frame.transform(right.set(1.0D, 0.0D, 0.0D));
                    this.frame.transform(upward.set(0.0D, 1.0D, 0.0D));
                }
                case EMITTER_YZ -> {
                    this.frame.transform(right.set(0.0D, 0.0D, 1.0D));
                    this.frame.transform(upward.set(0.0D, 1.0D, 0.0D));
                }
                case DIRECTION_X -> {
                    this.heading(bit, right);
                    toCam.cross(right, upward).normalize();
                    if (!upward.isFinite() || upward.lengthSquared() == 0.0D) {
                        upward.set(0.0D, 1.0D, 0.0D);
                    }
                }
                case DIRECTION_Y, LOOKAT_DIRECTION -> {
                    this.heading(bit, upward);
                    upward.cross(toCam, right).normalize();
                    if (!right.isFinite() || right.lengthSquared() == 0.0D) {
                        right.set(1.0D, 0.0D, 0.0D);
                    }
                }
                case DIRECTION_Z -> {
                    this.heading(bit, this.scratch);
                    upward.set(0.0D, 1.0D, 0.0D);
                    upward.cross(this.scratch, right).normalize();
                }
                default -> {
                    right.set(camRight);
                    upward.set(camUp);
                }
            }
            if (bit.rot != 0.0D) {
                double turn = -Math.toRadians(bit.rot);
                double cos = Math.cos(turn);
                double sin = Math.sin(turn);
                double rx = right.x;
                double ry = right.y;
                double rz = right.z;
                right.set(rx * cos + upward.x * sin, ry * cos + upward.y * sin, rz * cos + upward.z * sin);
                upward.set(upward.x * cos - rx * sin, upward.y * cos - ry * sin, upward.z * cos - rz * sin);
            }
            right.mul(sx);
            upward.mul(sy);
            float[] box = this.uvBox(bit, scope);
            float u0 = fx.sprite.getU(16.0F * box[0]);
            float u1 = fx.sprite.getU(16.0F * box[1]);
            float v0 = fx.sprite.getV(16.0F * box[2]);
            float v1 = fx.sprite.getV(16.0F * box[3]);
            float red = 1.0F;
            float green = 1.0F;
            float blue = 1.0F;
            float alpha = 1.0F;
            if (fx.color != null) {
                red = Mth.clamp((float) Molang.eval(fx.color[0], scope), 0.0F, 1.0F);
                green = Mth.clamp((float) Molang.eval(fx.color[1], scope), 0.0F, 1.0F);
                blue = Mth.clamp((float) Molang.eval(fx.color[2], scope), 0.0F, 1.0F);
                alpha = Mth.clamp((float) Molang.eval(fx.color[3], scope), 0.0F, 1.0F);
            }
            if (fx.gradient != null) {
                fx.gradient.sample(scope, this.tint);
                red = this.tint[0];
                green = this.tint[1];
                blue = this.tint[2];
                alpha = this.tint[3];
            }
            if (this.fadeLeft >= 0.0D) {
                alpha *= (float) Mth.clamp((this.fadeLeft - partialTick * STEP) / this.fadeTotal, 0.0D, 1.0D);
            }
            scope[Molang.PARTICLE_AGE] = bit.age;
            if (alpha <= 0.0F || !right.isFinite() || !upward.isFinite()) {
                continue;
            }
            float cx = (float) (px - eye.x);
            float cy = (float) (py - eye.y);
            float cz = (float) (pz - eye.z);
            float rx = (float) right.x;
            float ry = (float) right.y;
            float rz = (float) right.z;
            float ux = (float) upward.x;
            float uy = (float) upward.y;
            float uz = (float) upward.z;
            vertex(consumer, cx + rx - ux, cy + ry - uy, cz + rz - uz, u1, v1, red, green, blue, alpha, light);
            vertex(consumer, cx + rx + ux, cy + ry + uy, cz + rz + uz, u1, v0, red, green, blue, alpha, light);
            vertex(consumer, cx - rx + ux, cy - ry + uy, cz - rz + uz, u0, v0, red, green, blue, alpha, light);
            vertex(consumer, cx - rx - ux, cy - ry - uy, cz - rz - uz, u0, v1, red, green, blue, alpha, light);
            if (fx.facing.flat()) {
                vertex(consumer, cx - rx - ux, cy - ry - uy, cz - rz - uz, u0, v1, red, green, blue, alpha, light);
                vertex(consumer, cx - rx + ux, cy - ry + uy, cz - rz + uz, u0, v0, red, green, blue, alpha, light);
                vertex(consumer, cx + rx + ux, cy + ry + uy, cz + rz + uz, u1, v0, red, green, blue, alpha, light);
                vertex(consumer, cx + rx - ux, cy + ry - uy, cz + rz - uz, u1, v1, red, green, blue, alpha, light);
            }
        }
    }

    private void heading(Bit bit, Vector3d out) {
        if (this.fx.customDirection != null) {
            out.set(Molang.eval(this.fx.customDirection[0], bit.scope), Molang.eval(this.fx.customDirection[1], bit.scope), Molang.eval(this.fx.customDirection[2], bit.scope));
            this.frame.transform(out);
        } else if (this.fx.relative != null && (bit.wx != bit.ox || bit.wy != bit.oy || bit.wz != bit.oz)) {

            out.set(bit.wx - bit.ox, bit.wy - bit.oy, bit.wz - bit.oz);
        } else {
            out.set(bit.vel);
            if (bit.space == Space.LOCAL) {
                this.frame.transform(out);
            }
        }
        out.normalize();
    }

    private float[] uvBox(Bit bit, double[] scope) {
        VfxEffect fx = this.fx;
        float u;
        float v;
        float w;
        float h;
        if (fx.flipbook != null) {
            VfxEffect.Flipbook book = fx.flipbook;
            int most = Math.max(1, (int) Molang.eval(book.max(), scope));
            int frame = book.stretch() ? (int) Math.floor(bit.age / bit.life * most) : (int) Math.floor(bit.age * book.fps());
            frame = book.loop() ? frame % most : Math.min(frame, most - 1);
            u = (float) Molang.eval(book.base()[0], scope) + book.stepU() * frame;
            v = (float) Molang.eval(book.base()[1], scope) + book.stepV() * frame;
            w = book.sizeU();
            h = book.sizeV();
        } else if (fx.uv != null && fx.uvSize != null) {
            u = (float) Molang.eval(fx.uv[0], scope);
            v = (float) Molang.eval(fx.uv[1], scope);
            w = (float) Molang.eval(fx.uvSize[0], scope);
            h = (float) Molang.eval(fx.uvSize[1], scope);
        } else {
            u = 0.0F;
            v = 0.0F;
            w = fx.textureWidth;
            h = fx.textureHeight;
        }
        this.box[0] = u / fx.textureWidth;
        this.box[1] = (u + w) / fx.textureWidth;
        this.box[2] = v / fx.textureHeight;
        this.box[3] = (v + h) / fx.textureHeight;
        return this.box;
    }

    private static void vertex(VertexConsumer consumer, float x, float y, float z, float u, float v, float red, float green, float blue, float alpha, int light) {
        consumer.vertex(x, y, z).uv(u, v).color(red, green, blue, alpha).uv2(light).endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return this.fx.snowstorm ? this.fx.renderType : GroundMistRenderType.INSTANCE;
    }

    @Override
    public boolean livesIn(ClientLevel level) {
        return this.isAlive() && this.level == level;
    }

    private static void forgetOtherLevels(ClientLevel level) {
        KEYED.values().removeIf(group -> {
            group.removeIf(member -> !member.livesIn(level));
            return group.isEmpty();
        });
    }

    private static void moveGroup(int key, double x, double y, double z) {
        Set<VfxKeyed> group = KEYED.get(key);
        if (group != null) {
            group.forEach(member -> member.moveTo(x, y, z));
        }
    }

    private static void stopGroup(int key, boolean fade, double seconds) {
        Set<VfxKeyed> group = KEYED.remove(key);
        if (group != null) {
            group.forEach(member -> {
                if (fade) {
                    member.fade(seconds);
                } else {
                    member.stop();
                }
            });
        }
    }

    static void join(int key, VfxKeyed member) {
        if (key != 0) {
            KEYED.computeIfAbsent(key, ignored -> Collections.newSetFromMap(new WeakHashMap<>())).add(member);
        }
    }

    static void leave(int key, VfxKeyed member) {
        Set<VfxKeyed> group = KEYED.get(key);
        if (group != null) {
            group.remove(member);
            if (group.isEmpty()) {
                KEYED.remove(key);
            }
        }
    }

    static double budget(String effect) {
        if (!effect.startsWith(ANTZILLA_PACK)) {
            return 1.0D;
        }
        boolean fewer = Minecraft.getInstance().options.particles().get() != ParticleStatus.ALL;
        return AntarchySettings.antzillaParticleScale() * (fewer ? FEWER_PARTICLES : 1.0D);
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<VfxOptions> {
        @Override
        @Nullable
        public Particle createParticle(VfxOptions options, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd) {
            forgetOtherLevels(level);
            if (options.mode() == VfxOptions.MOVE) {
                moveGroup(options.key(), x, y, z);
                return null;
            }
            if (options.mode() == VfxOptions.STOP || options.mode() == VfxOptions.FADE) {
                stopGroup(options.key(), options.mode() == VfxOptions.FADE, options.reach());
                return null;
            }
            boolean single = !options.effect().startsWith(VfxCanvas.PREFIX) && !options.effect().startsWith(VfxSequence.PREFIX);
            VfxEffect fx = single ? VfxEffect.get(options.effect(), options.sticky()) : null;
            if (fx != null && fx.ground) {
                return new VfxGround(level, x, y, z, fx, options, options.scale(), budget(options.effect()));
            }
            if (Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL) {
                return null;
            }
            if (options.effect().startsWith(VfxCanvas.PREFIX)) {
                return VfxCanvas.open(level, x, y, z, options);
            }
            if (options.effect().startsWith(VfxSequence.PREFIX)) {
                VfxTimeline timeline = VfxTimeline.get(options.effect().substring(VfxSequence.PREFIX.length()));
                return timeline == null ? null : new VfxSequence(level, x, y, z, timeline, options);
            }
            return fx == null ? null : new VfxEmitter(level, x, y, z, fx, options, 1.0D, budget(options.effect()), 1.0D);
        }
    }
}
