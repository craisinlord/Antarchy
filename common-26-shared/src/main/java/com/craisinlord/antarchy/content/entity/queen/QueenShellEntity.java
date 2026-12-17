package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.gravity.GravityApi;
import java.util.function.Consumer;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class QueenShellEntity extends QueenPropEntity implements GlimmerEcho {
    public static final int FADE_IN_TICKS = 4;
    public static final int FADE_OUT_TICKS = 6;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> PATH = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Vector3fc> HELD = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> CLUNG = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LIFT = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS_FROM = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS_TO = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> RESIZE_FROM = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> RESIZE_UNTIL = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GLOW_FROM = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> GLOW_UNTIL = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CLOSING = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> HITTABLE = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN = SynchedEntityData.defineId(QueenShellEntity.class, EntityDataSerializers.BOOLEAN);
    private static final Kind[] KINDS = Kind.values();
    private static final int HOLD = 0;
    private static final int FOLLOW = 1;
    private static final int CLING = 2;
    private static final int MAX_LIFE_TICKS = 20 * 60 * 10;
    private static final int SQUASH_TICKS = 8;
    private static final double MIN_BOUNCE_FALL = 0.05D;
    private static final double CORE_HALF = 0.6D;
    private static final long NEVER = Long.MIN_VALUE;

    @Nullable
    private MotionPath path;
    @Nullable
    private Entity owner;
    @Nullable
    private Consumer<Entity> coreHit;

    public QueenShellEntity(EntityType<? extends QueenShellEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static QueenShellEntity spawn(ServerLevel level, Kind kind, Vec3 center, float radius, @Nullable Entity owner) {
        QueenShellEntity shell = new QueenShellEntity(AntarchyObjects.QUEEN_SHELL.get(), level);
        shell.owner = owner;
        shell.entityData.set(KIND, kind.ordinal());
        shell.entityData.set(RADIUS_FROM, radius);
        shell.entityData.set(RADIUS_TO, radius);
        shell.entityData.set(BORN, level.getGameTime());
        shell.entityData.set(UPSIDE_DOWN, owner != null && GravityApi.isGravityInverted(owner));
        shell.hold(center);
        level.addFreshEntity(shell);
        return shell;
    }

    public Kind kind() {
        return KINDS[Math.clamp(this.entityData.get(KIND), 0, KINDS.length - 1)];
    }

    public void follow(MotionPath path) {
        this.path = path;
        this.entityData.set(PATH, BossSyncTags.encode(path.save()));
        this.entityData.set(MODE, FOLLOW);
        this.place();
    }

    public void cling(Entity entity, double lift) {
        this.entityData.set(CLUNG, entity.getId());
        this.entityData.set(LIFT, (float) lift);
        this.entityData.set(MODE, CLING);
        this.place();
    }

    public void hold(Vec3 center) {
        this.entityData.set(HELD, center.toVector3f());
        this.entityData.set(MODE, HOLD);
        this.place();
    }

    public void setUpsideDown(boolean upsideDown) {
        this.entityData.set(UPSIDE_DOWN, upsideDown);
    }

    public boolean upsideDown() {
        return this.entityData.get(UPSIDE_DOWN);
    }

    public void resize(float radius, long from, long until) {
        this.entityData.set(RADIUS_FROM, this.radius(BossClock.now(this.level())));
        this.entityData.set(RADIUS_TO, radius);
        this.entityData.set(RESIZE_FROM, from);
        this.entityData.set(RESIZE_UNTIL, until);
    }

    public float radius(double time) {
        float from = this.entityData.get(RADIUS_FROM);
        float to = this.entityData.get(RADIUS_TO);
        long start = this.entityData.get(RESIZE_FROM);
        long end = this.entityData.get(RESIZE_UNTIL);
        if (time >= end || end <= start) {
            return time < start ? from : to;
        }
        if (time <= start) {
            return from;
        }
        double fraction = (time - start) / (end - start);
        return Mth.lerp((float) (fraction * fraction * (3.0D - 2.0D * fraction)), from, to);
    }

    public Vec3 center() {
        return this.centerAt(BossClock.now(this.level()), 1.0F);
    }

    public Vec3 centerAt(double time, float partialTick) {
        return switch (this.entityData.get(MODE)) {
            case FOLLOW -> this.path == null ? this.held() : this.path.at(time);
            case CLING -> {
                Entity entity = this.level().getEntity(this.entityData.get(CLUNG));
                if (entity == null) {
                    yield this.held();
                }
                double up = GravityApi.isGravityInverted(entity) ? -1.0D : 1.0D;
                yield entity.getPosition(partialTick).add(0.0D, up * this.entityData.get(LIFT), 0.0D);
            }
            default -> this.held();
        };
    }

    private Vec3 held() {
        return new Vec3(this.entityData.get(HELD));
    }

    public void glowCore(long from, long until) {
        this.entityData.set(GLOW_FROM, from);
        this.entityData.set(GLOW_UNTIL, until);
    }

    public boolean coreGlowing(long now) {
        return this.coreGlowing((double) now);
    }

    public boolean coreGlowing(double time) {
        return time >= this.entityData.get(GLOW_FROM) && time < this.entityData.get(GLOW_UNTIL);
    }

    public void onCoreHit(Consumer<Entity> action) {
        this.coreHit = action;
        this.entityData.set(HITTABLE, true);
    }

    public void pop() {
        if (this.isRemoved() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        Vec3 center = this.center();
        float radius = this.radius(now);
        SimpleParticleType glint = this.kind() == Kind.FAST ? AntarchyObjects.TEMPORAL_GLINT_FAST.get() : AntarchyObjects.TEMPORAL_GLINT_SLOW.get();
        double spread = radius * 0.6D;
        level.sendParticles(glint, center.x, center.y, center.z, 40 + (int) (radius * 12.0F), spread, spread, spread, 0.25D);
        level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.CRIT), center.x, center.y, center.z, 24, spread, spread, spread, 0.6D);
        level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF), center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, center.x, center.y, center.z, BlockSounds.vanilla("block.glass.break"), SoundSource.HOSTILE, 1.6F, 0.7F);
        level.playSound(null, center.x, center.y, center.z, BlockSounds.vanilla("block.amethyst_cluster.break"), SoundSource.HOSTILE, 1.8F, 0.6F);
        this.discard();
    }

    public float alpha(double time) {
        float alpha = Math.clamp((float) (time - this.entityData.get(BORN)) / FADE_IN_TICKS, 0.0F, 1.0F);
        long closing = this.entityData.get(CLOSING);
        if (closing != NEVER) {
            alpha *= Math.clamp(1.0F - (float) (time - closing) / FADE_OUT_TICKS, 0.0F, 1.0F);
        }
        return alpha;
    }

    public float squash(double time) {
        if (this.entityData.get(MODE) != FOLLOW || this.path == null) {
            return 0.0F;
        }
        long now = Mth.floor(time);
        for (int back = 0; back <= SQUASH_TICKS; back++) {
            long tick = now - back;
            if (this.fall(tick - 1) > MIN_BOUNCE_FALL && this.fall(tick) <= 0.0D) {
                float progress = (float) ((time - (tick - 1)) / SQUASH_TICKS);
                return progress < 0.0F || progress >= 1.0F ? 0.0F : Mth.sin(progress * Mth.PI) * (1.0F - progress * 0.5F);
            }
        }
        return 0.0F;
    }

    private double fall(long tick) {
        double drop = this.path.at(tick - 1).y - this.path.at(tick).y;
        return this.upsideDown() ? -drop : drop;
    }

    private void place() {
        Vec3 center = this.center();
        this.setPos(center.x, center.y - CORE_HALF, center.z);
    }

    private void close() {
        if (this.entityData.get(CLOSING) == NEVER) {
            this.entityData.set(CLOSING, this.level().getGameTime());
        }
    }

    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            this.place();
            return;
        }
        long now = this.level().getGameTime();
        long closing = this.entityData.get(CLOSING);
        if (closing != NEVER && now - closing >= FADE_OUT_TICKS) {
            this.discard();
            return;
        }
        boolean ownerGone = this.owner != null && this.owner.isRemoved();
        boolean clungGone = this.entityData.get(MODE) == CLING && this.level().getEntity(this.entityData.get(CLUNG)) == null;
        if (ownerGone || clungGone || now - this.entityData.get(BORN) >= MAX_LIFE_TICKS) {
            this.close();
        }
        this.place();
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isRemoved() || this.coreHit == null) {
            return false;
        }
        Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        if (attacker == null || attacker == this.owner || !this.coreGlowing(this.level().getGameTime())) {
            return false;
        }
        this.playSound(BlockSounds.vanilla("block.glass.break"), 1.2F, 1.5F);
        this.coreHit.accept(attacker);
        return true;
    }

    @Override
    public boolean isPickable() {
        return this.entityData.get(HITTABLE) && !this.isRemoved() && this.coreGlowing(BossClock.now(this.level()));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PATH.equals(key) && this.level().isClientSide()) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(PATH)));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, Kind.SLOW.ordinal());
        builder.define(MODE, HOLD);
        builder.define(PATH, "");
        builder.define(HELD, new Vector3f());
        builder.define(CLUNG, -1);
        builder.define(LIFT, 0.0F);
        builder.define(RADIUS_FROM, 1.0F);
        builder.define(RADIUS_TO, 1.0F);
        builder.define(RESIZE_FROM, 0L);
        builder.define(RESIZE_UNTIL, 0L);
        builder.define(GLOW_FROM, NEVER);
        builder.define(GLOW_UNTIL, NEVER);
        builder.define(BORN, 0L);
        builder.define(CLOSING, NEVER);
        builder.define(HITTABLE, false);
        builder.define(UPSIDE_DOWN, false);
    }

    public enum Kind {
        SLOW,
        FAST,
        STOP,
        PULL,
        GRIP
    }
}
