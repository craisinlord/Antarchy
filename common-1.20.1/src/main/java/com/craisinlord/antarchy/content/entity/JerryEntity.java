package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.jerry.AlphaJerryGoal;
import com.craisinlord.antarchy.content.entity.jerry.EatNucleusGoal;
import com.craisinlord.antarchy.content.entity.jerry.GammaJerryGoal;
import com.craisinlord.antarchy.content.entity.jerry.JerryBody;
import com.craisinlord.antarchy.content.entity.jerry.JerryGrip;
import com.craisinlord.antarchy.content.entity.jerry.JerryHopControl;
import com.craisinlord.antarchy.content.entity.jerry.JerryMove;
import com.craisinlord.antarchy.content.entity.jerry.JerryThrow;
import com.craisinlord.antarchy.content.entity.jerry.YoungJerryGoal;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class JerryEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> STAGE =
            SynchedEntityData.defineId(JerryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVE =
            SynchedEntityData.defineId(JerryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOST =
            SynchedEntityData.defineId(JerryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT =
            SynchedEntityData.defineId(JerryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ARROWS =
            SynchedEntityData.defineId(JerryEntity.class, EntityDataSerializers.INT);

    private static final String STAGE_KEY = "JerryStage";
    private static final String STAGE_AGE_KEY = "JerryStageAge";
    private static final int GROWTH_TICKS = 24000;
    private static final int GROWTH_AMOUNT_SAMPLE_TICKS = 20;
    private static final String FOOD_KEY = "JerryFood";
    private static final String ARROWS_KEY = "JerryArrows";
    private static final int NO_HOST = 0;
    private static final int SWALLOW_TICKS = 40;
    private static final int MOST_EATEN = 3;
    private static final int MOST_RIDERS = 3;
    private static final int MOST_ARROWS = 5;
    private static final int ARROWS_WANTED = 3;
    private static final int ARROWS_HELD_FOR = 80;
    private static final float CAUGHT_ARROW_DAMAGE = 0.5F;
    private static final double ARROW_SPEED = 1.1D;
    private static final double ARROW_DAMAGE = 3.5D;
    private static final float STEP_HEIGHT = 0.6F;
    private static final float GAMMA_STEP_HEIGHT = 1.0F;
    private static final Vec3[] SEATS = {new Vec3(0.35D, 0.95D, 0.1D), new Vec3(-0.35D, 0.95D, -0.1D), new Vec3(0.0D, 0.95D, -0.45D)};
    private static final EntityDimensions INFANT_SIZE = EntityDimensions.scalable(0.65F, 0.65F);
    private static final EntityDimensions MATURE_SIZE = EntityDimensions.scalable(0.9F, 0.95F);
    private static final EntityDimensions ALPHA_SIZE = EntityDimensions.scalable(1.2F, 1.3F);
    private static final EntityDimensions GAMMA_SIZE = EntityDimensions.scalable(1.4F, 1.4F);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLOAT_ANIM = RawAnimation.begin().thenLoop("float");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("stalk");
    private static final RawAnimation SHAKE_ANIM = RawAnimation.begin().thenLoop("shake");
    private static final Map<JerryMove, RawAnimation> MOVE_ANIMS = moveAnims();

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final JerryGrip grip = new JerryGrip(this);
    private final JerryBody body = new JerryBody();
    private final List<CaughtArrow> caught = new ArrayList<>();
    private ItemStack food = ItemStack.EMPTY;
    private int stageAgeTicks;
    private int cachedGrowthTickAmount;
    private int moveTicks;
    private int restUntil;
    private int firstArrowAt;

    public JerryEntity(EntityType<? extends JerryEntity> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 12;
        this.moveControl = new JerryHopControl(this);
        this.refreshDimensions();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.jerryInfantHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.36D)
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.jerryInfantAttackDamage())
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.FLYING_SPEED, 0.45D);
    }

    public static boolean canSpawn(EntityType<JerryEntity> entityType, ServerLevelAccessor level, MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == MobSpawnType.SPAWN_EGG || spawnReason == MobSpawnType.SPAWNER || spawnReason == MobSpawnType.COMMAND) {
            return true;
        }
        return level.getDifficulty() != Difficulty.PEACEFUL
                && Mob.checkMobSpawnRules(entityType, level, spawnReason, pos, random)
                && level.getMaxLocalRawBrightness(pos) <= 2;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STAGE, Stage.INFANT.id());
        this.entityData.define(MOVE, JerryMove.NONE.ordinal());
        this.entityData.define(HOST, NO_HOST);
        this.entityData.define(SLOT, 0);
        this.entityData.define(ARROWS, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new HoldStillGoal());
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EatNucleusGoal(this));
        this.goalSelector.addGoal(2, new YoungJerryGoal(this));
        this.goalSelector.addGoal(2, new AlphaJerryGoal(this));
        this.goalSelector.addGoal(2, new GammaJerryGoal(this));
        this.goalSelector.addGoal(4, new DriftGoal());
        this.goalSelector.addGoal(4, new WanderGoal());
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, JerryEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnReason, @Nullable SpawnGroupData spawnGroupData, @Nullable CompoundTag dataTag) {
        if (spawnReason == MobSpawnType.SPAWN_EGG) {
            this.setStage(this.random.nextBoolean() ? Stage.ALPHA : Stage.GAMMA);
        }
        this.applyStageAttributes(this.getStage(), true);
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData, dataTag);
    }

    @Override
    public void tick() {
        this.moveTicks++;
        super.tick();
        this.fallDistance = 0.0F;

        if (this.level().isClientSide) {
            LivingEntity host = this.host();
            if (host != null) {
                this.setPos(JerryGrip.anchor(this, host, this.slot(), 1.0F));
                this.face(host.position());
            }
            this.body.tick(this);
            return;
        }

        this.grip.tick();
        LivingEntity host = this.host();
        if (host != null) {
            this.face(host.position());
        }
        if (this.isDeadOrDying()) {
            return;
        }
        this.tickGrowth();
        JerryMove move = this.move();
        if (move == JerryMove.SWALLOW && this.moveTicks >= SWALLOW_TICKS) {
            this.digest();
        } else if ((move == JerryMove.TUMBLE || move == JerryMove.LEAP) && this.getTarget() == null && this.moveTicks > 2 && this.onGround()) {
            this.begin(JerryMove.NONE);
        }
    }

    private void tickGrowth() {
        Stage stage = this.getStage();
        if (stage == Stage.GAMMA) {
            return;
        }
        if (this.cachedGrowthTickAmount <= 0 || this.tickCount % GROWTH_AMOUNT_SAMPLE_TICKS == 0) {
            this.cachedGrowthTickAmount = this.growthTickAmount();
        }
        this.stageAgeTicks += this.cachedGrowthTickAmount;
        if (this.stageAgeTicks < GROWTH_TICKS) {
            return;
        }
        this.setStage(this.nextGrowthStage());
    }

    private int growthTickAmount() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return 1;
        }

        int hordeLevel = 0;
        for (ServerPlayer player : serverLevel.players()) {
            if (player.isSpectator() || player.distanceToSqr(this) > 96.0D * 96.0D) {
                continue;
            }
            hordeLevel = Math.max(hordeLevel, CavarynHordeManager.getHordeLevel(player));
        }

        float intensity = Mth.clamp(hordeLevel / (float) CavarynHordeManager.maxHordeLevel(), 0.0F, 1.0F);
        return 1 + Math.round(intensity * intensity * 99.0F);
    }

    public JerryMove move() {
        return JerryMove.of(this.entityData.get(MOVE));
    }

    public float swallowed(float partialTick) {
        return Math.min(1.0F, (this.moveTicks + partialTick) / SWALLOW_TICKS);
    }

    public int moveTicks() {
        return this.moveTicks;
    }

    public void begin(JerryMove move) {
        if (this.move() != move) {
            this.entityData.set(MOVE, move.ordinal());
            this.moveTicks = 0;
        }
        this.updateGravity();
    }

    private void updateGravity() {
        JerryMove move = this.move();
        this.setNoGravity(this.getStage() == Stage.ALPHA && move != JerryMove.DROP && move != JerryMove.SWALLOW && this.isAlive());
    }

    public void rest(int ticks) {
        this.restUntil = Math.max(this.restUntil, this.tickCount + ticks);
    }

    public boolean rested() {
        return this.tickCount >= this.restUntil;
    }

    public JerryGrip grip() {
        return this.grip;
    }

    public JerryBody body() {
        return this.body;
    }

    @Nullable
    public LivingEntity host() {
        int id = this.entityData.get(HOST);
        return id != NO_HOST && this.level().getEntity(id) instanceof LivingEntity living ? living : null;
    }

    public int slot() {
        return this.entityData.get(SLOT);
    }

    public void setHost(@Nullable LivingEntity host, int slot) {
        this.entityData.set(SLOT, slot);
        this.entityData.set(HOST, host == null ? NO_HOST : host.getId());
    }

    public int caughtArrows() {
        return this.entityData.get(ARROWS);
    }

    public void face(Vec3 spot) {
        Vec3 way = this.toLocal(spot.subtract(this.position()));
        if (way.x * way.x + way.z * way.z <= 0.0001D) {
            return;
        }
        float yaw = (float) (Mth.atan2(way.z, way.x) * (180.0F / Math.PI)) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 30.0F));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    public Vec3 inFront(double distance) {
        double yaw = Math.toRadians(this.getYRot());
        return this.position().add(this.toWorld(new Vec3(-Math.sin(yaw) * distance, this.getBbHeight() * 0.5D, Math.cos(yaw) * distance)));
    }

    public boolean bite(LivingEntity target, float volume) {
        boolean hurt = target.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (hurt) {
            this.playAttack(volume, 1.0F);
        }
        return hurt;
    }

    public void biteHeld(LivingEntity held) {
        Vec3 motion = held.getDeltaMovement();
        if (this.bite(held, 0.85F)) {
            held.setDeltaMovement(motion);
            held.hurtMarked = true;
        }
    }

    public boolean justSwung(Player player) {
        return player.swinging && player.swingTime < 0 && player.swingingArm == InteractionHand.MAIN_HAND;
    }

    public void takeSwing(Player player, float strength) {
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) + EnchantmentHelper.getDamageBonus(player.getMainHandItem(), this.getMobType());
        this.hurt(this.damageSources().playerAttack(player), damage * strength);
    }

    public void slow(LivingEntity held, int slot, double amount) {
        AttributeInstance speed = held.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        UUID id = UUID.nameUUIDFromBytes(("antarchy:jerry_grip_" + slot).getBytes(StandardCharsets.UTF_8));
        speed.removeModifier(id);
        if (amount != 0.0D) {
            speed.addTransientModifier(new AttributeModifier(id, "jerry_grip", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    public void launch(Vec3 motion) {
        this.setDeltaMovement(motion);
        this.setOnGround(false);
        this.hasImpulse = true;
    }

    public boolean hitAround(Vec3 middle, double radius, @Nullable LivingEntity target) {
        boolean hit = false;
        for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle, radius * 2.0D, radius * 2.0D, radius * 2.0D),
                living -> living == target || living instanceof Player && this.canAttack(living))) {
            if (living.getBoundingBox().distanceToSqr(middle) <= radius * radius) {
                hit |= living.hurt(this.damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
        }
        return hit;
    }

    public void thud(float volume, float pitch) {
        this.playSound(SoundEvents.SLIME_BLOCK_FALL, volume, pitch);
        this.playSound(SoundEvents.SLIME_SQUISH, volume * 0.7F, pitch);
    }

    public void playIdle(float volume, float pitch) {
        this.playSound(Objects.requireNonNull(this.getAmbientSound()), volume, this.voicePitch() * pitch);
    }

    public void playAttack(float volume, float pitch) {
        this.playSound(this.attackSoundForCurrentStage(), volume, this.voicePitch() * pitch);
    }

    public void playHurt(float volume, float pitch) {
        this.playSound(this.isAdultStage() ? AntarchySoundEvents.JERRY_ADULT_HURT.get() : AntarchySoundEvents.JERRY_YOUNG_HURT.get(), volume, this.voicePitch() * pitch);
    }

    public static boolean isNucleus(ItemStack stack) {
        return stack.is(BuiltInRegistries.ITEM.get(Antarchy.id("jerry_nucleus")));
    }

    public void swallow(ItemEntity item) {
        ItemStack rest = item.getItem().copy();
        this.food = rest.split(MOST_EATEN);
        if (rest.isEmpty()) {
            item.discard();
        } else {
            item.setItem(rest);
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.begin(JerryMove.SWALLOW);
        this.playSound(SoundEvents.SLIME_ATTACK, 1.0F, 0.8F);
    }

    private void digest() {
        this.food = ItemStack.EMPTY;
        this.setStage(this.nextGrowthStage());
        this.begin(JerryMove.NONE);
        this.rest(10);
        this.playSound(SoundEvents.PLAYER_BURP, 0.8F, this.isAdultStage() ? 0.7F : 1.2F);
    }

    private void spit() {
        if (this.food.isEmpty()) {
            return;
        }
        ItemEntity item = new ItemEntity(this.level(), this.getX(), this.getY() + this.getBbHeight() * 0.5D, this.getZ(), this.food);
        item.setDefaultPickUpDelay();
        this.food = ItemStack.EMPTY;
        this.level().addFreshEntity(item);
        this.playSound(SoundEvents.ITEM_PICKUP, 0.9F, 0.6F);
        if (this.move() == JerryMove.SWALLOW) {
            this.begin(JerryMove.NONE);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return super.hurt(source, amount);
        }
        JerryMove move = this.move();
        AbstractArrow arrow = source.getDirectEntity() instanceof AbstractArrow found && !(found instanceof ThrownTrident) ? found : null;
        boolean catches = arrow != null && this.getStage() == Stage.GAMMA && this.onGround() && move != JerryMove.SNAP && move != JerryMove.POUNCE;
        Vec3 motion = this.getDeltaMovement();
        if (!super.hurt(source, catches ? amount * CAUGHT_ARROW_DAMAGE : amount)) {
            return false;
        }
        if (catches) {
            this.setDeltaMovement(motion);
        }
        this.spit();
        if (this.isDeadOrDying()) {
            return true;
        }
        if (source.getEntity() != null) {
            this.grip.wasHit();
        }
        if (catches && this.caught.size() < MOST_ARROWS) {
            if (this.caught.isEmpty()) {
                this.firstArrowAt = this.tickCount;
            }
            this.caught.add(new CaughtArrow(arrowItem(arrow), arrow.pickup));
            this.entityData.set(ARROWS, this.caught.size());
            this.playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.9F, 0.8F);
        }
        if (this.getStage() == Stage.ALPHA && move != JerryMove.DROP && source.getDirectEntity() instanceof Projectile) {
            this.shotDown();
        }
        return true;
    }

    private void shotDown() {
        List<Entity> riders = List.copyOf(this.getPassengers());
        for (int i = 0; i < riders.size(); i++) {
            Entity rider = riders.get(i);
            rider.stopRiding();
            if (rider instanceof JerryEntity young) {
                double angle = Math.toRadians(this.getYRot()) + i * 2.1D;
                young.begin(JerryMove.TUMBLE);
                young.rest(20);
                JerryThrow.go(young, young.position().add(this.toWorld(new Vec3(Math.cos(angle) * 1.8D, 0.0D, Math.sin(angle) * 1.8D))), 8);
            }
        }
        this.setDeltaMovement(this.getDeltaMovement().scale(0.4D));
        this.begin(JerryMove.DROP);
    }

    public boolean wantsToThrowBack() {
        return this.caught.size() >= ARROWS_WANTED || !this.caught.isEmpty() && this.tickCount - this.firstArrowAt >= ARROWS_HELD_FOR;
    }

    public boolean throwBack(Vec3 aim) {
        if (this.caught.isEmpty()) {
            return false;
        }
        CaughtArrow held = this.caught.remove(0);
        this.entityData.set(ARROWS, this.caught.size());
        ItemStack stack = held.item().isEmpty() ? new ItemStack(Items.ARROW) : held.item();
        ArrowItem item = stack.getItem() instanceof ArrowItem found ? found : (ArrowItem) Items.ARROW;
        AbstractArrow arrow = item.createArrow(this.level(), stack, this);
        Vec3 from = this.inFront(0.6D);
        arrow.setPos(from);
        Vec3 way = aim.subtract(from);
        double flight = way.length() / ARROW_SPEED;
        arrow.shoot(way.x, way.y + 0.025D * flight * flight, way.z, (float) ARROW_SPEED, 0.0F);
        arrow.setBaseDamage(ARROW_DAMAGE);
        arrow.pickup = held.pickup();
        this.level().addFreshEntity(arrow);
        this.playSound(SoundEvents.SKELETON_SHOOT, 0.9F, 0.8F);
        return !this.caught.isEmpty();
    }

    private static ItemStack arrowItem(AbstractArrow arrow) {
        if (arrow instanceof SpectralArrow) {
            return new ItemStack(Items.SPECTRAL_ARROW);
        }
        CompoundTag saved = arrow.saveWithoutId(new CompoundTag());
        if (!saved.contains("Potion")) {
            return new ItemStack(Items.ARROW);
        }
        ItemStack stack = new ItemStack(Items.TIPPED_ARROW);
        for (String key : new String[]{"Potion", "CustomPotionEffects"}) {
            Tag kept = saved.get(key);
            if (kept != null) {
                stack.getOrCreateTag().put(key, kept.copy());
            }
        }
        return stack;
    }

    private void dropArrows() {
        for (CaughtArrow held : this.caught) {
            if (held.pickup() == AbstractArrow.Pickup.ALLOWED && !held.item().isEmpty()) {
                this.spawnAtLocation(held.item());
            }
        }
        this.caught.clear();
        this.entityData.set(ARROWS, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            this.spit();
            this.dropArrows();
            this.grip.letGo();
            this.ejectPassengers();
            this.updateGravity();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        this.grip.letGo();
        super.remove(reason);
    }

    public boolean takesRiders() {
        return this.isAlive() && this.getStage() == Stage.ALPHA && this.move() == JerryMove.NONE && this.getPassengers().size() < MOST_RIDERS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof JerryEntity young && young.getStage() == Stage.INFANT && this.takesRiders();
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        int index = this.getPassengers().indexOf(passenger);
        if (index < 0) {
            return;
        }
        Vec3 seat = SEATS[Math.min(index, SEATS.length - 1)];
        double yaw = Math.toRadians(this.yBodyRot);
        Vec3 spot = this.position().add(this.toWorld(new Vec3(-Math.cos(yaw) * seat.x - Math.sin(yaw) * seat.z, seat.y,
                -Math.sin(yaw) * seat.x + Math.cos(yaw) * seat.z)));
        move.accept(passenger, spot.x, spot.y, spot.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (this.getStage()) {
            case INFANT -> INFANT_SIZE;
            case MATURE -> MATURE_SIZE;
            case ALPHA -> ALPHA_SIZE;
            case GAMMA -> GAMMA_SIZE;
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STAGE.equals(key)) {
            this.refreshDimensions();
        } else if (MOVE.equals(key) && this.level().isClientSide) {
            this.moveTicks = 0;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.host() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
        }
    }

    @Override
    public boolean isInWall() {
        return this.host() == null && !this.isPassenger() && super.isInWall();
    }

    public Vec3 toLocal(Vec3 world) {
        return GravityRotationUtil.vecWorldToPlayer(world, GravityApi.getGravityDirection(this));
    }

    public Vec3 toWorld(Vec3 local) {
        return GravityRotationUtil.vecPlayerToWorld(local, GravityApi.getGravityDirection(this));
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return this.isAdultStage() ? AntarchySoundEvents.JERRY_ADULT_IDLE.get() : AntarchySoundEvents.JERRY_YOUNG_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return this.isAdultStage() ? AntarchySoundEvents.JERRY_ADULT_HURT.get() : AntarchySoundEvents.JERRY_YOUNG_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isAdultStage() ? AntarchySoundEvents.JERRY_ADULT_DEATH.get() : AntarchySoundEvents.JERRY_YOUNG_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return this.isAdultStage() ? 1.0F : 0.8F;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isNucleus(stack)) {
            if (!this.level().isClientSide) {
                Stage nextStage = this.nextGrowthStage();
                if (nextStage != this.getStage()) {
                    this.setStage(nextStage);
                    this.stageAgeTicks = 0;
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (stack.getItem() instanceof SpawnEggItem spawnEggItem && spawnEggItem.getType(stack.getTag()) == this.getType()) {
            if (this.level() instanceof ServerLevel serverLevel && this.getType().create(serverLevel) instanceof JerryEntity infant) {
                infant.setStage(this.isAdultStage() ? Stage.INFANT : this.randomAdultStage());
                infant.moveTo(this.getX(), this.getY(), this.getZ(), this.random.nextFloat() * 360.0F, 0.0F);
                infant.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(infant.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
                serverLevel.addFreshEntity(infant);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 3, this::mainAnimController));
    }

    private PlayState mainAnimController(AnimationState<JerryEntity> state) {
        Stage stage = this.getStage();
        JerryMove move = this.move();
        RawAnimation moveAnim = MOVE_ANIMS.get(move);
        if (this.isAdultStage() && moveAnim != null) {
            return state.setAndContinue(moveAnim);
        }
        if (stage == Stage.GAMMA) {
            return state.setAndContinue(state.isMoving() ? WALK_ANIM : IDLE_ANIM);
        }
        if (stage == Stage.ALPHA && move != JerryMove.SWALLOW) {
            return state.setAndContinue(state.isMoving() ? FLOAT_ANIM : IDLE_ANIM);
        }
        return state.setAndContinue(IDLE_ANIM);
    }

    private static Map<JerryMove, RawAnimation> moveAnims() {
        Map<JerryMove, RawAnimation> anims = new EnumMap<>(JerryMove.class);
        for (JerryMove move : JerryMove.values()) {
            if (move == JerryMove.SHAKE) {
                anims.put(move, SHAKE_ANIM);
            } else if ("idle".equals(move.clip())) {
                anims.put(move, IDLE_ANIM);
            } else if (move.clip() != null) {
                anims.put(move, RawAnimation.begin().thenPlayAndHold(move.clip()));
            }
        }
        return anims;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return this.host() == null && super.isPushable();
    }

    @Override
    public void push(Entity entity) {
        if (this.host() != null) {
            return;
        }
        super.push(entity);
    }

    @Override
    public boolean canBeCollidedWith() {
        return this.host() == null && super.canBeCollidedWith();
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(STAGE_KEY, this.getStage().getSerializedName());
        tag.putInt(STAGE_AGE_KEY, this.stageAgeTicks);
        if (!this.food.isEmpty()) {
            tag.put(FOOD_KEY, this.food.save(new CompoundTag()));
        }
        if (!this.caught.isEmpty()) {
            ListTag list = new ListTag();
            for (CaughtArrow held : this.caught) {
                CompoundTag entry = new CompoundTag();
                entry.put("Item", held.item().save(new CompoundTag()));
                entry.putInt("Pickup", held.pickup().ordinal());
                list.add(entry);
            }
            tag.put(ARROWS_KEY, list);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setStage(Stage.byName(tag.getString(STAGE_KEY)));
        this.stageAgeTicks = tag.getInt(STAGE_AGE_KEY);
        this.applyStageAttributes(this.getStage(), false);
        this.food = ItemStack.of(tag.getCompound(FOOD_KEY));
        if (!this.food.isEmpty()) {
            this.begin(JerryMove.SWALLOW);
        }
        this.caught.clear();
        for (Tag entry : tag.getList(ARROWS_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag held = (CompoundTag) entry;
            this.caught.add(new CaughtArrow(ItemStack.of(held.getCompound("Item")),
                    AbstractArrow.Pickup.byOrdinal(held.getInt("Pickup"))));
        }
        this.entityData.set(ARROWS, this.caught.size());
    }

    public Stage getStage() {
        return Stage.byId(this.entityData.get(STAGE));
    }

    public void setStage(Stage stage) {
        Stage previous = this.getStage();
        this.entityData.set(STAGE, stage.id());
        this.applyStageAttributes(stage, true);
        if (previous != stage) {
            this.stageAgeTicks = 0;
            this.refreshDimensions();
            this.ejectPassengers();
            if (stage != Stage.INFANT) {
                this.stopRiding();
            }
            this.getNavigation().stop();
            this.begin(JerryMove.NONE);
            this.spit();
        }
        this.updateGravity();
    }

    private void applyStageAttributes(Stage stage, boolean fillIfNew) {
        double oldMaxHealth = this.getMaxHealth();
        float healthRatio = oldMaxHealth > 0.0D ? this.getHealth() / (float) oldMaxHealth : 1.0F;
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(stage.maxHealth());
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(stage.attackDamage());
        this.setMaxUpStep(stage == Stage.GAMMA ? GAMMA_STEP_HEIGHT : STEP_HEIGHT);
        if (fillIfNew && this.getHealth() <= 0.0F) {
            this.setHealth(this.getMaxHealth());
        } else {
            this.setHealth(Mth.clamp((float) (this.getMaxHealth() * healthRatio), 1.0F, this.getMaxHealth()));
        }
    }

    public boolean isAdultStage() {
        Stage stage = this.getStage();
        return stage == Stage.ALPHA || stage == Stage.GAMMA;
    }

    private SoundEvent attackSoundForCurrentStage() {
        return this.isAdultStage() ? AntarchySoundEvents.JERRY_ADULT_ATTACK.get() : AntarchySoundEvents.JERRY_YOUNG_ATTACK.get();
    }

    private float voicePitch() {
        return this.isAdultStage() ? 0.9F + this.random.nextFloat() * 0.2F : 1.1F + this.random.nextFloat() * 0.25F;
    }

    private Stage nextGrowthStage() {
        return switch (this.getStage()) {
            case INFANT -> Stage.MATURE;
            case MATURE -> Stage.ALPHA;
            case ALPHA -> Stage.GAMMA;
            case GAMMA -> Stage.GAMMA;
        };
    }

    private Stage randomAdultStage() {
        return this.random.nextBoolean() ? Stage.ALPHA : Stage.GAMMA;
    }

    private record CaughtArrow(ItemStack item, AbstractArrow.Pickup pickup) {
    }

    private final class HoldStillGoal extends Goal {
        private HoldStillGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return JerryEntity.this.move() == JerryMove.SWALLOW || JerryEntity.this.host() != null;
        }

        @Override
        public void start() {
            JerryEntity.this.getNavigation().stop();
        }
    }

    private final class WanderGoal extends RandomStrollGoal {
        private WanderGoal() {
            super(JerryEntity.this, 0.9D);
        }

        @Override
        public boolean canUse() {
            return JerryEntity.this.getStage() != Stage.ALPHA && !JerryEntity.this.isPassenger() && super.canUse();
        }
    }

    private final class DriftGoal extends Goal {
        private static final double FLOATS_AT = 2.5D;

        private Vec3 drift = Vec3.ZERO;

        private DriftGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return JerryEntity.this.getStage() == Stage.ALPHA && JerryEntity.this.move() == JerryMove.NONE;
        }

        @Override
        public void tick() {
            JerryEntity jerry = JerryEntity.this;
            if (jerry.random.nextInt(30) == 0) {
                boolean low = jerry.level().clip(new ClipContext(jerry.position(), jerry.position().add(jerry.toWorld(new Vec3(0.0D, -FLOATS_AT, 0.0D))),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, jerry)).getType() != HitResult.Type.MISS;
                this.drift = new Vec3((jerry.random.nextDouble() - 0.5D) * 0.12D, low ? 0.05D : -0.03D, (jerry.random.nextDouble() - 0.5D) * 0.12D);
            }
            jerry.setDeltaMovement(jerry.getDeltaMovement().lerp(this.drift, 0.1D));
            jerry.face(jerry.position().add(jerry.toWorld(this.drift.scale(20.0D))));
        }
    }

    public enum Stage implements StringRepresentable {
        INFANT(0, "infant"),
        MATURE(1, "mature"),
        ALPHA(2, "alpha"),
        GAMMA(3, "gamma");

        private static final IntFunction<Stage> BY_ID = ByIdMap.continuous(Stage::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
        private final int id;
        private final String name;

        Stage(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int id() {
            return this.id;
        }

        public double maxHealth() {
            return switch (this) {
                case INFANT -> AntarchySettings.jerryInfantHealth();
                case MATURE -> AntarchySettings.jerryMatureHealth();
                case ALPHA -> AntarchySettings.jerryAlphaHealth();
                case GAMMA -> AntarchySettings.jerryGammaHealth();
            };
        }

        public double attackDamage() {
            return switch (this) {
                case INFANT -> AntarchySettings.jerryInfantAttackDamage();
                case MATURE -> AntarchySettings.jerryMatureAttackDamage();
                case ALPHA -> AntarchySettings.jerryAlphaAttackDamage();
                case GAMMA -> AntarchySettings.jerryGammaAttackDamage();
            };
        }

        public static Stage byId(int id) {
            return BY_ID.apply(id);
        }

        public static Stage byName(String name) {
            for (Stage stage : values()) {
                if (stage.name.equals(name.toLowerCase(Locale.ROOT))) {
                    return stage;
                }
            }
            return INFANT;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }
}
