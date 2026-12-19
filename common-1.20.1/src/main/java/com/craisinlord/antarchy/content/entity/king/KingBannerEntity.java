package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.AntarchyObjects;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KingBannerEntity extends KingProp implements GeoEntity {
    public static final float TALL = 7.0F;
    private static final int SINK_TICKS = 18;
    private static final int BURNS_TICKS = 220;
    private static final int FRAYS_EVERY = 73;
    private static final int STEADY_TICKS = 10;
    private static final int SPARK_EVERY = 3;
    private static final double AHEAD = 1.4D;
    private static final double TAKE_REACH = 6.0D;
    private static final double HELD_WITHIN = 8.0D;
    private static final EntityDataAccessor<Integer> DECREE = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> THROWN_FROM = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> THROWN = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LANDS = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> CHANGED = SynchedEntityData.defineId(KingBannerEntity.class, EntityDataSerializers.LONG);

    private static final List<WeakReference<KingBannerEntity>> CARRIED = new ArrayList<>();
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private KingFight fight;
    private boolean landed;
    private int burnt;

    private enum State {
        STANDS, CARRIED, DROPPED, PLANTED, GONE;

        private static final State[] VALUES = values();
    }

    public KingBannerEntity(EntityType<? extends KingBannerEntity> type, Level level) {
        super(type, level);
    }

    static KingBannerEntity hurl(KingFight fight, KingDecree decree, Vec3 mouth, Vec3 spot, float yaw, long lands) {
        KingBannerEntity banner = new KingBannerEntity(AntarchyObjects.KING_BANNER.get(), fight.level());
        banner.fight = fight;
        banner.entityData.set(DECREE, decree.ordinal());
        banner.entityData.set(THROWN_FROM, mouth.toVector3f());
        banner.entityData.set(THROWN, fight.now());
        banner.entityData.set(LANDS, lands);
        banner.entityData.set(GLIMMER, fight.boss().isGlimmerEcho());
        banner.moveTo(spot.x, spot.y, spot.z, yaw, 0.0F);
        fight.level().addFreshEntity(banner);
        return banner;
    }

    public static boolean plant(Player player, boolean onGround) {
        KingBannerEntity banner = heldBy(player);
        return banner != null && banner.plantBy(player, onGround);
    }

    @Nullable
    public static KingBannerEntity heldBy(Player player) {
        if (player.level().isClientSide) {
            return shownHeldBy(player);
        }
        List<KingBannerEntity> held = player.level().getEntitiesOfClass(KingBannerEntity.class, player.getBoundingBox().inflate(HELD_WITHIN), banner -> banner.carrier() == player);
        return held.isEmpty() ? null : held.get(0);
    }

    @Nullable
    private static KingBannerEntity shownHeldBy(Player player) {
        for (WeakReference<KingBannerEntity> held : CARRIED) {
            KingBannerEntity banner = held.get();
            if (banner != null && !banner.isRemoved() && banner.carrier() == player && banner.getBoundingBox().intersects(player.getBoundingBox().inflate(HELD_WITHIN))) {
                return banner;
            }
        }
        return null;
    }

    private void noteCarried(boolean carried) {
        CARRIED.removeIf(held -> {
            KingBannerEntity banner = held.get();
            return banner == null || banner == this || banner.isRemoved() || banner.level() != this.level();
        });
        if (carried) {
            CARRIED.add(new WeakReference<>(this));
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && this.level().isClientSide) {
            this.noteCarried(this.state() == State.CARRIED);
        }
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        this.noteCarried(false);
    }

    public KingDecree decree() {
        return KingDecree.byId(this.entityData.get(DECREE));
    }

    public boolean glimmer() {
        return this.entityData.get(GLIMMER);
    }

    public Vec3 thrownFrom() {
        return new Vec3(this.entityData.get(THROWN_FROM));
    }

    public float flight(double time) {
        double thrown = this.entityData.get(THROWN);
        return (float) Mth.clamp((time - thrown) / Math.max(1.0D, this.entityData.get(LANDS) - thrown), 0.0D, 1.0D);
    }

    public double sinceLanding(double time) {
        return time - this.entityData.get(LANDS);
    }

    public double sinceChange(double time) {
        return time - this.entityData.get(CHANGED);
    }

    private State state() {
        return State.VALUES[this.entityData.get(STATE)];
    }

    @Nullable
    public Player carrier() {
        return this.state() == State.CARRIED && this.level().getEntity(this.entityData.get(CARRIER)) instanceof Player player ? player : null;
    }

    boolean standing() {
        return this.state() == State.STANDS && !this.isRemoved();
    }

    boolean loose() {
        return (this.state() == State.CARRIED || this.state() == State.DROPPED) && !this.isRemoved();
    }

    boolean planted() {
        return this.state() == State.PLANTED && !this.isRemoved();
    }

    void crumble() {
        if (this.state() != State.GONE) {
            this.change(State.GONE);
            this.sound(SoundEvents.WOOD_BREAK, 1.6F, 0.6F);
        }
    }

    void knock(Player player) {
        if (this.carrier() == player) {
            this.setYRot(player.getYRot() + 180.0F);
            this.drop(player.position());
            this.sound(SoundEvents.SHIELD_BREAK, 2.0F, 0.7F);
        }
    }

    private void drop(Vec3 at) {
        Vec3 spot = this.fight == null ? at : this.fight.place().inside(at, 2.0D);
        this.setPos(spot);
        this.change(State.DROPPED);
    }

    private boolean take(Player player) {
        boolean lying = this.state() == State.DROPPED;
        if (this.fight == null || !lying && !(this.standing() && this.landed) || !this.fight.players().contains(player) || player.distanceToSqr(this) > TAKE_REACH * TAKE_REACH) {
            return false;
        }
        this.entityData.set(CARRIER, player.getId());
        this.change(State.CARRIED);
        this.tearCloth((ServerLevel) this.level(), 10);
        this.sound(SoundEvents.WOOL_BREAK, 2.0F, 0.6F);
        this.sound(SoundEvents.TRIDENT_RETURN, 2.5F, 0.7F);
        if (!lying) {
            player.displayClientMessage(Component.translatable("message.antarchy.king_banner.taken"), true);
        }
        return true;
    }

    private boolean plantBy(Player player, boolean onGround) {
        if (this.fight == null || this.sinceChange(this.level().getGameTime()) < STEADY_TICKS) {
            return false;
        }
        if (!this.fight.laws().reaches(this.decree(), player.position())) {
            if (onGround) {
                player.displayClientMessage(Component.translatable("message.antarchy.king_banner.too_far"), true);
            }
            return false;
        }
        Vec3 look = player.getLookAngle();
        Vec3 ahead = KingFight.flat(Vec3.ZERO, look);
        this.setPos(this.fight.place().inside(player.position().add(ahead.scale(AHEAD)), 1.0D));
        this.setYRot(player.getYRot() + 180.0F);
        this.change(State.PLANTED);
        this.strikeFloor(26);
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        return this.take(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private void change(State state) {
        this.entityData.set(STATE, state.ordinal());
        this.entityData.set(CHANGED, this.level().getGameTime());
    }

    @Override
    public void tick() {
        super.tick();
        Player holder = this.level().isClientSide ? this.carrier() : null;
        if (holder != null) {
            this.setPos(holder.position());
        }
        if (this.isRemoved() || !(this.level() instanceof ServerLevel level) || this.fight == null) {
            return;
        }
        if (!this.landed && level.getGameTime() >= this.entityData.get(LANDS)) {
            this.landed = true;
            this.strikeFloor(16);
        }
        if (!this.loose()) {
            return;
        }
        this.carried(level);
        if (++this.burnt >= BURNS_TICKS) {
            this.tearCloth(level, 30);
            this.sound(SoundEvents.FIRE_EXTINGUISH, 2.0F, 0.7F);
            this.crumble();
        } else if (this.burnt % FRAYS_EVERY == 0) {
            this.tearCloth(level, 14);
            this.sound(SoundEvents.SHEEP_SHEAR, 1.6F, 0.6F);
        }
    }

    private void carried(ServerLevel level) {
        if (this.state() != State.CARRIED) {
            return;
        }
        Player carrier = this.carrier();
        if (carrier == null || !this.fight.players().contains(carrier)) {
            this.drop(this.position());
            return;
        }
        this.setPos(carrier.position());
        if (this.tickCount % SPARK_EVERY == 0 && this.fight.laws().reaches(this.decree(), carrier.position())) {
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + TALL * 0.8D, this.getZ(), 1, 0.4D, 0.3D, 0.4D, 0.02D);
        }
    }

    private void strikeFloor(int count) {
        if (this.level() instanceof ServerLevel level) {
            this.sound(SoundEvents.GENERIC_BIG_FALL, 2.5F, 0.75F);
            this.sound(SoundEvents.WOOD_PLACE, 3.0F, 0.5F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(this.blockPosition().below())), this.getX(), this.getY() + 0.1D, this.getZ(),
                    count, 0.7D, 0.1D, 0.7D, 0.1D);
        }
    }

    @Override
    protected boolean finished(long now) {
        return this.state() == State.GONE && now >= this.entityData.get(CHANGED) + SINK_TICKS;
    }

    @Override
    public boolean isPickable() {
        return this.state() == State.DROPPED || this.standing() && this.level().getGameTime() >= this.entityData.get(LANDS);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.getDirectEntity() instanceof Player player && this.level() instanceof ServerLevel && this.take(player);
    }

    private void tearCloth(ServerLevel level, int count) {
        Block wool = switch (this.decree()) {
            case APPROACH -> Blocks.RED_WOOL;
            case COME_NO_CLOSER -> Blocks.LIGHT_BLUE_WOOL;
            case HOLD_YOUR_GROUND -> Blocks.BLUE_WOOL;
            case KNEEL -> Blocks.LIGHT_GRAY_WOOL;
        };
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wool.defaultBlockState()), this.getX(), this.getY() + 3.5D, this.getZ(),
                count, 0.9D, 1.2D, 0.9D, 0.05D);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY() + 2.0D, this.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(3.0D).minmax(new AABB(this.thrownFrom(), this.thrownFrom()));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DECREE, 0);
        this.entityData.define(CARRIER, -1);
        this.entityData.define(STATE, State.STANDS.ordinal());
        this.entityData.define(THROWN_FROM, new Vector3f());
        this.entityData.define(THROWN, 0L);
        this.entityData.define(LANDS, 0L);
        this.entityData.define(CHANGED, 0L);
        this.entityData.define(GLIMMER, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
        controllers.add(new Clip(this, "landing", time -> this.planted() || this.state() == State.DROPPED ? this.sinceChange(time) : this.standing() ? this.sinceLanding(time) : 0.0D));
        controllers.add(new Clip(this, "sink", time -> this.state() == State.GONE ? this.sinceChange(time) : 0.0D));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private static final class Clip extends AnimationController<KingBannerEntity> {
        private static final double LAST_FRAME_MARGIN = 0.01D;

        private final DoubleUnaryOperator since;
        private double time;

        private Clip(KingBannerEntity banner, String name, DoubleUnaryOperator since) {
            this(banner, name, RawAnimation.begin().thenPlayAndHold(name), since);
        }

        private Clip(KingBannerEntity banner, String name, RawAnimation clip, DoubleUnaryOperator since) {
            super(banner, name, 0, state -> state.setAndContinue(clip));
            this.since = since;
        }

        @Override
        public void process(CoreGeoModel<KingBannerEntity> model, AnimationState<KingBannerEntity> state, Map<String, CoreGeoBone> bones,
                            Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
            this.time = BossClock.renderTime(state.getPartialTick());
            super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
        }

        @Override
        protected double adjustTick(double tick) {
            double played = super.adjustTick(tick);
            if (this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
                return played;
            }
            return Mth.clamp(this.since.applyAsDouble(this.time), 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
        }
    }
}
