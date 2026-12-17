package com.craisinlord.antarchy.content.client.vfx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class VfxGround extends Particle implements VfxRenderable, VfxKeyed {
    private static final int LOOK_UP = 5;
    private static final int LOOK_DOWN = 14;
    private static final int RELAY_TICKS = 40;
    private static final double LIFT = 0.03D;
    private static final double STEP = 0.05D;
    private static final double LAYER = 0.002D;

    private final VfxEffect fx;
    private final double scale;
    private final double[] scope = new double[Molang.SLOTS];
    private final float[] tint = {1.0F, 1.0F, 1.0F, 1.0F};
    private final List<Patch> patches = new ArrayList<>();
    private final List<Tile> tiles = new ArrayList<>();
    private final int key;
    private boolean fading;
    private double fadeLeft;
    private double fadeTotal;
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

    private record Patch(double x, double z, double half, int turns, double lift) {
    }

    private record Tile(Patch patch, double x0, double x1, double z0, double z1, double y, int[] light) {
    }

    VfxGround(ClientLevel level, double x, double y, double z, VfxEffect fx, VfxOptions options, double scale, double share) {
        super(level, x, y, z);
        this.key = options.key();
        this.scope[Molang.EMITTER_REACH] = options.reach();
        this.fx = fx;
        this.scale = scale;
        this.scope[Molang.EMITTER_LIFETIME] = Molang.eval(fx.active, this.scope);
        double life = Molang.eval(fx.life, this.scope);
        this.scope[Molang.PARTICLE_LIFETIME] = life;
        this.lifetime = (int) Math.round(life * 20.0D);
        int count = Math.max(1, (int) Math.round(Molang.eval(fx.burst, this.scope) * share));
        double spread = fx.shape == VfxEffect.Shape.POINT ? 0.0D : Molang.eval(fx.radius, this.scope) * scale;
        double widest = 0.0D;
        for (int i = 0; i < count; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double out = Math.sqrt(this.random.nextDouble()) * spread;
            double half = Molang.eval(fx.size[0], this.scope) * scale;
            widest = Math.max(widest, half);
            this.patches.add(new Patch(x + Math.cos(angle) * out, z + Math.sin(angle) * out, half, this.random.nextInt(4),
                    LIFT + (fx.renderType == VfxRenderType.CRATER ? 0.0D : 0.02D) + i * LAYER % 0.04D));
        }
        double reach = (spread + widest) * 2.0D;
        this.setBoundingBox(AABB.ofSize(new Vec3(x, y, z), reach, (LOOK_UP + LOOK_DOWN) * 2.0D, reach));
        this.lay();
        VfxEmitter.join(this.key, this);
    }

    @Override
    public void tick() {
        if (this.fading) {
            this.fadeLeft -= STEP;
        }
        if (++this.age >= this.lifetime || this.fading && this.fadeLeft <= 0.0D) {
            this.remove();
            VfxEmitter.leave(this.key, this);
        } else if (this.age % RELAY_TICKS == 0) {
            this.lay();
        }
    }

    private void lay() {
        this.tiles.clear();
        for (Patch patch : this.patches) {
            double left = patch.x - patch.half;
            double right = patch.x + patch.half;
            double back = patch.z - patch.half;
            double front = patch.z + patch.half;
            for (int bz = Mth.floor(back); bz < front; bz++) {
                double z0 = Math.max(back, bz);
                double z1 = Math.min(front, bz + 1.0D);
                for (int bx = Mth.floor(left); bx < right; bx++) {
                    double y = Math.hypot(bx + 0.5D - patch.x, bz + 0.5D - patch.z) > patch.half + 0.75D ? Double.NaN : this.floor(bx, bz);
                    if (!Double.isNaN(y)) {
                        y += patch.lift;
                        this.tiles.add(new Tile(patch, Math.max(left, bx), Math.min(right, bx + 1.0D), z0, z1, y, new int[]{
                                this.light(bx + 1, y, bz + 1), this.light(bx + 1, y, bz), this.light(bx, y, bz), this.light(bx, y, bz + 1)}));
                    }
                }
            }
        }
    }

    private double floor(int bx, int bz) {
        int from = Mth.floor(this.y) + LOOK_UP;
        for (int by = from; by >= from - LOOK_UP - LOOK_DOWN; by--) {
            BlockState state = this.level.getBlockState(this.probe.set(bx, by, bz));
            if (!state.getFluidState().isEmpty()) {
                return Double.NaN;
            }
            VoxelShape shape = state.getCollisionShape(this.level, this.probe);
            if (!shape.isEmpty()) {
                return by == from ? Double.NaN : by + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    private int light(int x, double y, int z) {
        if (!this.fx.lit) {
            return LightCoordsUtil.FULL_BRIGHT;
        }
        int block = 0;
        int sky = 0;
        int open = 0;
        for (int i = 0; i < 4; i++) {
            BlockPos pos = this.probe.set(x - (i & 1), Mth.floor(y + 0.1D), z - (i >> 1));
            int light = LightCoordsUtil.pack(this.level.getBrightness(LightLayer.BLOCK, pos), this.level.getBrightness(LightLayer.SKY, pos));
            if (light != 0) {
                block += light & 0xFFFF;
                sky += light >>> 16;
                open++;
            }
        }
        open = Math.max(1, open);
        return Math.max(VfxRenderType.DIMMEST << 4, block / open) | sky / open << 16;
    }

    @Override
    public void extract(VfxRenderState state, Camera camera, float partialTick) {
        this.scope[Molang.PARTICLE_AGE] = (this.age + partialTick) / 20.0D;
        if (this.fx.gradient != null) {
            this.fx.gradient.sample(this.scope, this.tint);
        }
        if (this.fading) {
            this.tint[3] *= (float) Math.clamp((this.fadeLeft - partialTick * STEP) / this.fadeTotal, 0.0D, 1.0D);
        }
        if (this.tint[3] <= 0.0F) {
            return;
        }
        Vec3 eye = camera.position();
        int color = ARGB.colorFromFloat(this.tint[3], this.tint[0], this.tint[1], this.tint[2]);
        VfxRenderState.Mesh mesh = state.mesh(this.fx.renderType);
        for (Tile tile : this.tiles) {
            float y = (float) (tile.y - eye.y);
            corner(mesh, tile, 0, tile.x1, tile.z1, y, eye, color);
            corner(mesh, tile, 1, tile.x1, tile.z0, y, eye, color);
            corner(mesh, tile, 2, tile.x0, tile.z0, y, eye, color);
            corner(mesh, tile, 3, tile.x0, tile.z1, y, eye, color);
        }
    }

    private static void corner(VfxRenderState.Mesh mesh, Tile tile, int corner, double x, double z, float y, Vec3 eye, int color) {
        Patch patch = tile.patch;
        double u = (x - patch.x) / (patch.half * 2.0D);
        double v = (z - patch.z) / (patch.half * 2.0D);
        for (int i = 0; i < patch.turns; i++) {
            double swap = u;
            u = -v;
            v = swap;
        }
        mesh.vertex((float) (x - eye.x), y, (float) (z - eye.z), (float) (u + 0.5D), (float) (v + 0.5D), color, tile.light[corner]);
    }

    @Override
    public void moveTo(double x, double y, double z) {
    }

    @Override
    public void stop() {
        this.fade(STEP);
    }

    @Override
    public void fade(double seconds) {
        if (!this.fading) {
            this.fading = true;
            this.fadeTotal = Math.max(STEP, seconds);
            this.fadeLeft = this.fadeTotal;
        }
    }

    @Override
    public boolean livesIn(ClientLevel level) {
        return this.isAlive() && this.level == level;
    }

    @Override
    public ParticleRenderType getGroup() {
        return VfxParticleTypes.GROUP;
    }
}
