package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.RisingGrowthEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AntzillaRibEntity extends RisingGrowthEntity {
    public static final int RISE_TICKS = 40;
    public static final int CRUMBLE_TICKS = 30;
    private static final int LAYERS = 15;
    private static final int CROWN = 4;
    private static final double CURL = 5.0D;
    private static final double BASE_RADIUS = 1.7D;
    private static final double TIP_RADIUS = 0.45D;
    private static final float BACK_SPIKES = 0.45F;
    private static final double ORPHAN_RANGE = 64.0D;
    private static final int SPIKE_CLIMB = 4;

    public AntzillaRibEntity(EntityType<? extends AntzillaRibEntity> type, Level level) {
        super(type, level, RISE_TICKS, CRUMBLE_TICKS);
    }

    static AntzillaRibEntity rise(Level level, Vec3 at, double facing) {
        AntzillaRibEntity rib = new AntzillaRibEntity(AntarchyObjects.ANTZILLA_RIB.get(), level);
        rib.placeAt(at.x, at.y, at.z, facing);
        return rib;
    }

    @Override
    public int height() {
        return LAYERS + CROWN + 1;
    }

    @Override
    protected boolean madeOf(BlockState state) {
        return state.is(AntarchyObjects.CHITIN_BLOCK.get()) || state.is(AntarchyObjects.CHITIN_SPIKE.get());
    }

    @Override
    protected boolean canReplace() {
        return AntzillaEntity.canBuildArena();
    }

    @Override
    protected boolean orphaned(ServerLevel level) {
        return level.getEntitiesOfClass(AntzillaEntity.class, this.getBoundingBox().inflate(ORPHAN_RANGE)).isEmpty();
    }

    @Override
    public void crumble() {
        if (this.startCrumbling()) {
            this.playSound(AntzillaSounds.RIB_CRUMBLE.get(), 3.0F, 0.9F + this.random.nextFloat() * 0.2F);
        }
    }

    @Override
    protected List<Piece> buildShape() {
        RandomSource random = RandomSource.create(this.getUUID().getLeastSignificantBits());
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        BlockState chitin = AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState();
        double facing = -Math.toRadians(this.getYRot());
        double aheadX = Math.sin(facing);
        double aheadZ = Math.cos(facing);
        int baseX = Mth.floor(this.getX());
        int baseY = Mth.floor(this.getY());
        int baseZ = Mth.floor(this.getZ());
        double wobble = (random.nextDouble() - 0.5D) * 0.8D;
        BlockPos top = null;
        for (int layer = 0; layer < LAYERS; layer++) {
            double t = layer / (double) (LAYERS - 1);
            double lean = CURL * t * t;
            double sideways = wobble * Math.sin(t * Math.PI);
            double radius = Mth.lerp(t, BASE_RADIUS, TIP_RADIUS);
            double cx = baseX + 0.5D + aheadX * lean - aheadZ * sideways;
            double cz = baseZ + 0.5D + aheadZ * lean + aheadX * sideways;
            int y = baseY + layer;
            int reach = Mth.ceil(radius);
            for (int x = Mth.floor(cx) - reach; x <= Mth.floor(cx) + reach; x++) {
                for (int z = Mth.floor(cz) - reach; z <= Mth.floor(cz) + reach; z++) {
                    double dx = x + 0.5D - cx;
                    double dz = z + 0.5D - cz;
                    if (dx * dx + dz * dz <= radius * radius + 0.2D) {
                        blocks.put(new BlockPos(x, y, z), chitin);
                    }
                }
            }
            top = BlockPos.containing(cx, y, cz);
            blocks.put(top, chitin);
        }
        this.root(blocks, chitin, baseY);
        List<BlockPos> ledges = new ArrayList<>();
        for (BlockPos pos : blocks.keySet()) {
            if (pos.getY() < top.getY() - 1 && !blocks.containsKey(pos.above())) {
                ledges.add(pos);
            }
        }
        for (BlockPos ledge : ledges) {
            if (random.nextFloat() < BACK_SPIKES) {
                spike(blocks, ledge.above(), 1 + random.nextInt(2));
            }
        }
        spike(blocks, top.above(), CROWN);
        int ring = 3 + random.nextInt(3);
        for (int i = 0; i < ring; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 2.6D + random.nextDouble() * 1.8D;
            BlockPos foot = this.surface(BlockPos.containing(baseX + 0.5D + Math.sin(angle) * distance, baseY, baseZ + 0.5D + Math.cos(angle) * distance));
            if (foot != null && !blocks.containsKey(foot)) {
                spike(blocks, foot, 1 + random.nextInt(3));
            }
        }
        List<Piece> shape = new ArrayList<>();
        blocks.forEach((pos, state) -> shape.add(new Piece(pos, state)));
        return shape;
    }

    private BlockPos surface(BlockPos start) {
        BlockPos pos = start;
        for (int climb = 0; this.ground(pos); climb++) {
            if (climb >= SPIKE_CLIMB) {
                return null;
            }
            pos = pos.above();
        }
        int lowest = Math.max(this.level().getMinBuildHeight(), start.getY() - ROOT_DEPTH);
        while (!this.ground(pos.below())) {
            pos = pos.below();
            if (pos.getY() <= lowest) {
                return null;
            }
        }
        return pos;
    }

    private static void spike(Map<BlockPos, BlockState> blocks, BlockPos bottom, int length) {
        for (int i = 0; i < length; i++) {
            BlockPos pos = bottom.above(i);
            if (blocks.containsKey(pos)) {
                return;
            }
            int fromTop = length - 1 - i;
            DripstoneThickness thickness = fromTop == 0 ? DripstoneThickness.TIP
                    : fromTop == 1 ? DripstoneThickness.FRUSTUM
                    : i == 0 ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
            blocks.put(pos, AntarchyObjects.CHITIN_SPIKE.get().defaultBlockState()
                    .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP)
                    .setValue(PointedDripstoneBlock.THICKNESS, thickness));
        }
    }

    @Override
    protected void rising(ServerLevel level, int risen) {
        BlockState ground = level.getBlockState(this.blockPosition().below());
        if (ground.isAir()) {
            ground = Blocks.DIRT.defaultBlockState();
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.2D, this.getZ(),
                14, 1.8D, 0.2D, 1.8D, 0.15D);
        this.dust(level, 4);
        if (risen % 8 == 0) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), AntzillaSounds.RIB_RISE.get(), SoundSource.HOSTILE, 3.0F,
                    0.9F + risen * 0.004F);
        }
    }

    @Override
    protected void crumbling(ServerLevel level, int crumbled) {
        if (crumbled % 3 == 0) {
            this.dust(level, 10);
        }
    }

    private void dust(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState()),
                this.getX(), this.getY() + 1.0D, this.getZ(), count, 1.2D, 1.0D, 1.2D, 0.05D);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CURL + 3.0D, 0.0D, CURL + 3.0D).expandTowards(0.0D, this.height(), 0.0D)
                .expandTowards(0.0D, Math.min(0, this.bottom() - Mth.floor(this.getY())), 0.0D);
    }
}
