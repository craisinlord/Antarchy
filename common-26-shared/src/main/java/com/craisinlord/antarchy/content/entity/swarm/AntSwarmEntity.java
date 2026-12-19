package com.craisinlord.antarchy.content.entity.swarm;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import com.craisinlord.antarchy.content.entity.ant.BaseAntEntity;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class AntSwarmEntity extends Entity {
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANTS = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3fc> POINT = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.VECTOR3);

    private static final EntityDataAccessor<Float> WAVE_SPEED = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SMASHES = SynchedEntityData.defineId(AntSwarmEntity.class, EntityDataSerializers.BOOLEAN);

    private static final Identifier RIDE_SPEED = Antarchy.id("ant_swarm_ride_speed");
    private static final Identifier RIDE_STEP = Antarchy.id("ant_swarm_ride_step");

    private static final double COMMAND_RANGE = 24.0D;
    private static final double LEASH = 32.0D;
    private static final double ARRIVED = 1.5D;
    private static final double GATHER_RADIUS = 5.0D;
    private static final double BRIDGE_SPACING = 0.75D;
    private static final int BITE_INTERVAL = 10;
    private static final int ANT_BITE_INTERVAL = 20;
    private static final int TRAVEL_TICKS = 200;
    private static final int ATTACK_TICKS = 100;
    private static final int GATHER_TICKS = 30;
    private static final int RIDE_GRACE_TICKS = 6;
    private static final int RIDE_AIR_TICKS = 10;
    private static final double RIDE_STEP_HEIGHT = 0.5D;
    private static final int STILL_TICKS = 40;
    private static final double STILL = 1.0D;
    private static final double WAVE_ROOM = 2.6D;
    private static final int SOFT_LANDING_TICKS = 60;

    private final List<ItemStack> carried = new ArrayList<>();
    private final List<AntBridgeEntity> bridge = new ArrayList<>();
    @Nullable
    private UUID ownerId;
    private AntSwarmState arriveAs = AntSwarmState.GATHER;
    private int stateTicks;
    private int carriedXp;
    private int rideGrace;
    private int rideAirTicks;
    private int still;
    private Vec3 stillAt = Vec3.ZERO;
    private boolean landing;
    @Nullable
    private AntWave wave;
    final AntWaveRide ride = new AntWaveRide();
    private final AntColony colony = new AntColony();
    private final Int2BooleanOpenHashMap ownerAllows = new Int2BooleanOpenHashMap();

    public AntSwarmEntity(EntityType<? extends AntSwarmEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static AntSwarmEntity call(ServerPlayer wearer) {
        AntSwarmEntity swarm = new AntSwarmEntity(AntarchyObjects.ANT_SWARM.get(), wearer.level());
        swarm.ownerId = wearer.getUUID();
        swarm.entityData.set(OWNER, wearer.getId());
        swarm.entityData.set(ANTS, AntSwarms.antsFor(wearer));
        swarm.setPos(wearer.position());
        wearer.level().addFreshEntity(swarm);
        return swarm;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, AntSwarmState.FOLLOW.ordinal());
        builder.define(ANTS, 0);
        builder.define(OWNER, -1);
        builder.define(TARGET, -1);
        builder.define(POINT, new Vector3f());
        builder.define(WAVE_SPEED, 0.0F);
        builder.define(SMASHES, false);
    }

    public AntSwarmState state() {
        return AntSwarmState.byId(this.entityData.get(STATE));
    }

    public int ants() {
        return this.entityData.get(ANTS);
    }

    @Nullable
    public Entity owner() {
        return this.level().getEntity(this.entityData.get(OWNER));
    }

    @Nullable
    public Entity target() {
        int id = this.entityData.get(TARGET);
        return id < 0 ? null : this.level().getEntity(id);
    }

    float waveSpeed() {
        return this.entityData.get(WAVE_SPEED);
    }

    public boolean smashes() {
        return this.entityData.get(SMASHES);
    }

    public Vec3 point() {
        return new Vec3(this.entityData.get(POINT));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (this.state() == AntSwarmState.WAVE) {
                AntWaveRide.track(this);
            } else {
                this.ride.letGo();
            }
            return;
        }
        ServerPlayer wearer = this.wearer();
        int ants = wearer == null ? 0 : AntSwarms.antsFor(wearer);
        if (wearer == null || !wearer.isAlive() || wearer.isSpectator() || ants <= 0) {
            this.discard();
            return;
        }
        if (this.ants() != ants) {
            this.entityData.set(ANTS, ants);
        }
        boolean fullSet = AntSwarms.fullSet(wearer);
        this.colony.upkeep(wearer, ants, fullSet);
        AntSwarms.guard(wearer, this.colony.ants());
        this.stateTicks++;
        switch (this.state()) {
            case FOLLOW -> this.follow(wearer);
            case RIDE -> this.ride(wearer);
            case MARCH -> this.march(wearer);
            case ATTACK -> this.attack(wearer);
            case GATHER -> this.gather(wearer);
            case RETURN -> this.comeBack(wearer);
            case BRIDGE -> this.holdBridge(wearer);
            case WAVE -> this.surf(wearer, fullSet);
        }
        this.softenLanding(wearer);
        this.updateRide(wearer);
    }

    @Nullable
    private ServerPlayer wearer() {
        if (this.ownerId == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getPlayerByUUID(this.ownerId) instanceof ServerPlayer player ? player : null;
    }

    void toggleWave(ServerPlayer wearer) {
        if (this.state() == AntSwarmState.WAVE) {
            this.breakWave(wearer);
            return;
        }
        if (!this.canFormWave(wearer)) {
            refuse(wearer);
            return;
        }
        this.letGo();
        this.handOver(wearer);
        this.colony.forEach(ant -> ant.colonyCarry(ItemStack.EMPTY));
        this.still = 0;
        this.rideGrace = 0;
        this.wave = new AntWave();
        this.entityData.set(WAVE_SPEED, (float) AntarchySettings.antzillaArmorWaveSpeed());
        this.entityData.set(SMASHES, AntWave.smashes(wearer));
        this.setState(AntSwarmState.WAVE);
        AntWaveRide.track(this);
        this.level().playSound(null, wearer.getX(), wearer.getY(), wearer.getZ(), SoundEvents.RAVAGER_STEP, SoundSource.PLAYERS, 1.5F, 0.6F);
    }

    private boolean canFormWave(ServerPlayer wearer) {
        return AntSwarms.fullSet(wearer) && wearer.onGround() && canRide(wearer)
                && GravityApi.getGravityDirection(wearer) == GravityDirection.DOWN
                && this.colony.ants().size() * 2 >= this.ants()
                && this.level().noCollision(wearer, wearer.getBoundingBox().expandTowards(0.0D, WAVE_ROOM, 0.0D));
    }

    private void surf(ServerPlayer wearer, boolean fullSet) {
        this.still++;
        if (wearer.position().distanceTo(this.stillAt) > STILL) {
            this.still = 0;
            this.stillAt = wearer.position();
        }
        this.setPos(wearer.position());
        this.colony.tuckUnder(wearer);
        wearer.resetFallDistance();
        this.rideGrace = fullSet && canRide(wearer) ? 0 : this.rideGrace + 1;
        if (this.wave == null || this.rideGrace > RIDE_GRACE_TICKS || this.still > STILL_TICKS) {
            this.breakWave(wearer);
            return;
        }
        this.wave.roll(wearer, this.smashes());
    }

    private void breakWave(ServerPlayer wearer) {
        this.wave = null;
        this.landing = true;
        this.colony.surface(wearer);
        this.setState(AntSwarmState.FOLLOW);
    }

    private void softenLanding(ServerPlayer wearer) {
        if (!this.landing || this.state() == AntSwarmState.WAVE) {
            return;
        }
        wearer.resetFallDistance();
        this.landing = this.stateTicks < SOFT_LANDING_TICKS && (this.stateTicks < 3 || !wearer.onGround());
    }

    void rally(ServerPlayer wearer, LivingEntity enemy) {
        AntSwarmState state = this.state();
        if (state == AntSwarmState.ATTACK && this.target() == enemy) {
            this.stateTicks = 0;
            return;
        }
        if (state != AntSwarmState.FOLLOW && state != AntSwarmState.RIDE || enemy.distanceTo(wearer) > COMMAND_RANGE || !canBite(wearer, enemy)) {
            return;
        }
        this.setState(AntSwarmState.ATTACK);
        this.entityData.set(TARGET, enemy.getId());
    }

    void command(ServerPlayer wearer) {
        if (this.state() == AntSwarmState.WAVE) {
            this.breakWave(wearer);
            return;
        }
        if (this.state().busy()) {
            this.recall();
            return;
        }
        Optional<AntBridgePlan> bridge = AntBridgePlan.across(wearer, this.longestBridge());
        if (bridge.isPresent()) {
            this.buildBridge(bridge.get());
            return;
        }
        HitResult aim = aim(wearer);
        if (aim instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity victim) {
            this.entityData.set(TARGET, victim.getId());
            this.sendOut(wearer, victim.position(), AntSwarmState.ATTACK);
        } else if (aim.getType() == HitResult.Type.BLOCK) {
            this.sendOut(wearer, aim.getLocation(), AntSwarmState.GATHER);
        } else {
            refuse(wearer);
        }
    }

    private static void refuse(ServerPlayer wearer) {
        wearer.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.VILLAGER_NO), SoundSource.PLAYERS,
                wearer.getX(), wearer.getY(), wearer.getZ(), 0.6F, 1.4F, wearer.getRandom().nextLong()));
    }

    private void recall() {
        this.letGo();
        this.setState(AntSwarmState.RETURN);
    }

    private void sendOut(ServerPlayer wearer, Vec3 to, AntSwarmState then) {
        this.setPos(wearer.position());
        this.entityData.set(POINT, to.toVector3f());
        this.arriveAs = then;
        this.setState(AntSwarmState.MARCH);
        this.level().playSound(null, wearer.getX(), wearer.getY(), wearer.getZ(), SoundEvents.SILVERFISH_AMBIENT, SoundSource.PLAYERS, 0.8F, 1.6F);
    }

    private static HitResult aim(ServerPlayer wearer) {
        Vec3 eye = wearer.getEyePosition();
        Vec3 reach = eye.add(wearer.getLookAngle().scale(COMMAND_RANGE));
        BlockHitResult block = wearer.level().clip(new ClipContext(eye, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wearer));
        Vec3 end = block.getType() == HitResult.Type.MISS ? reach : block.getLocation();
        AABB area = wearer.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0D);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(wearer.level(), wearer, eye, end, area,
                candidate -> candidate instanceof LivingEntity living && canBite(wearer, living), 0.3F);
        return entity != null ? entity : block;
    }

    static boolean canBite(ServerPlayer wearer, LivingEntity victim) {
        if (victim instanceof BaseAntEntity ant && ant.serves(wearer)) {
            return false;
        }
        if (victim == wearer || !victim.isAlive() || victim.isAlliedTo(wearer)) {
            return false;
        }
        if (victim instanceof OwnableEntity pet && pet.getOwnerReference() != null && wearer.getUUID().equals(pet.getOwnerReference().getUUID())) {
            return false;
        }
        return !(victim instanceof Player) || wearer.level().getGameRules().get(GameRules.PVP);
    }

    private void setState(AntSwarmState state) {
        this.stateTicks = 0;
        this.ownerAllows.clear();
        this.entityData.set(STATE, state.ordinal());
        if (state != AntSwarmState.ATTACK && state != AntSwarmState.MARCH) {
            this.entityData.set(TARGET, -1);
        }
    }

    private void follow(ServerPlayer wearer) {
        this.setPos(wearer.position());
        this.colony.follow(wearer, false);
        if (canRide(wearer) && wearer.isSprinting() && wearer.onGround()) {
            this.setState(AntSwarmState.RIDE);
        }
    }

    private void ride(ServerPlayer wearer) {
        this.setPos(wearer.position());
        this.colony.follow(wearer, true);
        this.rideAirTicks = wearer.onGround() ? 0 : this.rideAirTicks + 1;
        boolean grounded = this.rideAirTicks <= RIDE_AIR_TICKS;
        wearer.resetFallDistance();
        this.rideGrace = grounded && canRide(wearer) && wearer.isSprinting() ? 0 : this.rideGrace + 1;
        if (this.rideGrace > RIDE_GRACE_TICKS) {
            this.setState(AntSwarmState.FOLLOW);
        }
    }

    private static boolean canRide(ServerPlayer wearer) {
        return !wearer.isPassenger() && !wearer.isInWater() && !wearer.isFallFlying() && !wearer.getAbilities().flying;
    }

    private void march(ServerPlayer wearer) {
        Entity target = this.target();
        if (this.arriveAs == AntSwarmState.ATTACK) {
            if (!(target instanceof LivingEntity living) || !canBite(wearer, living)) {
                this.setState(AntSwarmState.RETURN);
                return;
            }
            this.entityData.set(POINT, target.position().toVector3f());
        }
        if (this.position().distanceTo(wearer.position()) > LEASH) {
            this.setState(AntSwarmState.RETURN);
            return;
        }
        if (this.travel(this.point())) {
            this.setState(this.arriveAs);
        }
    }

    private void attack(ServerPlayer wearer) {
        if (!(this.target() instanceof LivingEntity victim) || !canBite(wearer, victim) || this.stateTicks > ATTACK_TICKS
                || victim.distanceTo(wearer) > LEASH) {
            this.setState(AntSwarmState.RETURN);
            return;
        }
        this.setPos(victim.position());
        List<BaseAntEntity> ants = this.colony.ants();
        float share = (float) (AntarchySettings.antzillaArmorBiteDamage() * ANT_BITE_INTERVAL / BITE_INTERVAL / AntSwarms.mostAnts());
        double reach = victim.getBbWidth() / 2.0D + 1.1D;
        for (int i = 0; i < ants.size(); i++) {
            BaseAntEntity ant = ants.get(i);
            AntColony.release(ant);
            double away = Math.sqrt(ant.distanceToSqr(victim.getX(), Math.clamp(ant.getY(), victim.getY(), victim.getY() + victim.getBbHeight()), victim.getZ()));
            if (away > reach) {
                if ((this.stateTicks + i) % 8 == 0) {
                    Vec3 side = victim.position().add(AntColony.ring(i, victim.getBbWidth() / 2.0D + 0.4D));
                    ant.getNavigation().moveTo(side.x, side.y, side.z, 2.0D);
                }
                continue;
            }
            ant.getLookControl().setLookAt(victim);
            if ((this.stateTicks + i * 7) % ANT_BITE_INTERVAL == 0) {
                ant.colonyBite();
                int iframes = EntityMotionSync.invulnerableTime(victim);
                if (this.level() instanceof ServerLevel level && victim.hurtServer(level, AntarchyDamageTypes.source(level, AntarchyDamageTypes.ANTZILLA_SWARM_BITE, wearer), share)) {
                    AntSwarms.onHit(wearer, victim);
                }
                if (iframes <= 10) {
                    EntityMotionSync.invulnerableTime(victim, Math.min(EntityMotionSync.invulnerableTime(victim), iframes));
                }
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ANT_BITE_INTERVAL * 2, 1), wearer);
            }
        }
    }

    private void gather(ServerPlayer wearer) {
        this.colony.goTo(this.position(), GATHER_RADIUS, false);
        AABB area = new AABB(this.blockPosition()).inflate(GATHER_RADIUS);
        for (ItemEntity item : this.level().getEntitiesOfClass(ItemEntity.class, area, item -> item.isAlive() && this.mayTake(wearer, item))) {
            this.carried.add(item.getItem().copy());
            item.discard();
        }
        for (ExperienceOrb orb : this.level().getEntitiesOfClass(ExperienceOrb.class, area, ExperienceOrb::isAlive)) {
            this.carriedXp += orb.getValue();
            orb.discard();
        }
        if (this.stateTicks > GATHER_TICKS) {
            this.showCarrying();
            this.setState(AntSwarmState.RETURN);
        }
    }

    private void showCarrying() {
        List<BaseAntEntity> ants = this.colony.ants();
        for (int i = 0; i < ants.size() && i < this.carried.size(); i++) {
            ants.get(i).colonyCarry(this.carried.get(i));
        }
    }

    private boolean mayTake(ServerPlayer wearer, ItemEntity item) {
        if (item.hasPickUpDelay()) {
            return false;
        }
        int id = item.getId();
        if (this.ownerAllows.containsKey(id)) {
            return this.ownerAllows.get(id);
        }
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, wearer.registryAccess());
        item.saveWithoutId(output);
        boolean allowed = output.buildResult().read("Owner", UUIDUtil.CODEC).map(wearer.getUUID()::equals).orElse(true);
        this.ownerAllows.put(id, allowed);
        return allowed;
    }

    private void comeBack(ServerPlayer wearer) {
        int home = this.colony.goTo(wearer.position(), 3.5D, true);
        if (home * 2 >= this.colony.size() || this.stateTicks > TRAVEL_TICKS) {
            this.handOver(wearer);
            this.colony.forEach(ant -> ant.colonyCarry(ItemStack.EMPTY));
            this.setState(AntSwarmState.FOLLOW);
        }
    }

    private boolean travel(Vec3 to) {
        int there = this.colony.goTo(to, ARRIVED + 1.0D, true);
        List<BaseAntEntity> ants = this.colony.ants();
        if (!ants.isEmpty()) {
            BaseAntEntity lead = ants.get(0);
            for (BaseAntEntity ant : ants) {
                if (ant.distanceToSqr(to) < lead.distanceToSqr(to)) {
                    lead = ant;
                }
            }
            this.setPos(lead.position());
        }
        return there * 3 >= Math.max(1, ants.size()) || this.stateTicks > TRAVEL_TICKS;
    }

    private double longestBridge() {
        return Math.max(4.0D, this.colony.size() * BRIDGE_SPACING);
    }

    private void buildBridge(AntBridgePlan plan) {
        this.letGo();
        this.setPos(plan.start());
        this.entityData.set(POINT, plan.end().toVector3f());
        Vec3 step = plan.end().subtract(plan.start()).normalize().scale(BRIDGE_SPACING);
        int pieces = (int) Math.ceil(plan.length() / BRIDGE_SPACING);
        for (int i = 0; i <= pieces; i++) {
            this.bridge.add(AntBridgeEntity.hold(this.level(), plan.start().add(step.scale(i))));
        }
        this.setState(AntSwarmState.BRIDGE);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SILVERFISH_STEP, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private void holdBridge(ServerPlayer wearer) {
        if (this.stateTicks > AntarchySettings.antzillaArmorBridgeTicks() || this.position().distanceTo(wearer.position()) > LEASH) {
            this.recall();
            return;
        }
        List<BaseAntEntity> ants = this.colony.ants();
        if (ants.isEmpty() || this.bridge.isEmpty()) {
            return;
        }
        Vec3 start = this.position();
        Vec3 span = this.point().subtract(start);
        float yaw = (float) (Mth.atan2(span.z, span.x) * Mth.RAD_TO_DEG) - 90.0F;
        for (int i = 0; i < ants.size(); i++) {
            BaseAntEntity ant = ants.get(i);
            double along = ants.size() == 1 ? 0.5D : i / (double) (ants.size() - 1);
            Vec3 at = start.add(span.scale(along));
            ant.getNavigation().stop();
            ant.setNoGravity(true);
            ant.setDeltaMovement(Vec3.ZERO);
            ant.snapTo(at.x, at.y - AntBridgeEntity.THICKNESS - ant.getBbHeight(), at.z, yaw, 0.0F);
            ant.setYHeadRot(yaw);
            ant.resetFallDistance();
        }
    }

    private void letGo() {
        this.bridge.forEach(Entity::discard);
        this.bridge.clear();
        this.colony.forEach(AntColony::release);
    }

    private void updateRide(ServerPlayer wearer) {
        boolean riding = this.state() == AntSwarmState.RIDE || this.state() == AntSwarmState.WAVE;
        AttributeInstance speed = wearer.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance step = wearer.getAttribute(Attributes.STEP_HEIGHT);
        if (riding) {
            double bonus = AntarchySettings.antzillaArmorRideSpeed() * this.strength();
            keep(speed, RIDE_SPEED, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            keep(step, RIDE_STEP, RIDE_STEP_HEIGHT, AttributeModifier.Operation.ADD_VALUE);
        } else {
            stopRiding(wearer);
        }
    }

    private static void keep(@Nullable AttributeInstance attribute, Identifier id, double amount, AttributeModifier.Operation operation) {
        if (attribute == null) {
            return;
        }
        AttributeModifier current = attribute.getModifier(id);
        if (current == null || current.amount() != amount || current.operation() != operation) {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static void stopRiding(LivingEntity wearer) {
        AttributeInstance speed = wearer.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance step = wearer.getAttribute(Attributes.STEP_HEIGHT);
        if (speed != null) {
            speed.removeModifier(RIDE_SPEED);
        }
        if (step != null) {
            step.removeModifier(RIDE_STEP);
        }
    }

    private double strength() {
        return Math.min(1.0D, this.ants() / (double) AntSwarms.mostAnts());
    }

    boolean isStranded() {
        return (!this.carried.isEmpty() || this.carriedXp > 0)
                && this.level() instanceof ServerLevel level && !level.isPositionEntityTicking(this.blockPosition());
    }

    void settle(@Nullable ServerPlayer wearer) {
        if (wearer != null && wearer.isAlive()) {
            this.handOver(wearer);
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        List<ItemStack> stacks = List.copyOf(this.carried);
        int xp = this.carriedXp;
        this.carried.clear();
        this.carriedXp = 0;
        stacks.forEach(stack -> this.spawnAtLocation(level, stack, 0.0F));
        if (xp > 0) {
            ExperienceOrb.award(level, this.position(), xp);
        }
    }

    private void handOver(Player wearer) {
        List<ItemStack> stacks = List.copyOf(this.carried);
        int xp = this.carriedXp;
        this.carried.clear();
        this.carriedXp = 0;
        for (ItemStack stack : stacks) {
            wearer.getInventory().add(stack);
            if (!stack.isEmpty()) {
                EntityMotionSync.drop(wearer, stack);
            }
        }
        if (xp > 0) {
            wearer.giveExperiencePoints(xp);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) {
            this.letGo();
            this.colony.dismissAll();
            ServerPlayer wearer = this.ownerId == null ? null : this.level().getServer().getPlayerList().getPlayer(this.ownerId);
            if (wearer != null) {
                stopRiding(wearer);
                AntSwarms.guard(wearer, List.of());
            }
            this.settle(wearer);
            AntSwarms.forget(this);
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }
}
