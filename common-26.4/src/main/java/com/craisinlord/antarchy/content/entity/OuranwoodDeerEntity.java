package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class OuranwoodDeerEntity extends Animal implements GeoEntity {
    public enum Variant { BUCK, DOE }

    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(OuranwoodDeerEntity.class, EntityDataSerializers.INT);
    private static final String VARIANT_KEY = "Variant";
    private static final String MIGRANT_KEY = "Migrant";

    private static final float ADULT_HITBOX_WIDTH = 1.0F;
    private static final float ADULT_HITBOX_HEIGHT = 2.0F;
    private static final float BABY_HITBOX_WIDTH = 0.5F;
    private static final float BABY_HITBOX_HEIGHT = 1.0F;
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN_ANIM = RawAnimation.begin().thenLoop("run");
    private static final String QUIRK_CONTROLLER = "quirk_controller";
    private static final String QUIRK_TRIGGER = "quirk";

    private static final double WALK_SPEED_THRESHOLD_SQR = 0.0009D;
    private static final double RUN_SPEED_THRESHOLD_SQR = 0.0035D;
    private static final double WALK_STROLL_SPEED = 1.0D;
    private static final double RUN_STROLL_SPEED = 1.45D;

    private static final int MIN_QUIRK_COOLDOWN = 20 * 8;
    private static final int MAX_QUIRK_COOLDOWN = 20 * 25;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private int quirkCooldown = createQuirkCooldown();
    private boolean migrant;

    public OuranwoodDeerEntity(EntityType<? extends OuranwoodDeerEntity> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.ouranwoodDeerHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, Variant.DOE.ordinal());
    }

    public Variant getVariant() {
        return Variant.values()[Math.clamp(this.entityData.get(VARIANT), 0, Variant.values().length - 1)];
    }

    public void setVariant(Variant variant) {
        this.entityData.set(VARIANT, variant.ordinal());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.8D));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.1D, stack -> stack.is(AntarchyTags.Items.OURANWOOD_DEER_FOOD), false));
        this.goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 1.1D, 1.5D));
        this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.25D));
        this.goalSelector.addGoal(6, new OuranwoodDeerMigrateGoal());
        this.goalSelector.addGoal(7, new OuranwoodDeerStrollGoal());
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    public void markMigrant() {
        this.migrant = true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return this.migrant && !this.isLeashed();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(AntarchyTags.Items.OURANWOOD_DEER_FOOD);
    }

    @Override
    public OuranwoodDeerEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return AntarchyObjects.OURANWOOD_DEER.get().create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.quirkCooldown > 0) {
            this.quirkCooldown--;
        }

        if (this.level().isClientSide()) {
            return;
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString(VARIANT_KEY, this.getVariant().name());
        if (this.migrant) {
            output.putBoolean(MIGRANT_KEY, true);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.migrant = input.getBooleanOr(MIGRANT_KEY, false);
        input.getString(VARIANT_KEY).ifPresent(name -> {
            try {
                this.setVariant(Variant.valueOf(name));
            } catch (IllegalArgumentException ignored) {
                this.setVariant(Variant.DOE);
            }
        });
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnGroupData) {
        DeerSpawnData deerSpawnData = spawnGroupData instanceof DeerSpawnData data ? data : new DeerSpawnData();
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.ouranwoodDeerHealth());

        if (spawnReason == EntitySpawnReason.NATURAL || spawnReason == EntitySpawnReason.CHUNK_GENERATION || spawnReason == EntitySpawnReason.SPAWN_ITEM_USE) {
            this.setVariant(Variant.values()[this.random.nextInt(Variant.values().length)]);
        }

        if ((spawnReason == EntitySpawnReason.NATURAL || spawnReason == EntitySpawnReason.CHUNK_GENERATION)) {
            if (deerSpawnData.adultSpawned) {
                this.setAge(-24000);
            } else {
                deerSpawnData.adultSpawned = true;
            }
        }

        return result != null ? result : deerSpawnData;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        if (this.isBaby()) {
            return EntityDimensions.scalable(BABY_HITBOX_WIDTH, BABY_HITBOX_HEIGHT);
        }
        return EntityDimensions.scalable(
                ADULT_HITBOX_WIDTH,
                ADULT_HITBOX_HEIGHT
        );
    }

    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        this.refreshDimensions();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<OuranwoodDeerEntity>("main_controller", 0, this::mainAnimController));
        controllers.add(new AnimationController<OuranwoodDeerEntity>(QUIRK_CONTROLLER, 0, state -> PlayState.STOP)
                .triggerableAnim(QUIRK_TRIGGER, RawAnimation.begin().thenPlay("quirk")));
    }

    private PlayState mainAnimController(AnimationTest<OuranwoodDeerEntity> state) {
        double speedSqr = this.toLocal(this.getDeltaMovement()).horizontalDistanceSqr();
        if (this.hurtTime > 0 || speedSqr > RUN_SPEED_THRESHOLD_SQR) {
            return state.setAndContinue(RUN_ANIM);
        }
        if (speedSqr > WALK_SPEED_THRESHOLD_SQR) {
            return state.setAndContinue(WALK_ANIM);
        }

        if (this.quirkCooldown <= 0) {
            this.quirkCooldown = this.createQuirkCooldown();
            this.triggerAnim(QUIRK_CONTROLLER, QUIRK_TRIGGER);
        }

        return state.setAndContinue(IDLE_ANIM);
    }

    private int createQuirkCooldown() {
        return MIN_QUIRK_COOLDOWN + this.random.nextInt(MAX_QUIRK_COOLDOWN - MIN_QUIRK_COOLDOWN + 1);
    }

    private GravityDirection gravityDirection() {
        return GravityApi.getGravityDirection(this);
    }

    private Vec3 toLocal(Vec3 worldVector) {
        return GravityRotationUtil.vecWorldToPlayer(worldVector, this.gravityDirection());
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private static final class DeerSpawnData implements SpawnGroupData {
        private boolean adultSpawned;
    }

    private final class OuranwoodDeerMigrateGoal extends Goal {
        private static final int STRIDE = 16;
        private static final double HERD_RADIUS = 16.0D;
        private static final double MIGRATE_SPEED = 1.1D;
        private static final int MAX_LEG_TICKS = 20 * 12;
        private static final int RETRY_TICKS = 40;

        private int legTicks;
        private int retryCooldown;

        private OuranwoodDeerMigrateGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (OuranwoodDeerEntity.this.isBaby() || OuranwoodDeerEntity.this.isVehicle() || OuranwoodDeerEntity.this.isLeashed()) {
                return false;
            }
            if (this.retryCooldown > 0) {
                this.retryCooldown--;
                return false;
            }
            if (!(OuranwoodDeerEntity.this.level() instanceof ServerLevel level)) {
                return false;
            }
            Vec3 heading = OuranwoodDeerMigration.heading(level);
            if (heading == null) {
                return false;
            }
            Vec3 target = this.pickTarget(heading);
            if (target == null || !OuranwoodDeerEntity.this.getNavigation().moveTo(target.x, target.y, target.z, MIGRATE_SPEED)) {
                this.retryCooldown = RETRY_TICKS;
                return false;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.legTicks < MAX_LEG_TICKS
                    && !OuranwoodDeerEntity.this.getNavigation().isDone()
                    && OuranwoodDeerEntity.this.level() instanceof ServerLevel level
                    && OuranwoodDeerMigration.heading(level) != null;
        }

        @Override
        public void start() {
            this.legTicks = 0;
        }

        @Override
        public void tick() {
            this.legTicks++;
        }

        @Override
        public void stop() {
            OuranwoodDeerEntity.this.getNavigation().stop();
        }

        @Nullable
        private Vec3 pickTarget(Vec3 heading) {
            Vec3 position = OuranwoodDeerEntity.this.position();
            Vec3 herdCenter = position;
            int herdSize = 1;
            AABB area = OuranwoodDeerEntity.this.getBoundingBox().inflate(HERD_RADIUS, 4.0D, HERD_RADIUS);
            for (OuranwoodDeerEntity other : OuranwoodDeerEntity.this.level().getEntitiesOfClass(OuranwoodDeerEntity.class, area,
                    deer -> deer != OuranwoodDeerEntity.this && deer.isAlive())) {
                herdCenter = herdCenter.add(other.position());
                herdSize++;
            }
            herdCenter = herdCenter.scale(1.0D / herdSize);
            Vec3 cohesion = herdCenter.subtract(position).multiply(0.5D, 0.0D, 0.5D);
            Vec3 goal = position.add(heading.scale(STRIDE)).add(cohesion);
            return DefaultRandomPos.getPosTowards(OuranwoodDeerEntity.this, STRIDE, 7, goal, Math.PI / 3.0D);
        }
    }

    private final class OuranwoodDeerStrollGoal extends Goal {
        private static final int RUN_CHANCE = 5;
        @Nullable
        private Vec3 targetPos;
        private double speedModifier;

        private OuranwoodDeerStrollGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (OuranwoodDeerEntity.this.isVehicle() || !OuranwoodDeerEntity.this.getNavigation().isDone()) {
                return false;
            }
            if (OuranwoodDeerEntity.this.getRandom().nextInt(reducedTickDelay(60)) != 0) {
                return false;
            }

            this.targetPos = DefaultRandomPos.getPos(OuranwoodDeerEntity.this, 10, 7);
            if (this.targetPos == null) {
                return false;
            }

            this.speedModifier = this.pickSpeed();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.targetPos != null && !OuranwoodDeerEntity.this.getNavigation().isDone();
        }

        @Override
        public void start() {
            if (this.targetPos != null) {
                OuranwoodDeerEntity.this.getNavigation().moveTo(this.targetPos.x, this.targetPos.y, this.targetPos.z, this.speedModifier);
            }
        }

        @Override
        public void stop() {
            this.targetPos = null;
        }

        private double pickSpeed() {
            if (OuranwoodDeerEntity.this.hurtTime > 0) {
                return RUN_STROLL_SPEED;
            }
            return OuranwoodDeerEntity.this.random.nextInt(RUN_CHANCE) == 0 ? RUN_STROLL_SPEED : WALK_STROLL_SPEED;
        }
    }
}
