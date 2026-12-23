package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.client.hive.HiveCrowd;
import com.craisinlord.antarchy.content.enchantment.ImplantBond;
import com.craisinlord.antarchy.content.horde.CavarynHordeDefinitions;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class AntzillaHiveEntity extends Entity {
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> MOOD_AT = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> BEAT_AT = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> BEAT = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEIGHT = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FED = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CROWN = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> LEFT_FIRST = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LEFT_REST = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> HEAVED_AT = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> HEAVER = SynchedEntityData.defineId(AntzillaHiveEntity.class, EntityDataSerializers.INT);

    private static final int[] BEATS = {12, 10, 8};
    private static final double CROWD_RADIUS = 52.0D;
    private static final double BIG_MARK = 5.5D;
    private static final int STAMP_TICKS = 34;
    private static final int HUSH_TICKS = 8;
    private static final int CHEER_TICKS = 30;
    private static final int COWER_TICKS = 24;
    private static final int ARCHES_FROM = 24;
    private static final int ARCHES_PER_TICK = 60;
    private static final int STRAY_CHECK_TICKS = 20;
    private static final double STRAY_WIDEST = 4.0D;
    private static final int WARNING_TICKS = 24;
    private static final int GUARD_EVERY_TICKS = 10;
    private static final int GUARDS_AT_ONCE = 5;
    private static final int GUARDS_PER_CLIMB = 10;
    private static final int GUARDS_IN_ALL = 15;
    private static final double GUARD_RANGE = 22.0D;
    private static final int CLIMB_FORGOTTEN_TICKS = 160;
    private static final int GUARDS_LEAVE_TICKS = 100;
    private static final double GUARD_LEASH = 110.0D;
    private static final int CARRIERS = 3;
    private static final int MOST_CARRIERS = 6;
    private static final int CARRIER_GAP_TICKS = 44;
    private static final int FIRST_CARRIER_TICKS = 24;
    private static final int OFFERING_LONGEST_TICKS = 24 * 20;
    private static final int LEAST_AIMED = 1;
    private static final int MORE_AIMED = 3;
    private static final int LAST_BEAT = 42;
    private static final int AFTERMATH_TICKS = 60;
    private static final int LEAVING_TICKS = 60;
    private static final int LOST_TICKS = 200;
    private static final double SEARCH_RANGE = 48.0D;
    private static final int UNBURY_EVERY_TICKS = 4;

    @Nullable
    private UUID bossId;
    @Nullable
    private HiveCarver carver;
    @Nullable
    private List<BlockPos> arches;
    private int archesBuilt;
    private Stage stage = Stage.CARVING;
    private int stageTicks;
    private int lost;
    private long cheerUntil;
    private long cowerUntil;
    private int brokenParts;
    private int quietSince;
    private final Map<UUID, Integer> guards = new HashMap<>();
    private final Map<UUID, Climb> climbs = new HashMap<>();
    private int offeringTicks = -1;
    private int sent;
    private int wanted;

    public AntzillaHiveEntity(EntityType<? extends AntzillaHiveEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Nullable
    static AntzillaHiveEntity around(ServerLevel level, BlockPos center, AntzillaEntity boss) {
        if (!HiveCarver.fits(level, center)) {
            return null;
        }
        List<AntzillaHiveEntity> others = within(level, Vec3.atBottomCenterOf(center), HiveShape.WALL * 2.0D);
        if (others.stream().anyMatch(AntzillaHiveEntity::fighting)) {
            return null;
        }
        others.forEach(AntzillaHiveEntity::end);
        AntzillaHiveEntity hive = new AntzillaHiveEntity(AntarchyObjects.ANTZILLA_HIVE.get(), level);
        hive.setPos(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D);
        hive.bossId = boss.getUUID();
        hive.carver = HiveCarver.at(level, center);
        hive.entityData.set(HEIGHT, hive.carver.height());
        hive.entityData.set(MOOD_AT, level.getGameTime());
        level.addFreshEntity(hive);
        hive.burrowStrays(level);
        return hive;
    }

    private static List<AntzillaHiveEntity> within(Level level, Vec3 at, double range) {
        return level.getEntitiesOfClass(AntzillaHiveEntity.class, new AABB(at, at).inflate(range));
    }

    public static boolean fightNear(Level level, Vec3 at) {
        return within(level, at, HiveShape.LONGEST_EXIT).stream().anyMatch(AntzillaHiveEntity::fighting);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MOOD, HiveMood.BURIED.ordinal());
        builder.define(MOOD_AT, 0L);
        builder.define(BEAT_AT, 0L);
        builder.define(BEAT, BEATS[0]);
        builder.define(HEIGHT, HiveShape.FULL_HEIGHT);
        builder.define(FED, 0);
        builder.define(CROWN, false);
        builder.define(LEFT_FIRST, 0L);
        builder.define(LEFT_REST, 0L);
        builder.define(HEAVED_AT, 0L);
        builder.define(HEAVER, -1);
    }

    public HiveMood mood() {
        return HiveMood.byId(this.entityData.get(MOOD));
    }

    public double beats(double time) {
        return (time - this.entityData.get(BEAT_AT)) / this.entityData.get(BEAT);
    }

    public int beatTicks() {
        return this.entityData.get(BEAT);
    }

    public int height() {
        return this.entityData.get(HEIGHT);
    }

    public boolean crowned() {
        return this.entityData.get(CROWN);
    }

    public int fed() {
        return this.entityData.get(FED);
    }

    public boolean empty(int seat) {
        long left = this.entityData.get(seat < Long.SIZE ? LEFT_FIRST : LEFT_REST);
        return (left & 1L << (seat % Long.SIZE)) != 0L;
    }

    private void leaveSeat(int seat, boolean gone) {
        EntityDataAccessor<Long> which = seat < Long.SIZE ? LEFT_FIRST : LEFT_REST;
        long bit = 1L << (seat % Long.SIZE);
        long left = this.entityData.get(which);
        this.entityData.set(which, gone ? left | bit : left & ~bit);
    }

    private void setMood(HiveMood mood) {
        if (this.mood() != mood) {
            this.entityData.set(MOOD, mood.ordinal());
            this.entityData.set(MOOD_AT, this.level().getGameTime());
        }
    }

    boolean ready() {
        return this.stage != Stage.CARVING;
    }

    public boolean fighting() {
        return this.stage == Stage.CARVING || this.stage == Stage.WATCHING;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            HiveCrowd.tick(this);
            return;
        }
        this.stageTicks++;
        this.buildArches(level);
        switch (this.stage) {
            case CARVING -> this.carve(level);
            case WATCHING -> this.watch(level);
            case AFTERMATH -> this.settle(level);
            case LEAVING -> this.leave(level);
        }
    }

    private void become(Stage stage) {
        this.stage = stage;
        this.stageTicks = 0;
    }

    @Nullable
    private AntzillaEntity findBoss(ServerLevel level) {
        return this.bossId != null && level.getEntity(this.bossId) instanceof AntzillaEntity boss && boss.isAlive() ? boss : null;
    }

    @Nullable
    private AntzillaEntity followBoss(ServerLevel level) {
        AntzillaEntity boss = this.findBoss(level);
        if (boss != null) {
            boss.joinHive(this);
            this.lost = 0;
        } else if (level.hasNearbyAlivePlayer(this.getX(), this.getY(), this.getZ(), SEARCH_RANGE) && ++this.lost > LOST_TICKS) {
            this.end();
        }
        return boss;
    }

    private void carve(ServerLevel level) {
        this.followBoss(level);
        if (this.stage != Stage.CARVING) {
            return;
        }
        this.breakFalls(level);
        if (this.carver != null) {
            this.carver.tick(level);
            if (this.stageTicks % UNBURY_EVERY_TICKS == 0) {
                this.unbury(level);
            }
            if (!this.carver.done()) {
                return;
            }
            this.carver = null;
        }
        this.become(Stage.WATCHING);
    }

    private void breakFalls(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (this.distanceFromMiddle(player) < HiveShape.LONGEST_EXIT && Math.abs(player.getY() - this.getY()) < HiveShape.LONGEST_EXIT) {
                player.resetFallDistance();
            }
        }
    }

    private void unbury(ServerLevel level) {
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, this.pit().inflate(HiveShape.TUNNEL - CROWD_RADIUS, 0.0D, HiveShape.TUNNEL - CROWD_RADIUS))) {
            if (body instanceof AntzillaEntity || body.isPassenger() || body.noPhysics || body.isSpectator() || level.noCollision(body, body.getBoundingBox().deflate(0.05D))) {
                continue;
            }
            double x = body.getX() - this.getX();
            double z = body.getZ() - this.getZ();
            double r = Math.sqrt(x * x + z * z);
            double in = r > HiveShape.RIM - 1.5D ? (HiveShape.RIM - 1.5D) / r : 1.0D;
            Vec3 free = this.position().add(x * in, HiveShape.floor(x * in, z * in), z * in);
            if (free.y > body.getY() && level.noCollision(body, body.getBoundingBox().move(free.subtract(body.position())).move(0.0D, 0.05D, 0.0D))) {
                body.teleportTo(free.x, free.y, free.z);
            }
        }
    }

    private double distanceFromMiddle(Entity entity) {
        return Math.sqrt(Mth.square(entity.getX() - this.getX()) + Mth.square(entity.getZ() - this.getZ()));
    }

    private void buildArches(ServerLevel level) {
        if (this.stage != Stage.WATCHING || this.stageTicks < ARCHES_FROM) {
            return;
        }
        if (this.arches == null) {
            this.arches = HiveShape.arches(this.height());
        }
        BlockState chitin = AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState();
        for (int i = 0; i < ARCHES_PER_TICK && this.archesBuilt < this.arches.size(); i++) {
            BlockPos at = this.arches.get(this.archesBuilt++).offset(this.blockPosition());
            if (level.isLoaded(at) && level.getBlockState(at).isAir()) {
                level.setBlock(at, chitin, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private void dropArches(ServerLevel level) {
        if (this.arches == null) {
            this.arches = HiveShape.arches(this.height());
        }
        for (int i = 0; i < ARCHES_PER_TICK && this.archesBuilt > 0; i++) {
            BlockPos at = this.arches.get(--this.archesBuilt).offset(this.blockPosition());
            BlockState there = level.isLoaded(at) ? level.getBlockState(at) : Blocks.AIR.defaultBlockState();
            if (there.is(AntarchyObjects.CHITIN_BLOCK.get())) {
                if (i == 0) {
                    level.levelEvent(2001, at, Block.getId(there));
                }
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private void watch(ServerLevel level) {
        AntzillaEntity boss = this.followBoss(level);
        if (boss == null) {
            return;
        }
        long now = level.getGameTime();
        this.noticeHits(level, boss, now);
        this.setMood(this.reaction(boss, now));
        this.keepTime(boss, now);
        this.tickOffering(level, boss);
        this.tickGuards(level);
        if (this.stageTicks % STRAY_CHECK_TICKS == 0) {
            this.burrowStrays(level);
        }
    }

    private void noticeHits(ServerLevel level, AntzillaEntity boss, long now) {
        int broken = 0;
        for (AntzillaPart part : AntzillaPart.values()) {
            broken += boss.partBroken(part) ? 1 : 0;
        }
        if (broken > this.brokenParts) {
            this.cowerUntil = now + COWER_TICKS;
        }
        this.brokenParts = broken;
        for (ServerPlayer player : level.players()) {
            if (player.getLastHurtByMob() == boss && player.tickCount - player.getLastHurtByMobTimestamp() <= 1
                    && this.distanceFromMiddle(player) < HiveShape.RIM) {
                this.cheerUntil = now + CHEER_TICKS;
            }
        }
    }

    private HiveMood reaction(AntzillaEntity boss, long now) {
        double time = boss.actionTime(now);
        switch (boss.action()) {
            case BURIED -> {
                return HiveMood.BURIED;
            }
            case EMERGE -> {
                if (time >= 8.0D && !this.crowned()) {
                    this.entityData.set(CROWN, true);
                }
                return time < 6.0D ? HiveMood.BURIED : time < 8.4D ? HiveMood.PEEKING : HiveMood.CHEERING;
            }
            case MELTDOWN -> {
                return time < 0.5D ? HiveMood.COWERING : HiveMood.FLED;
            }
            case SCREAM -> {
                return time < 0.6D || time > 15.0D ? HiveMood.COWERING : HiveMood.HIDING;
            }
            case MISFIRE -> {
                return time < 0.7D ? HiveMood.COWERING : time < 5.2D ? HiveMood.STOPPED : HiveMood.STAMPING;
            }
            case GRAB_CAUGHT -> {
                return time > GrabAttack.SLAM - 0.4D && time < GrabAttack.SLAM ? HiveMood.HUSHED : time > 1.7D ? HiveMood.CHEERING : HiveMood.STAMPING;
            }
            case ROAR -> {
                return HiveMood.CHEERING;
            }
            default -> {
            }
        }
        if (!this.crowned()) {
            this.entityData.set(CROWN, true);
        }
        if (now < this.cowerUntil) {
            return HiveMood.COWERING;
        }
        long next = Long.MAX_VALUE;
        for (GroundMark mark : boss.strikesAhead()) {
            if (mark.strike() >= now && mark.reach() >= BIG_MARK) {
                next = Math.min(next, mark.strike() - now);
            }
        }
        if (next <= STAMP_TICKS) {
            return next <= HUSH_TICKS ? HiveMood.HUSHED : HiveMood.STAMPING;
        }
        return now < this.cheerUntil ? HiveMood.CHEERING : HiveMood.DANCING;
    }

    private void keepTime(AntzillaEntity boss, long now) {
        if (!this.crowned()) {
            this.entityData.set(BEAT_AT, now);
            return;
        }
        int beat = BEATS[Math.clamp(boss.stage() - AntzillaEntity.CLAWS, 0, BEATS.length - 1)];
        if (beat != this.beatTicks() && (now - this.entityData.get(BEAT_AT)) % (this.beatTicks() * 4L) == 0L) {
            this.entityData.set(BEAT_AT, now);
            this.entityData.set(BEAT, beat);
        }
    }

    private void burrowStrays(ServerLevel level) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, this.pit(), mob -> this.strays(level, mob))) {
            this.burrow(level, mob);
        }
    }

    public AABB pit() {
        return new AABB(this.position(), this.position()).inflate(CROWD_RADIUS, 4.0D, CROWD_RADIUS).expandTowards(0.0D, this.height(), 0.0D);
    }

    private boolean strays(ServerLevel level, Mob mob) {
        return !this.guards.containsKey(mob.getUUID()) && !mob.isPersistenceRequired() && !mob.hasCustomName() && !mob.isLeashed()
                && !mob.isPassenger() && !mob.isVehicle() && mob.getBbWidth() < STRAY_WIDEST
                && !(mob instanceof OwnableEntity pet && pet.getOwnerReference() != null) && !ImplantBond.isHatchling(mob)
                && CavarynHordeDefinitions.isConfiguredHordeType(level, mob.getType());
    }

    private void burrow(ServerLevel level, Mob mob) {
        BlockState ground = level.getBlockState(mob.getOnPos());
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), mob.getX(), mob.getY() + 0.2D, mob.getZ(),
                    14, mob.getBbWidth() * 0.4D, 0.15D, mob.getBbWidth() * 0.4D, 0.1D);
        }
        level.playSound(null, mob.blockPosition(), BlockSounds.vanilla("block.rooted_dirt.break"), SoundSource.HOSTILE, 0.7F, 0.7F);
        mob.discard();
    }

    boolean holds(Entity entity) {
        double up = entity.getY() - this.getY();
        return this.distanceFromMiddle(entity) < HiveShape.RIM && up > -4.0D && up < this.height();
    }

    public boolean climbing(Player player) {
        double r = this.distanceFromMiddle(player);
        double up = player.getY() - this.getY();
        return !player.isCreative() && !player.isSpectator() && player.isAlive()
                && (r <= HiveShape.WALL ? r > HiveShape.FLOOR + 0.5D && up > 0.5D && up < this.height()
                : HiveShape.nearTunnel(player.getX() - this.getX(), player.getZ() - this.getZ(), r, up));
    }

    private void tickGuards(ServerLevel level) {
        boolean anyone = false;
        for (ServerPlayer player : level.players()) {
            Climb climb = this.climbs.computeIfAbsent(player.getUUID(), id -> new Climb());
            if (!this.climbing(player)) {
                climb.ticks = 0;
                if (++climb.away > CLIMB_FORGOTTEN_TICKS) {
                    climb.called = 0;
                }
                continue;
            }
            anyone = true;
            climb.away = 0;
            if (++climb.ticks > WARNING_TICKS && climb.ticks % GUARD_EVERY_TICKS == 0 && climb.called < GUARDS_PER_CLIMB
                    && this.guards.size() < GUARDS_IN_ALL && this.guardsOn(level, player) < GUARDS_AT_ONCE && this.callGuard(level, player)) {
                climb.called++;
            }
        }
        this.climbs.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
        this.quietSince = anyone ? 0 : this.quietSince + 1;
        boolean home = this.quietSince > GUARDS_LEAVE_TICKS;
        this.guards.entrySet().removeIf(guard -> {
            Entity entity = level.getEntity(guard.getKey());
            if (entity == null && this.stageTicks % LOST_TICKS == 0) {
                this.leaveSeat(guard.getValue(), false);
                return true;
            }
            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                return entity != null;
            }
            if (home || this.distanceFromMiddle(mob) > GUARD_LEASH) {
                this.leaveSeat(guard.getValue(), false);
                this.burrow(level, mob);
                return true;
            }
            return false;
        });
    }

    private int guardsOn(ServerLevel level, Player player) {
        int count = 0;
        for (UUID id : this.guards.keySet()) {
            if (level.getEntity(id) instanceof Mob mob && mob.getTarget() == player) {
                count++;
            }
        }
        return count;
    }

    private boolean ducked(HiveSeats.Seat seat) {
        return this.level().getNearestPlayer(this.getX() + seat.x(), this.getY() + HiveShape.floor(seat.x(), seat.z()), this.getZ() + seat.z(),
                seat.shy() + HiveSeats.CALM_MARGIN, false) != null;
    }

    private boolean callGuard(ServerLevel level, ServerPlayer player) {
        int nearest = -1;
        double closest = GUARD_RANGE * GUARD_RANGE;
        for (int i = 0; i < HiveSeats.ALL.size(); i++) {
            HiveSeats.Seat seat = HiveSeats.ALL.get(i);
            if (!seat.kind().fights() || this.empty(i)) {
                continue;
            }
            double distance = Mth.square(this.getX() + seat.x() - player.getX()) + Mth.square(this.getZ() + seat.z() - player.getZ());
            if (distance < closest && !this.ducked(seat)) {
                closest = distance;
                nearest = i;
            }
        }
        if (nearest < 0) {
            return false;
        }
        HiveSeats.Seat seat = HiveSeats.ALL.get(nearest);
        Entity made = BuiltInRegistries.ENTITY_TYPE.getValue(seat.kind().id()).create(level, EntitySpawnReason.EVENT);
        if (!(made instanceof Mob mob)) {
            return false;
        }
        Vec3 at = this.position().add(seat.x(), HiveShape.floor(seat.x(), seat.z()), seat.z());
        float yaw = (float) -Math.toDegrees(Math.atan2(player.getX() - at.x, player.getZ() - at.z));
        mob.snapTo(at.x, at.y, at.z, yaw, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.EVENT, null);
        mob.setTarget(player);
        if (!level.addFreshEntity(mob)) {
            return false;
        }
        this.guards.put(mob.getUUID(), nearest);
        this.leaveSeat(nearest, true);
        return true;
    }

    void startOffering() {
        this.offeringTicks = 0;
        this.sent = 0;
        this.entityData.set(FED, 0);
        int players = 0;
        for (Player player : this.level().players()) {
            players += this.holds(player) && !player.isCreative() && !player.isSpectator() ? 1 : 0;
        }
        this.wanted = Math.clamp(CARRIERS + players - 1, CARRIERS, MOST_CARRIERS);
    }

    boolean offering() {
        return this.offeringTicks >= 0;
    }

    boolean hungry() {
        return this.stage == Stage.WATCHING && this.offering();
    }

    private void tickOffering(ServerLevel level, AntzillaEntity boss) {
        if (!this.offering()) {
            return;
        }
        if (boss.stage() != AntzillaEntity.METEORS) {
            this.offeringTicks = -1;
            return;
        }
        this.offeringTicks++;
        if (this.sent < this.wanted && this.offeringTicks >= FIRST_CARRIER_TICKS + this.sent * CARRIER_GAP_TICKS) {
            int ramps = HiveShape.MOUTHS / 2;
            int first = Mth.floor((boss.facingAngle() + Math.PI * 0.75D) / (Math.PI * 2.0D) * ramps);
            int ramp = Math.floorMod(first + this.sent * ramps / this.wanted, ramps);
            level.addFreshEntity(HiveOfferingEntity.carry(level, this, boss, HiveOfferingEntity.Meal.SHOWER, HiveShape.mouthAngle(ramp * 2)));
            this.sent++;
        }
        boolean carried = this.sent < this.wanted || !level.getEntitiesOfClass(HiveOfferingEntity.class, this.pit(), HiveOfferingEntity::carrying).isEmpty();
        if (!carried || this.offeringTicks > OFFERING_LONGEST_TICKS) {
            this.offeringTicks = -1;
        }
    }

    Vec3 mealFor(Vec3 from) {
        boolean onRamp = Mth.square(from.x - this.getX()) + Mth.square(from.z - this.getZ()) > Mth.square(HiveShape.FLOOR - 1.0D);
        return !onRamp && this.level() instanceof ServerLevel level && this.findBoss(level) instanceof AntzillaEntity boss ? boss.position() : this.position();
    }

    int showerAim() {
        return LEAST_AIMED + Math.round((float) MORE_AIMED * this.fed() / Math.max(1, this.wanted));
    }

    void delivered(ServerLevel level) {
        this.entityData.set(FED, this.fed() + 1);
        AntzillaEntity boss = this.findBoss(level);
        if (boss != null) {
            boss.fedByHive();
        }
        this.cheerUntil = level.getGameTime() + CHEER_TICKS;
    }

    void cheers() {
        this.cheerUntil = this.level().getGameTime() + CHEER_TICKS;
    }

    int callBeetle(double toward) {
        int first = (int) Math.round(toward / (Math.PI * 2.0D) * HiveShape.LEDGES);
        for (int i = 0; i < HiveShape.LEDGES; i++) {
            int ledge = Math.floorMod(first + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2), HiveShape.LEDGES);
            int seat = HiveSeats.ALL.size() - HiveShape.LEDGES + ledge;
            if (!this.empty(seat) && !this.ducked(HiveSeats.ALL.get(seat))) {
                this.entityData.set(HEAVED_AT, this.level().getGameTime());
                this.entityData.set(HEAVER, seat);
                return ledge;
            }
        }
        return -1;
    }

    public int sinceHeave(int seat) {
        return this.entityData.get(HEAVER) == seat ? (int) (this.level().getGameTime() - this.entityData.get(HEAVED_AT)) : -1;
    }

    void spilled() {
        this.cowerUntil = this.level().getGameTime() + COWER_TICKS / 2;
    }

    void bossDied() {
        this.become(Stage.AFTERMATH);
        this.offeringTicks = -1;
        this.dismissGuards();
        this.setMood(HiveMood.FLED);
        this.entityData.set(CROWN, false);
    }

    private void dismissGuards() {
        if (this.level() instanceof ServerLevel level) {
            this.guards.forEach((id, seat) -> {
                if (level.getEntity(id) instanceof Mob mob && mob.isAlive()) {
                    this.leaveSeat(seat, false);
                    this.burrow(level, mob);
                }
            });
        }
        this.guards.clear();
    }

    private void settle(ServerLevel level) {
        this.dropArches(level);
        if (this.stageTicks == LAST_BEAT) {
            level.playSound(null, this.getX(), this.getY() + 6.0D, this.getZ(), AntzillaSounds.HEARTBEAT.get(), SoundSource.HOSTILE, 6.0F, 0.55F);
        }
        if (this.stageTicks >= AFTERMATH_TICKS) {
            this.become(Stage.LEAVING);
        }
        if (this.stageTicks % STRAY_CHECK_TICKS == 0) {
            this.burrowStrays(level);
        }
    }

    void end() {
        if (this.stage != Stage.LEAVING) {
            this.dismissGuards();
            this.entityData.set(CROWN, false);
            this.become(Stage.LEAVING);
        }
    }

    private void leave(ServerLevel level) {
        this.setMood(HiveMood.FLED);
        this.dropArches(level);
        if (this.stageTicks > LEAVING_TICKS && this.archesBuilt <= 0) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.bossId = input.read("Boss", UUIDUtil.CODEC).orElse(null);
        this.carver = input.read("Carver", CompoundTag.CODEC).map(HiveCarver::load).orElse(null);
        this.stage = Stage.byId(input.getIntOr("Stage", 0));
        this.stageTicks = input.getIntOr("StageTicks", 0);
        this.archesBuilt = input.getIntOr("Arches", 0);
        this.brokenParts = input.getIntOr("Broken", 0);
        this.offeringTicks = input.getIntOr("Offering", -1);
        this.sent = input.getIntOr("Sent", 0);
        this.wanted = input.getIntOr("Wanted", 0);
        this.entityData.set(HEIGHT, input.getIntOr("Height", 0));
        this.entityData.set(FED, input.getIntOr("Fed", 0));
        this.entityData.set(CROWN, input.getBooleanOr("Crown", false));
        this.entityData.set(MOOD, input.getIntOr("Mood", 0));
        this.entityData.set(MOOD_AT, this.level().getGameTime());
        this.entityData.set(BEAT_AT, this.level().getGameTime());
        this.entityData.set(LEFT_FIRST, input.getLongOr("LeftFirst", 0L));
        this.entityData.set(LEFT_REST, input.getLongOr("LeftRest", 0L));
        this.guards.clear();
        for (ValueInput guard : input.childrenListOrEmpty("Guards")) {
            guard.read("Id", UUIDUtil.CODEC).ifPresent(id -> this.guards.put(id, guard.getIntOr("Seat", 0)));
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("Boss", UUIDUtil.CODEC, this.bossId);
        if (this.carver != null) {
            output.store("Carver", CompoundTag.CODEC, this.carver.save());
        }
        output.putInt("Stage", this.stage.ordinal());
        output.putInt("StageTicks", this.stageTicks);
        output.putInt("Arches", this.archesBuilt);
        output.putInt("Broken", this.brokenParts);
        if (this.offering()) {
            output.putInt("Offering", this.offeringTicks);
        }
        output.putInt("Sent", this.sent);
        output.putInt("Wanted", this.wanted);
        output.putInt("Height", this.height());
        output.putInt("Fed", this.fed());
        output.putBoolean("Crown", this.crowned());
        output.putInt("Mood", this.mood().ordinal());
        output.putLong("LeftFirst", this.entityData.get(LEFT_FIRST));
        output.putLong("LeftRest", this.entityData.get(LEFT_REST));
        ValueOutput.ValueOutputList list = output.childrenList("Guards");
        this.guards.forEach((id, seat) -> {
            ValueOutput guard = list.addChild();
            guard.store("Id", UUIDUtil.CODEC, id);
            guard.putInt("Seat", seat);
        });
    }

    private enum Stage {
        CARVING,
        WATCHING,
        AFTERMATH,
        LEAVING;

        static Stage byId(int id) {
            Stage[] stages = values();
            return stages[Math.clamp(id, 0, stages.length - 1)];
        }
    }

    private static final class Climb {
        private int ticks;
        private int away;
        private int called;
    }
}
