package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class HiveOfferingEntity extends Entity {
    private static final EntityDataAccessor<Long> HIT_AT = SynchedEntityData.defineId(HiveOfferingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> RISES_AT = SynchedEntityData.defineId(HiveOfferingEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(HiveOfferingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LUMP = SynchedEntityData.defineId(HiveOfferingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> MOTION = SynchedEntityData.defineId(HiveOfferingEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final double FROM = 47.0D;
    private static final double REACHES = 10.0D;
    private static final double PACE = 0.24D;
    private static final double FLEES = 0.42D;
    public static final int FLEE_TICKS = 30;
    public static final int RISE_TICKS = 14;
    static final int HEAVE_TICKS = 18;
    static final double LUMP_RADIUS = 5.0D;
    private static final double LUMP_SCOOPED_AT = 42.6D;
    private static final double LUMP_THROWN_AT = 40.4D;
    private static final double LUMP_UNDER = 3.1D;
    private static final double LUMP_THROWN_UP = 6.5D;
    private static final double LUMP_ARC = 7.5D;
    private static final int LUMP_HITS = 3;
    private static final int LIES_TICKS = 90 * 20;
    private static final int BETWEEN_HITS_TICKS = 5;
    private static final int RETURN_TICKS = 11;
    private static final double RETURN_ARC = 3.0D;
    private static final double CHEST_AHEAD = 3.0D;
    private static final double CHEST_UP = 6.0D;
    private static final EntityDimensions LOOSE_SIZE = EntityDimensions.scalable(2.0F, 1.8F);

    @Nullable
    private AntzillaHiveEntity hive;
    @Nullable
    private AntzillaEntity boss;
    private Meal meal = Meal.SHOWER;
    @Nullable
    private MotionPath path;
    @Nullable
    private Player thrower;
    private int hitsLeft = 1;
    private boolean returning;
    private boolean givenUp;
    private int glides;
    private Vec3 glidesTo = Vec3.ZERO;
    private float turnsTo;

    public HiveOfferingEntity(EntityType<? extends HiveOfferingEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static HiveOfferingEntity make(ServerLevel level, @Nullable AntzillaEntity boss, Meal meal, double x, double y, double z, double angle) {
        HiveOfferingEntity offering = new HiveOfferingEntity(AntarchyObjects.HIVE_OFFERING.get(), level);
        offering.boss = boss;
        offering.meal = meal;
        offering.moveTo(x, y, z, (float) -Math.toDegrees(angle), 0.0F);
        return offering;
    }

    static HiveOfferingEntity carry(ServerLevel level, AntzillaHiveEntity hive, @Nullable AntzillaEntity boss, Meal meal, double angle) {
        HiveOfferingEntity offering = make(level, boss, meal, hive.getX() + Math.sin(angle) * FROM, hive.getY() + HiveShape.SHELF_HEIGHT,
                hive.getZ() + Math.cos(angle) * FROM, angle + Math.PI);
        offering.hive = hive;
        return offering;
    }

    static HiveOfferingEntity digUp(ServerLevel level, AntzillaEntity boss, Meal meal, Vec3 at) {
        HiveOfferingEntity offering = make(level, boss, meal, at.x, at.y, at.z, AntzillaFight.angleTo(at, boss.position()));
        offering.entityData.set(RISES_AT, level.getGameTime());
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5D, at.z));
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.2D, at.z, 40, 1.2D, 0.2D, 1.2D, 0.15D);
        }
        offering.playSound(ground.getSoundType().getBreakSound(), 2.0F, 0.6F);
        return offering;
    }

    static HiveOfferingEntity heave(ServerLevel level, AntzillaHiveEntity hive, AntzillaEntity boss, double angle) {
        Vec3 ledge = hive.position().add(0.0D, HiveShape.SHELF_HEIGHT, 0.0D);
        Vec3 under = AntzillaFight.off(ledge, angle, LUMP_SCOOPED_AT).add(0.0D, -LUMP_UNDER, 0.0D);
        Vec3 held = AntzillaFight.off(ledge, angle, LUMP_THROWN_AT).add(0.0D, LUMP_THROWN_UP, 0.0D);
        HiveOfferingEntity lump = make(level, boss, Meal.TEAM, under.x, under.y, under.z, angle + Math.PI);
        lump.entityData.set(LUMP, true);
        lump.entityData.set(FORM, Form.FLYING.ordinal());
        lump.hitsLeft = LUMP_HITS;
        lump.fly(MotionPath.from(BossClock.now(level), under).to(HEAVE_TICKS * 0.35D, under, MotionPath.Ease.LINEAR)
                .to(HEAVE_TICKS, held, MotionPath.Ease.IN).build());
        return lump;
    }

    private static HiveOfferingEntity loose(ServerLevel level, HiveOfferingEntity from) {
        HiveOfferingEntity block = make(level, from.boss, Meal.TEAM, from.getX(), from.getY(), from.getZ(), -Math.toRadians(from.getYRot()));
        block.entityData.set(FORM, Form.LOOSE.ordinal());
        block.entityData.set(HIT_AT, level.getGameTime());
        return block;
    }

    public static BlockState uranium() {
        return BuiltInRegistries.BLOCK.get(Antarchy.id("uranium_block")).defaultBlockState();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HIT_AT, -1L);
        this.entityData.define(RISES_AT, -1L);
        this.entityData.define(FORM, Form.TEAM.ordinal());
        this.entityData.define(LUMP, false);
        this.entityData.define(MOTION, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOTION.equals(key) && this.level().isClientSide) {
            this.path = MotionPath.load(this.entityData.get(MOTION));
        } else if (FORM.equals(key) || LUMP.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.team() || this.lump() ? super.getDimensions(pose) : LOOSE_SIZE;
    }

    public Form form() {
        return Form.byId(this.entityData.get(FORM));
    }

    public boolean team() {
        return this.form() == Form.TEAM;
    }

    public boolean lump() {
        return this.entityData.get(LUMP);
    }

    public boolean carrying() {
        return this.team() && this.entityData.get(HIT_AT) < 0L;
    }

    public float sinceHit(float partialTick) {
        long hit = this.entityData.get(HIT_AT);
        return hit < 0L ? 0.0F : this.level().getGameTime() - hit + partialTick;
    }

    public float buried(float partialTick) {
        long rises = this.entityData.get(RISES_AT);
        return rises < 0L ? 0.0F : Mth.clamp(1.0F - (this.level().getGameTime() - rises + partialTick) / RISE_TICKS, 0.0F, 1.0F);
    }

    Meal meal() {
        return this.meal;
    }

    boolean lyingFor(int ticks) {
        return !this.isRemoved() && this.form() == Form.LOOSE && this.sinceHit(0.0F) >= ticks;
    }

    void giveUp() {
        this.givenUp = true;
    }

    boolean givenUp() {
        return this.givenUp;
    }

    private void fly(MotionPath path) {
        this.path = path;
        this.entityData.set(MOTION, path.save());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.path != null) {
            this.setPos(this.path.at(BossClock.now(this.level())));
        }
        if (!(this.level() instanceof ServerLevel level)) {
            if (this.path == null && this.glides > 0) {
                double share = 1.0D / this.glides--;
                this.setPos(this.position().lerp(this.glidesTo, share));
                this.setYRot(Mth.rotLerp((float) share, this.getYRot(), this.turnsTo));
            }
            if (!this.team()) {
                AntzillaEffects.follow(this);
            }
            return;
        }
        if (this.meal == Meal.SHOWER ? this.hive == null || this.hive.isRemoved() : this.boss == null || !this.boss.isAlive() || this.boss.isRemoved()) {
            this.crumble();
            return;
        }
        switch (this.form()) {
            case TEAM -> this.walk(level);
            case LOOSE -> {
                if (this.lyingFor(LIES_TICKS)) {
                    this.crumble();
                }
            }
            case FLYING -> this.flight(level);
        }
    }

    private boolean wanted() {
        if (this.meal == Meal.SHOWER) {
            return this.hive != null && this.hive.hungry();
        }
        return this.boss != null && this.boss.feeding() != null && this.boss.feeding().wants(this.meal);
    }

    private Vec3 goal() {
        if (this.hive != null && !this.hive.isRemoved()) {
            return this.hive.mealFor(this.position());
        }
        return this.boss == null ? this.position() : this.boss.position();
    }

    private void walk(ServerLevel level) {
        if (this.carrying() && !this.wanted()) {
            this.spill(level);
        }
        if (this.buried(0.0F) > 0.0F) {
            return;
        }
        Vec3 goal = this.goal();
        double angle = Math.atan2(this.getX() - goal.x, this.getZ() - goal.z);
        double r = Math.hypot(this.getX() - goal.x, this.getZ() - goal.z);
        double reaches = this.meal == Meal.SHOWER || this.boss == null ? r : this.position().subtract(this.boss.position()).horizontalDistance();
        r += this.carrying() ? this.meal == Meal.LAST ? -FLEES : -PACE : FLEES;
        double x = goal.x + Math.sin(angle) * r;
        double z = goal.z + Math.cos(angle) * r;
        double ground = GroundSurface.height(level, Mth.floor(x), Mth.floor(z), this.getY());
        this.setPos(x, Double.isNaN(ground) ? this.getY() : ground, z);
        this.setYRot((float) -Math.toDegrees(this.carrying() ? angle + Math.PI : angle));
        if (this.tickCount % 6 == 0) {
            this.playSound(SoundEvents.SPIDER_STEP, 0.8F, 0.8F + this.random.nextFloat() * 0.3F);
        }
        if (this.carrying() && reaches <= REACHES) {
            this.deliver(level);
        } else if (!this.carrying() && this.sinceHit(0.0F) >= FLEE_TICKS) {
            this.discard();
        }
    }

    private void deliver(ServerLevel level) {
        if (this.meal == Meal.SHOWER) {
            if (this.hive != null) {
                this.hive.delivered(level);
            }
        } else if (this.boss != null && this.boss.feeding() != null) {
            this.boss.feeding().eaten(this);
        }
        this.discard();
    }

    void swallowed() {
        if (this.level() instanceof ServerLevel && this.boss != null && this.boss.feeding() != null) {
            this.boss.feeding().eaten(this);
        }
        this.discard();
    }

    void launch(Vec3 spot, int ticks) {
        this.fly(MotionPath.from(BossClock.now(this.level()), this.position()).arc(ticks, spot, MotionPath.Ease.LINEAR, LUMP_ARC).build());
        this.returning = false;
        this.givenUp = false;
        this.entityData.set(HIT_AT, this.level().getGameTime());
        this.playSound(AntzillaSounds.CLANG.get(), 4.0F, 0.6F);
    }

    private void flight(ServerLevel level) {
        if (this.path == null || BossClock.now(level) < this.path.endTime()) {
            return;
        }
        if (this.returning) {
            if (this.boss != null) {
                this.boss.struckByUranium(this.thrower, this.lump() ? HiveFeeding.LUMP_SHARE : HiveFeeding.BLOCK_SHARE);
            }
            this.discard();
        } else if (this.entityData.get(HIT_AT) >= 0L) {
            this.path = null;
            this.entityData.set(MOTION, new CompoundTag());
            this.entityData.set(FORM, Form.LOOSE.ordinal());
            this.entityData.set(HIT_AT, level.getGameTime());
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.glidesTo = new Vec3(x, y, z);
        this.turnsTo = yRot;
        this.glides = steps;
    }

    private void spill(ServerLevel level) {
        this.entityData.set(HIT_AT, level.getGameTime());
        this.crumbs(level);
        this.playSound(SoundEvents.SILVERFISH_HURT, 1.5F, 0.6F);
    }

    private void crumbs(ServerLevel level) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, uranium()), this.getX(), this.getY() + 1.8D, this.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.15D);
        this.playSound(uranium().getSoundType().getBreakSound(), 2.0F, 0.8F);
    }

    void crumble() {
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            this.crumbs(level);
        }
        this.discard();
    }

    private boolean hittable() {
        return this.carrying() ? this.buried(0.0F) <= 0.0F : this.lyingFor(BETWEEN_HITS_TICKS);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getEntity() instanceof Player player) || !this.hittable()) {
            return false;
        }
        if (this.level() instanceof ServerLevel level) {
            this.struck(level, player);
        }
        return true;
    }

    private void struck(ServerLevel level, Player player) {
        if (this.carrying()) {
            this.spill(level);
            if (this.hive != null) {
                this.hive.spilled();
            }
            if (this.boss != null && this.boss.feeding() != null) {
                HiveOfferingEntity block = loose(level, this);
                this.boss.feeding().track(block);
                level.addFreshEntity(block);
            }
            return;
        }
        AntzillaEntity boss = this.boss;
        if (boss == null) {
            return;
        }
        this.playSound(AntzillaSounds.CLANG.get(), 2.0F, this.lump() ? 0.7F + 0.15F * (LUMP_HITS - this.hitsLeft) : 1.0F);
        new AntzillaEffects(level).cracked(this.position().add(0.0D, 1.0D, 0.0D));
        if (--this.hitsLeft > 0) {
            this.entityData.set(HIT_AT, level.getGameTime());
            return;
        }
        this.thrower = player;
        this.returning = true;
        this.entityData.set(FORM, Form.FLYING.ordinal());
        Vec3 chest = boss.position().add(boss.facing().scale(CHEST_AHEAD)).add(0.0D, CHEST_UP, 0.0D);
        this.fly(MotionPath.from(BossClock.now(level), this.position()).arc(RETURN_TICKS, chest, MotionPath.Ease.LINEAR, RETURN_ARC).build());
        AntzillaHiveEntity hive = boss.watchedHive();
        if (hive != null) {
            hive.spilled();
        }
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && (this.carrying() || this.form() == Form.LOOSE);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(7.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    enum Meal {
        SHOWER,
        TEAM,
        FEAST,
        LAST
    }

    public enum Form {
        TEAM,
        LOOSE,
        FLYING;

        static Form byId(int id) {
            Form[] forms = values();
            return forms[Mth.clamp(id, 0, forms.length - 1)];
        }
    }
}
