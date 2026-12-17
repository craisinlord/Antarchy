package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.entity.portal.DimensionalTearEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenPropEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.QueenPlatesPayload;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityTransition;
import com.craisinlord.anthology.multipart.MultipartPartAccess;
import com.craisinlord.anthology.slab.TurningSlabEntity;
import com.craisinlord.anthology.slab.TurningSlabSpec;
import com.craisinlord.anthology.slab.TurningSlabs;
import com.craisinlord.anthology.time.TimeDilationApi;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QueenCagePlates {
    public static final int COUNT = QueenCageLayout.PLATES * QueenCageLayout.PLATES;
    public static final int TURN_TICKS = 20;
    public static final int LATCH_DELAY_TICKS = 10;
    private static final int ENTRANCE_WARNING_TICKS = 50;
    private static final int ENTRANCE_RING_TICKS = 20;
    private static final int ENTRANCE_TILES_PER_STEP = 4;
    private static final int ENTRANCE_STEP_TICKS = 3;
    private static final int ENTRANCE_TICKET_RANGE = 3;
    private static final TicketType ENTRANCE_TICKET = new TicketType(240L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);
    private static final int ENTRANCE_RECOVERY_TICKS = 32;
    private static final int REST_TICKS = 10;
    private static final int GRACE_TICKS = 24;
    private static final int FEWEST_PLATES = 14;
    private static final int RETRY_TICKS = 30;
    private static final int STRAY_CHECK_TICKS = 20;
    private static final double SYNC_RANGE = 160.0D;
    private static final double PASS_DEPTH = 2.5D;
    private static final double LEAN_REACH = 2.0D;
    private static final double LAND_INSET = 2.0D;
    private static final double HOP = 0.55D;
    private static final double HOP_PER_BLOCK = 0.03D;
    private static final double MOST_HOP = 1.0D;
    private static final double MOST_DRIFT = 1.3D;
    private static final double DRIFT_TICKS = 8.5D;
    private static final double STANDING = 0.6D;
    private static final int DUST_PER_TICK = 2;
    private static final int DUST_WINDOW_TICKS = 30;
    private static final int MOST_DUST = 12;
    private static final float DUST_SCALE = 0.8F;
    private static final int GLINT_TICKS = 10;
    private static final double SLOW_HEIGHT = 4.0D;
    private static final double LATCH_REACH = 3.0D;
    private static final double SLOW_RATE = 0.5D;
    private static final double WADE = -0.58D;
    private static final int[][] LATCHES = {{1, 5}, {1, 6}, {10, 5}, {10, 6}};
    private static final String SLOW_KEY = "antarchy:queen_slow_plate";
    private static final Identifier HEAVY_SPEED = Antarchy.id("queen_heavy_plate");
    private static final Identifier HEAVY_JUMP = Antarchy.id("queen_heavy_plate_jump");
    private static final GravityTransition PASSING = new GravityTransition(12);

    static {
        TurningSlabs.addPushExclusion(entity -> entity instanceof QueenEntity || entity instanceof QueenPropEntity
                || entity instanceof MultipartPartAccess || entity instanceof DimensionalTearEntity);
    }

    private final ServerLevel level;
    private final QueenCageLayout cage;
    private final ChunkPos entranceChunk;
    private final long[] turnAt = new long[COUNT];
    private final UUID[] turnedBy = new UUID[COUNT];
    private final long[] restUntil = new long[COUNT];
    private final TurningSlabEntity[] slabs = new TurningSlabEntity[COUNT];
    private final float[] wanted = new float[COUNT];
    private final int[] wantedTicks = new int[COUNT];
    private final long[] releaseAt = new long[COUNT];
    private final List<Mark> marks = new ArrayList<>();
    private final Map<UUID, Integer> sent = new HashMap<>();
    private final Map<UUID, ServerPlayer> heavy = new HashMap<>();
    private final Map<UUID, ServerPlayer> slow = new HashMap<>();
    private final Map<UUID, Entity> dragged = new HashMap<>();
    private long entranceReadyAt;
    private boolean entranceQueued;
    private int entranceStarted;
    private int version = 1;
    private int dusted;
    private final ArrayDeque<Long> dustTimes = new ArrayDeque<>();
    @Nullable
    private Listener listener;

    private QueenCagePlates(ServerLevel level, QueenCageLayout cage) {
        this.level = level;
        this.cage = cage;
        this.entranceChunk = new ChunkPos(cage.centerX() >> 4, cage.centerZ() >> 4);
        Arrays.fill(this.wanted, Float.NaN);
    }

    public static QueenCagePlates of(ServerLevel level, QueenCageLayout cage) {
        return QueenCages.get(level).plateManagers()
                .computeIfAbsent(cage.id(), ignored -> new QueenCagePlates(level, cage));
    }

    static void tick(ServerLevel level, Set<QueenCageLayout> active) {
        Set<Long> ids = new HashSet<>();
        for (QueenCageLayout cage : active) {
            ids.add(cage.id());
            of(level, cage).tick();
        }
        QueenCages.get(level).plateManagers().entrySet().removeIf(entry -> {
            if (ids.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().release();
            return true;
        });
    }

    public static void struck(ServerPlayer player, BlockPos pos) {
        if (player.isSpectator() || Math.abs(pos.getY()) > QueenCageLayout.PLATE) {
            return;
        }
        QueenCageLayout cage = QueenCageLayout.containing(player.level(), pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        if (cage != null) {
            of(player.level(), cage).latchHit(player, pos);
        }
    }

    public static void passThrough(LivingEntity entity) {
        if (entity instanceof QueenEntity || entity.isPassenger() || entity.isSpectator()
                || entity instanceof Player player && player.getAbilities().flying) {
            return;
        }
        boolean under = GravityApi.isGravityInverted(entity);
        if ((under ? entity.getY() > PASS_DEPTH : entity.getY() < -PASS_DEPTH) && besideMovingPlate(entity)) {
            return;
        }
        if (!under && entity.getY() < -PASS_DEPTH) {
            putOnSide(entity, true);
            setDown(entity, true);
        } else if (under && entity.getY() > PASS_DEPTH) {
            putOnSide(entity, false);
            setDown(entity, false);
        }
    }

    private static boolean besideMovingPlate(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || Math.abs(entity.getY()) > QueenCageLayout.PLATE + PASS_DEPTH) {
            return false;
        }
        QueenCageLayout cage = QueenCageLayout.containing(level, entity.getX(), entity.getY(), entity.getZ());
        return cage != null && cage.onFloor(entity.getX(), entity.getZ()) && of(level, cage).leansOn(cage.plateNear(entity.getX(), entity.getZ()), entity);
    }

    private boolean leansOn(int plate, LivingEntity entity) {
        if (!this.levered(plate)) {
            return false;
        }
        TurningSlabEntity slab = this.slabs[plate];
        BlockPos corner = slab.spec().minCorner();
        for (int z = 0; z <= QueenCageLayout.PLATE; z++) {
            Vec3 rest = new Vec3(entity.getX(), corner.getY() + 1.0D, corner.getZ() + z);
            if (slab.turned(rest.subtract(slab.position())).add(slab.position()).distanceToSqr(entity.position()) <= LEAN_REACH * LEAN_REACH) {
                return true;
            }
        }
        return false;
    }

    private static void setDown(LivingEntity entity, boolean under) {
        QueenCageLayout cage = entity.level() instanceof ServerLevel
                ? QueenCageLayout.containing(entity.level(), entity.getX(), entity.getY(), entity.getZ()) : null;
        if (cage == null) {
            return;
        }
        QueenCagePlates plates = of((ServerLevel) entity.level(), cage);
        Vec3 landing = null;
        double nearest = Double.MAX_VALUE;
        for (int plate = 0; plate < COUNT; plate++) {
            if (!plates.free(plate)) {
                continue;
            }
            BoundingBox box = cage.plateFootprint(plate);
            Vec3 spot = new Vec3(Math.clamp(entity.getX(), box.minX() + LAND_INSET, box.maxX() + 1.0D - LAND_INSET), entity.getY(),
                    Math.clamp(entity.getZ(), box.minZ() + LAND_INSET, box.maxZ() + 1.0D - LAND_INSET));
            double distance = spot.distanceToSqr(entity.position());
            if (distance < nearest) {
                nearest = distance;
                landing = spot;
            }
        }
        if (landing == null) {
            return;
        }
        Vec3 across = landing.subtract(entity.position());
        double distance = across.length();
        double outward = Math.min(MOST_HOP, HOP + distance * HOP_PER_BLOCK);
        Vec3 drift = distance < 0.1D ? Vec3.ZERO : across.normalize().scale(Math.min(MOST_DRIFT, distance / DRIFT_TICKS));
        GravityApi.setWorldVelocity(entity, drift.add(0.0D, under ? -outward : outward, 0.0D));
        EntityMotionSync.mark(entity);
    }

    public static void putOnSide(LivingEntity entity, boolean under) {
        if (GravityApi.isGravityInverted(entity) == under) {
            return;
        }
        if (!under) {
            entity.removeEffect(AntarchyObjects.INVERTED_EFFECT.get());
        }
        GravityApi.setAirborneGravityDirection(entity, under ? GravityDirection.UP : GravityDirection.DOWN, under, PASSING);
        if (under) {
            ThoraxisUndersideManager.applyUndersideInversion(entity);
        }
        entity.resetFallDistance();
    }

    public QueenCageLayout cage() {
        return this.cage;
    }

    public void listen(@Nullable Listener listener) {
        this.listener = listener;
    }

    public boolean broken(int plate) {
        return QueenCages.get(this.level).isBroken(this.cage, plate);
    }

    public boolean free(int plate) {
        return plate >= 0 && plate < COUNT && !this.broken(plate) && this.turnAt[plate] == 0L && this.slabs[plate] == null;
    }

    public boolean turning(int plate) {
        return this.moving(plate) && this.slabs[plate].phase() == TurningSlabEntity.Phase.TURNING && !this.levered(plate);
    }

    public boolean moving() {
        for (TurningSlabEntity slab : this.slabs) {
            if (slab != null) {
                return true;
            }
        }
        return false;
    }

    public boolean moving(int plate) {
        return plate >= 0 && plate < COUNT && this.slabs[plate] != null;
    }

    public boolean turnAt(int plate, long tick) {
        if (!this.free(plate)) {
            return false;
        }
        this.turnAt[plate] = Math.max(tick, this.level.getGameTime());
        this.turnedBy[plate] = null;
        return true;
    }

    public boolean warnTurn(int plate, long tick) {
        if (!this.turnAt(plate, tick)) {
            return false;
        }
        this.show(plate, Rune.TURN, this.level.getGameTime(), tick);
        this.sound(plate, SoundEvents.GRINDSTONE_USE, 2.0F, 0.5F);
        this.sound(plate, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.5F, 0.7F);
        return true;
    }

    public boolean lever(int plate, boolean hingeFar, float angle, int ticks) {
        TurningSlabSpec.Hinge hinge = hingeFar ? TurningSlabSpec.Hinge.EDGE_MAX : TurningSlabSpec.Hinge.EDGE_MIN;
        return this.open(plate, hinge, hingeFar ? angle : -angle, ticks);
    }

    public boolean leverToward(int plate, boolean alongX, boolean hingeFar, double side, float angle, int ticks) {
        TurningSlabSpec.Hinge hinge = hingeFar ? TurningSlabSpec.Hinge.EDGE_MAX : TurningSlabSpec.Hinge.EDGE_MIN;
        boolean positive = (hingeFar != alongX) == side > 0.0D;
        return this.open(plate, alongX ? TurningSlabSpec.Axis.Z : TurningSlabSpec.Axis.X, hinge, positive ? angle : -angle, ticks);
    }

    public boolean stand(int plate, int ticks, long until) {
        if (!this.open(plate, TurningSlabSpec.Hinge.CENTER, 90.0F, ticks)) {
            return false;
        }
        this.releaseAt[plate] = until;
        return true;
    }

    public boolean mayCross(int middle) {
        if (!QueenCageLayout.holdsBlock(middle) || !this.free(middle)) {
            return false;
        }
        for (int plate : QueenCageLayout.block(middle)) {
            if (this.turnAt[plate] != 0L || this.slabs[plate] != null) {
                return false;
            }
        }
        return true;
    }

    public boolean cross(int middle, int ticks) {
        if (!this.mayCross(middle)) {
            return false;
        }
        BoundingBox corner = this.cage.plateFootprint(middle - 1 - QueenCageLayout.PLATES);
        int size = QueenCageLayout.PITCH * 3 - 1;
        TurningSlabEntity slab;
        try {
            slab = TurningSlabs.turn(this.level, new TurningSlabSpec(new BlockPos(corner.minX(), corner.minY(), corner.minZ()), size, 2, size,
                    TurningSlabSpec.Axis.X, TurningSlabSpec.Hinge.CENTER, true), 180.0F, ticks, MotionPath.Ease.SMOOTH);
        } catch (IllegalArgumentException | IllegalStateException refused) {
            return false;
        }
        List<Integer> block = QueenCageLayout.block(middle);
        for (int plate : block) {
            this.slabs[plate] = slab;
            this.wanted[plate] = Float.NaN;
            this.hideTurning(plate);
            this.clear(plate, Rune.CROWN);
        }
        QueenCages.get(this.level).turnOver(this.cage, middle);
        this.marks.replaceAll(mark -> block.contains(mark.plate())
                ? new Mark(QueenCageLayout.turnedOver(mark.plate(), middle), mark.rune(), mark.from(), mark.until()) : mark);
        this.version++;
        this.sound(middle, SoundEvents.PISTON_EXTEND, 5.0F, 0.5F);
        this.sound(middle, BlockSounds.vanilla("block.deepslate.place"), 5.0F, 0.5F);
        if (this.listener != null) {
            for (int plate : block) {
                this.listener.turned(plate, false);
            }
        }
        return true;
    }

    public Set<Rune> liveRunes() {
        long now = this.level.getGameTime();
        Set<Rune> live = EnumSet.noneOf(Rune.class);
        for (Mark mark : this.marks) {
            if (mark.rune() != Rune.CROWN && now < mark.until()) {
                live.add(mark.rune());
            }
        }
        return live;
    }

    public List<Mark> marks() {
        return List.copyOf(this.marks);
    }

    public boolean mayBreak(int more) {
        int left = 0;
        for (int plate = 0; plate < COUNT; plate++) {
            if (!this.broken(plate)) {
                left++;
            }
        }
        return left - more >= FEWEST_PLATES;
    }

    private boolean open(int plate, TurningSlabSpec.Hinge hinge, float angle, int ticks) {
        return this.open(plate, TurningSlabSpec.Axis.X, hinge, angle, ticks);
    }

    private boolean open(int plate, TurningSlabSpec.Axis axis, TurningSlabSpec.Hinge hinge, float angle, int ticks) {
        if (!this.free(plate)) {
            return false;
        }
        try {
            this.slabs[plate] = TurningSlabs.hold(this.level, this.spec(plate, axis, hinge, false), angle, Math.max(1, ticks), MotionPath.Ease.SMOOTH);
        } catch (IllegalArgumentException | IllegalStateException refused) {
            return false;
        }
        this.wanted[plate] = Float.NaN;
        this.hideTurning(plate);
        this.sound(plate, BlockSounds.vanilla("block.deepslate.break"), 3.0F, 0.5F);
        return true;
    }

    public void swing(int plate, float share, int ticks) {
        if (plate < 0 || plate >= COUNT || !this.levered(plate)) {
            return;
        }
        this.wanted[plate] = this.slabs[plate].targetAngle() * share;
        this.wantedTicks[plate] = Math.max(1, ticks);
        this.followWanted(plate);
    }

    private boolean levered(int plate) {
        return this.slabs[plate] != null && this.slabs[plate].targetAngle() % 180.0F != 0.0F;
    }

    private void followWanted(int plate) {
        TurningSlabEntity slab = this.slabs[plate];
        if (Float.isNaN(this.wanted[plate]) || slab.phase() != TurningSlabEntity.Phase.HELD) {
            return;
        }
        float angle = this.wanted[plate];
        this.wanted[plate] = Float.NaN;
        try {
            slab.turnTo(angle, this.wantedTicks[plate], MotionPath.Ease.IN);
        } catch (IllegalArgumentException | IllegalStateException refused) {
            slab.forceComplete();
        }
    }

    public void breakPlate(int plate) {
        if (plate < 0 || plate >= COUNT || this.broken(plate)) {
            return;
        }
        this.turnAt[plate] = 0L;
        if (this.slabs[plate] != null) {
            this.slabs[plate].forceComplete();
            this.slabs[plate] = null;
        }
        if (this.marks.removeIf(mark -> mark.plate() == plate)) {
            this.version++;
        }
        BoundingBox box = this.cage.plateFootprint(plate);
        BlockState rubble = this.level.getBlockState(new BlockPos(box.minX() + 3, 0, box.minZ() + 3));
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        QueenCages.get(this.level).breakPlate(this.cage, plate);
        this.clearLooseCracks(box);
        Vec3 middle = this.middle(plate);
        if (!rubble.isAir()) {
            this.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, rubble), middle.x, 0.5D, middle.z, 160, 4.0D, 1.0D, 4.0D, 0.3D);
        }
        this.level.sendParticles(ParticleTypes.EXPLOSION, middle.x, 1.0D, middle.z, 6, 3.5D, 0.5D, 3.5D, 0.0D);
        this.sound(plate, SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.5F);
        this.sound(plate, BlockSounds.vanilla("block.deepslate.break"), 4.0F, 0.5F);
        if (this.listener != null) {
            this.listener.broke(plate);
        }
    }

    private void clearLooseCracks(BoundingBox box) {
        for (int x = box.minX() - 1; x <= box.maxX() + 1; x++) {
            for (int z = box.minZ() - 1; z <= box.maxZ() + 1; z++) {
                if (this.cage.isCrack(x, z) && this.betweenHoles(x, z)) {
                    this.level.setBlock(new BlockPos(x, 0, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    this.level.setBlock(new BlockPos(x, -1, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private boolean betweenHoles(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int plate = this.cage.plateIndex(x + dx, z + dz);
                if (!this.cage.onGrid(x + dx, z + dz) || plate >= 0 && !this.broken(plate)) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean show(int plate, Rune rune, long from, long until) {
        if (!this.accepts(plate, rune)) {
            return false;
        }
        Mark last = this.showing(plate);
        this.marks.removeIf(mark -> mark.plate() == plate);
        this.marks.add(last != null && last.rune() == rune ? new Mark(plate, rune, last.from(), Math.max(last.until(), until)) : new Mark(plate, rune, from, until));
        this.version++;
        return true;
    }

    public boolean accepts(int plate, Rune rune) {
        if (plate < 0 || plate >= COUNT) {
            return false;
        }
        Mark last = this.showing(plate);
        return last == null || last.rune() == rune || rune.urgency > last.rune().urgency;
    }

    @Nullable
    public Mark showing(int plate) {
        long now = this.level.getGameTime();
        for (Mark mark : this.marks) {
            if (mark.plate() == plate && now < mark.until()) {
                return mark;
            }
        }
        return null;
    }

    public void clear(int plate, Rune rune) {
        if (this.marks.removeIf(mark -> mark.plate() == plate && mark.rune() == rune)) {
            this.version++;
        }
    }

    public void freeFeet() {
        if (this.marks.removeIf(mark -> mark.rune() == Rune.HEAVY || mark.rune() == Rune.SLOW)) {
            this.version++;
        }
    }

    private void hideTurning(int plate) {
        if (this.marks.removeIf(mark -> mark.plate() == plate && (mark.rune() == Rune.TURN || mark.rune() == Rune.TEAR))) {
            this.version++;
        }
    }

    public boolean has(int plate, Rune rune) {
        long now = this.level.getGameTime();
        for (Mark mark : this.marks) {
            if (mark.plate() == plate && mark.rune() == rune && now >= mark.from() && now < mark.until()) {
                return true;
            }
        }
        return false;
    }

    private boolean bites(int plate, Rune rune) {
        long now = this.level.getGameTime();
        for (Mark mark : this.marks) {
            if (mark.plate() == plate && mark.rune() == rune && now >= mark.from() + GRACE_TICKS && now < mark.until()) {
                return true;
            }
        }
        return false;
    }

    public void startEntrance(boolean topside) {
        int pending = 0;
        if (topside) {
            for (int plate = 0; plate < COUNT; plate++) {
                if (!this.broken(plate)) {
                    pending |= 1 << plate;
                }
            }
        }
        QueenCages.get(this.level).setEntranceTiles(this.cage.id(), pending);
        this.entranceReadyAt = this.level.getGameTime() + ENTRANCE_RECOVERY_TICKS;
        if (topside) {
            this.announceEntrance("message.antarchy.queen.entrance");
        }
    }

    public boolean entranceWaiting() {
        return QueenCages.get(this.level).entranceTiles(this.cage.id()) > 0 || this.level.getGameTime() < this.entranceReadyAt;
    }

    private void announceEntrance(String message) {
        for (ServerPlayer player : this.level.players()) {
            if (!player.isSpectator() && !player.isCreative() && !GravityApi.isGravityInverted(player)
                    && this.cage.inCage(player.getX(), player.getY(), player.getZ())) {
                player.sendOverlayMessage(Component.translatable(message));
            }
        }
    }

    private void finishEntranceTile(int plate) {
        int pending = QueenCages.get(this.level).entranceTiles(this.cage.id());
        if (pending <= 0 || (pending & (1 << plate)) == 0) {
            return;
        }
        pending &= ~(1 << plate);
        QueenCages.get(this.level).setEntranceTiles(this.cage.id(), pending);
        this.entranceStarted &= ~(1 << plate);
        if (pending == 0) {
            this.entranceReadyAt = this.level.getGameTime() + ENTRANCE_RECOVERY_TICKS;
            this.removeEntranceTicket();
            this.entranceQueued = false;
            this.announceEntrance("message.antarchy.queen.follow");
        }
    }

    private void queueEntrance(long now) {
        int pending = QueenCages.get(this.level).entranceTiles(this.cage.id());
        if (pending <= 0 || this.entranceQueued) {
            return;
        }
        this.entranceQueued = true;
        this.level.getChunkSource().addTicketWithRadius(ENTRANCE_TICKET, this.entranceChunk, ENTRANCE_TICKET_RANGE);
        int center = QueenCageLayout.PLATES / 2;
        int[] queuedPerRing = new int[center + 1];
        for (int plate = 0; plate < COUNT; plate++) {
            if ((pending & (1 << plate)) == 0 || this.moving(plate)) {
                continue;
            }
            if (this.broken(plate)) {
                this.finishEntranceTile(plate);
                continue;
            }
            int ring = Math.max(Math.abs(plate % QueenCageLayout.PLATES - center),
                    Math.abs(plate / QueenCageLayout.PLATES - center));
            this.turnAt[plate] = 0L;
            long start = now + ENTRANCE_WARNING_TICKS + ring * ENTRANCE_RING_TICKS
                    + queuedPerRing[ring]++ / ENTRANCE_TILES_PER_STEP * ENTRANCE_STEP_TICKS;
            if (this.turnAt(plate, start)) {
                this.show(plate, Rune.TURN, now, start);
            }
        }
    }

    private void release() {
        for (int plate = 0; plate < COUNT; plate++) {
            if ((this.entranceStarted & (1 << plate)) != 0 && this.moving(plate)) {
                TurningSlabEntity slab = this.slabs[plate];
                slab.forceComplete();
                if (slab.isSettled()) {
                    this.finishEntranceTile(plate);
                }
            }
        }
        this.settleAll();
        this.applyPowers(List.of());
        this.dragged.forEach((id, entity) -> TimeDilationApi.clearPersonalRate(entity, SLOW_KEY));
        this.dragged.clear();
        this.listener = null;
    }

    private void removeEntranceTicket() {
        this.level.getChunkSource().removeTicketWithRadius(ENTRANCE_TICKET, this.entranceChunk, ENTRANCE_TICKET_RANGE);
    }

    public void settleAll() {
        if (this.entranceQueued) {
            this.removeEntranceTicket();
        }
        this.entranceQueued = false;
        this.entranceStarted = 0;
        Arrays.fill(this.turnAt, 0L);
        for (int plate = 0; plate < COUNT; plate++) {
            this.swing(plate, 0.0F, TURN_TICKS / 2);
        }
        if (!this.marks.isEmpty()) {
            this.marks.clear();
            this.version++;
        }
    }

    public Vec3 middle(int plate) {
        BlockPos center = this.cage.plateCenter(plate);
        return new Vec3(center.getX(), 0.0D, center.getZ());
    }

    private void tick() {
        long now = this.level.getGameTime();
        if (now % STRAY_CHECK_TICKS == 0L || !this.entranceQueued
                && QueenCages.get(this.level).entranceTiles(this.cage.id()) > 0) {
            this.adoptStrays();
        }
        this.queueEntrance(now);
        this.dusted = 0;
        for (int plate = 0; plate < COUNT; plate++) {
            TurningSlabEntity slab = this.slabs[plate];
            if (slab != null && (slab.isRemoved() || slab.isSettled())) {
                if ((this.entranceStarted & (1 << plate)) != 0) {
                    if (slab.isSettled()) {
                        this.finishEntranceTile(plate);
                    } else {
                        this.entranceStarted &= ~(1 << plate);
                        this.turnAt[plate] = now + ENTRANCE_WARNING_TICKS;
                        this.show(plate, Rune.TURN, now, this.turnAt[plate]);
                    }
                }
                if (slab.isSettled() && slab.targetAngle() == 180.0F && slab.spec().width() == QueenCageLayout.PLATE) {
                    this.dust(plate);
                }
                this.slabs[plate] = null;
                this.wanted[plate] = Float.NaN;
                this.releaseAt[plate] = 0L;
                this.restUntil[plate] = now + REST_TICKS;
            } else if (slab != null) {
                if (this.releaseAt[plate] != 0L && now >= this.releaseAt[plate]) {
                    this.releaseAt[plate] = 0L;
                    this.swing(plate, 0.0F, TURN_TICKS);
                }
                this.followWanted(plate);
            }
            if (this.turnAt[plate] != 0L && now >= this.turnAt[plate] && this.slabs[plate] == null) {
                this.begin(plate, now);
            }
        }
        if (this.marks.removeIf(mark -> now >= mark.until())) {
            this.version++;
        }
        List<ServerPlayer> inside = new ArrayList<>();
        for (ServerPlayer player : this.level.players()) {
            if (this.cage.inCage(player.getX(), player.getY(), player.getZ())) {
                inside.add(player);
            }
        }
        this.applyPowers(inside);
        this.slowOthers(now);
        this.glint(now);
        this.sync();
    }

    private boolean mayDust() {
        long now = this.level.getGameTime();
        while (!this.dustTimes.isEmpty() && now - this.dustTimes.peekFirst() >= DUST_WINDOW_TICKS) {
            this.dustTimes.removeFirst();
        }
        if (this.dusted++ >= DUST_PER_TICK || this.dustTimes.size() >= MOST_DUST) {
            return false;
        }
        this.dustTimes.addLast(now);
        return true;
    }

    private void dust(int plate) {
        boolean above = false;
        boolean below = false;
        for (ServerPlayer player : this.level.players()) {
            if (this.cage.inCage(player.getX(), player.getY(), player.getZ())) {
                above |= player.getY() >= 0.0D;
                below |= player.getY() < 0.0D;
            }
        }
        Vec3 middle = this.middle(plate);
        if (above && this.mayDust()) {
            BossVfx.play(this.level, BossVfx.QUEEN_DUST, middle.add(0.0D, 1.0D, 0.0D), DUST_SCALE, false);
        }
        if (below && this.mayDust()) {
            BossVfx.play(this.level, BossVfx.QUEEN_DUST, middle.add(0.0D, -1.0D, 0.0D), DUST_SCALE, true);
        }
    }

    private void glint(long now) {
        for (Mark mark : this.marks) {
            boolean shines = mark.rune() == Rune.SLOW || mark.rune() == Rune.STOP;
            if (!shines || now < mark.from() || now >= mark.until() || (now + mark.plate()) % GLINT_TICKS != 0L) {
                continue;
            }
            Vec3 middle = this.middle(mark.plate());
            for (double side = -1.0D; side <= 1.0D; side += 2.0D) {
                this.level.sendParticles(AntarchyObjects.TEMPORAL_GLINT_SLOW.get(), middle.x, side * 1.6D, middle.z, 1, 3.0D, 0.2D, 3.0D, 0.0D);
            }
        }
    }

    private void begin(int plate, long now) {
        long due = this.turnAt[plate];
        boolean byPlayer = this.turnedBy[plate] != null;
        if (this.broken(plate)) {
            this.turnAt[plate] = 0L;
            this.finishEntranceTile(plate);
            return;
        }
        try {
            this.slabs[plate] = TurningSlabs.turn(this.level, this.spec(plate, TurningSlabSpec.Hinge.CENTER, true), 180.0F, TURN_TICKS,
                    MotionPath.Ease.SMOOTH);
        } catch (IllegalArgumentException | IllegalStateException refused) {
            if (now - due >= RETRY_TICKS) {
                this.turnAt[plate] = 0L;
                this.hideTurning(plate);
                int pending = QueenCages.get(this.level).entranceTiles(this.cage.id());
                if (pending > 0 && (pending & (1 << plate)) != 0) {
                    Antarchy.LOGGER.warn("Queen cage {} could not turn entrance tile {}: {}",
                            this.cage.id(), plate, refused.getMessage());
                    this.finishEntranceTile(plate);
                }
            }
            return;
        }
        int pending = QueenCages.get(this.level).entranceTiles(this.cage.id());
        if (pending > 0 && (pending & (1 << plate)) != 0) {
            this.entranceStarted |= 1 << plate;
        }
        this.turnAt[plate] = 0L;
        this.hideTurning(plate);
        this.sound(plate, SoundEvents.PISTON_EXTEND, 3.0F, 0.5F);
        this.sound(plate, BlockSounds.vanilla("block.deepslate.place"), 3.0F, 0.5F);
        if (this.listener != null) {
            this.listener.turned(plate, byPlayer);
        }
    }

    private void adoptStrays() {
        for (TurningSlabEntity slab : TurningSlabs.active(this.level)) {
            BlockPos corner = slab.spec().minCorner();
            int plate = this.cage.plateIndex(corner.getX(), corner.getZ());
            if (plate >= 0 && corner.getY() == -1 && this.slabs[plate] == null) {
                int pending = QueenCages.get(this.level).entranceTiles(this.cage.id());
                if (pending > 0 && (pending & (1 << plate)) != 0 && slab.targetAngle() == 180.0F) {
                    this.slabs[plate] = slab;
                    this.entranceStarted |= 1 << plate;
                    this.turnAt[plate] = 0L;
                    this.hideTurning(plate);
                } else if (slab.phase() == TurningSlabEntity.Phase.HELD) {
                    this.slabs[plate] = slab;
                    this.swing(plate, 0.0F, TURN_TICKS);
                }
            }
        }
    }

    private void latchHit(ServerPlayer player, BlockPos pos) {
        if (QueenCages.get(this.level).entranceTiles(this.cage.id()) > 0) {
            return;
        }
        long now = this.level.getGameTime();
        for (int plate = 0; plate < COUNT; plate++) {
            if (this.levered(plate) && this.nearLatch(this.slabs[plate], Vec3.atCenterOf(pos))) {
                if (this.listener != null && this.listener.struck(plate, player)) {
                    this.ring(pos, 1.4F);
                }
                return;
            }
        }
        int plate = this.cage.plateIndex(pos.getX(), pos.getZ());
        if (plate < 0 || pos.getY() < -1 || pos.getY() > 0 || !this.isLatch(plate, pos)) {
            return;
        }
        if (this.listener != null && this.listener.struck(plate, player)) {
            this.ring(pos, 1.4F);
            return;
        }
        if (!this.free(plate) || now < this.restUntil[plate]) {
            return;
        }
        this.turnAt[plate] = now + LATCH_DELAY_TICKS;
        this.turnedBy[plate] = player.getUUID();
        this.ring(pos, 0.8F);
    }

    private void ring(BlockPos pos, float pitch) {
        this.level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, pitch);
        this.level.playSound(null, pos, BlockSounds.vanilla("block.amethyst_cluster.break"), SoundSource.BLOCKS, 1.5F, pitch);
        this.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 12, 0.5D, 0.5D, 0.5D, 0.1D);
    }

    private boolean isLatch(int plate, BlockPos pos) {
        BoundingBox box = this.cage.plateFootprint(plate);
        return isLatchCell(pos.getX() - box.minX(), pos.getZ() - box.minZ());
    }

    static boolean isLatchCell(int x, int z) {
        for (int[] latch : LATCHES) {
            if (x == latch[0] && z == latch[1]) {
                return true;
            }
        }
        return false;
    }

    private boolean nearLatch(TurningSlabEntity slab, Vec3 at) {
        BlockPos corner = slab.spec().minCorner();
        for (int[] latch : LATCHES) {
            Vec3 rest = new Vec3(corner.getX() + latch[0] + 0.5D, corner.getY() + 1.0D, corner.getZ() + latch[1] + 0.5D);
            if (slab.turned(rest.subtract(slab.position())).add(slab.position()).distanceToSqr(at) <= LATCH_REACH * LATCH_REACH) {
                return true;
            }
        }
        return false;
    }

    private TurningSlabSpec spec(int plate, TurningSlabSpec.Hinge hinge, boolean carry) {
        return this.spec(plate, TurningSlabSpec.Axis.X, hinge, carry);
    }

    private TurningSlabSpec spec(int plate, TurningSlabSpec.Axis axis, TurningSlabSpec.Hinge hinge, boolean carry) {
        BoundingBox box = this.cage.plateFootprint(plate);
        return new TurningSlabSpec(new BlockPos(box.minX(), box.minY(), box.minZ()), QueenCageLayout.PLATE, 2, QueenCageLayout.PLATE,
                axis, hinge, carry);
    }

    private void applyPowers(List<ServerPlayer> inside) {
        Map<UUID, ServerPlayer> wading = new HashMap<>();
        Map<UUID, ServerPlayer> slowed = new HashMap<>();
        for (ServerPlayer player : inside) {
            if (player.isSpectator() || player.isCreative() || player.isPassenger() || Math.abs(Math.abs(player.getY()) - 1.0D) > STANDING) {
                continue;
            }
            int plate = this.cage.plateIndex(player.getBlockX(), player.getBlockZ());
            if (plate >= 0 && this.bites(plate, Rune.HEAVY)) {
                wading.put(player.getUUID(), player);
            }
            if (plate >= 0 && this.bites(plate, Rune.SLOW)) {
                slowed.put(player.getUUID(), player);
            }
        }
        this.heavy.forEach((id, player) -> {
            if (!wading.containsKey(id)) {
                modify(player, Attributes.MOVEMENT_SPEED, HEAVY_SPEED, 0.0D);
                modify(player, Attributes.JUMP_STRENGTH, HEAVY_JUMP, 0.0D);
            }
        });
        wading.forEach((id, player) -> {
            modify(player, Attributes.MOVEMENT_SPEED, HEAVY_SPEED, WADE);
            modify(player, Attributes.JUMP_STRENGTH, HEAVY_JUMP, -1.0D);
        });
        this.heavy.clear();
        this.heavy.putAll(wading);
        this.slow.forEach((id, player) -> {
            if (!slowed.containsKey(id)) {
                TimeDilationApi.clearPersonalRate(player, SLOW_KEY);
            }
        });
        slowed.forEach((id, player) -> {
            if (!this.slow.containsKey(id)) {
                TimeDilationApi.setPersonalRate(player, SLOW_KEY, SLOW_RATE);
            }
        });
        this.slow.clear();
        this.slow.putAll(slowed);
    }

    private void slowOthers(long now) {
        Map<UUID, Entity> slowed = new HashMap<>();
        for (Mark mark : this.marks) {
            if (mark.rune() != Rune.SLOW || now < mark.from() + GRACE_TICKS || now >= mark.until()) {
                continue;
            }
            for (Entity entity : this.level.getEntities((Entity) null, AABB.of(this.cage.plateFootprint(mark.plate())).inflate(0.0D, SLOW_HEIGHT, 0.0D),
                    QueenCagePlates::slowable)) {
                slowed.put(entity.getUUID(), entity);
            }
        }
        this.dragged.forEach((id, entity) -> {
            if (!slowed.containsKey(id)) {
                TimeDilationApi.clearPersonalRate(entity, SLOW_KEY);
            }
        });
        slowed.forEach((id, entity) -> {
            if (!this.dragged.containsKey(id)) {
                TimeDilationApi.setPersonalRate(entity, SLOW_KEY, SLOW_RATE);
            }
        });
        this.dragged.clear();
        this.dragged.putAll(slowed);
    }

    private static boolean slowable(Entity entity) {
        return entity instanceof Mob && !(entity instanceof QueenEntity)
                || entity instanceof Projectile projectile && !(projectile.getOwner() instanceof QueenEntity);
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (current != null && current.amount() == amount) {
            return;
        }
        instance.removeModifier(id);
        if (amount != 0.0D) {
            instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private void sync() {
        this.sent.keySet().removeIf(id -> this.level.getPlayerByUUID(id) == null);
        List<Long> flat = null;
        for (ServerPlayer player : this.level.players()) {
            boolean near = Math.max(Math.abs(player.getX() - this.cage.centerX()), Math.abs(player.getZ() - this.cage.centerZ())) <= SYNC_RANGE;
            if (!near) {
                this.sent.remove(player.getUUID());
                continue;
            }
            if (this.sent.getOrDefault(player.getUUID(), 0) == this.version) {
                continue;
            }
            if (flat == null) {
                flat = new ArrayList<>(this.marks.size() * 4);
                for (Mark mark : this.marks) {
                    flat.addAll(List.of((long) mark.plate(), (long) mark.rune().ordinal(), mark.from(), mark.until()));
                }
            }
            this.sent.put(player.getUUID(), this.version);
            AntarchyNetwork.sendToPlayer(player, new QueenPlatesPayload(this.cage.centerX(), this.cage.centerZ(), flat));
        }
    }

    private void sound(int plate, SoundEvent sound, float volume, float pitch) {
        Vec3 at = this.middle(plate);
        this.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    public enum Rune {
        CROWN(3),
        TURN(4),
        HEAVY(0),
        TEAR(1),
        SLOW(0),
        STOP(2);

        private final int urgency;

        Rune(int urgency) {
            this.urgency = urgency;
        }
    }

    public record Mark(int plate, Rune rune, long from, long until) {
    }

    public interface Listener {
        void turned(int plate, boolean byPlayer);

        void broke(int plate);

        boolean struck(int plate, ServerPlayer player);
    }
}
