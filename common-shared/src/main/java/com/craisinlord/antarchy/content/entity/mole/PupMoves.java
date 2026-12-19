package com.craisinlord.antarchy.content.entity.mole;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.MolevoreEntity;
import com.craisinlord.antarchy.content.entity.MolewormEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class PupMoves {
    public static final double NOT_PLAYING = -1.0D;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final int HILL_TICKS = 17;
    private static final int HIDDEN_TICKS = 6;
    private static final int HOP_TICKS = 6;
    private static final int OUT_TICKS = 8;
    private static final int DIG_IN_TICKS = 18;
    private static final int BITE_FROM = 2;
    private static final int BITE_TO = 7;
    private static final int MIN_UNDER_TICKS = 12;
    private static final int STRANDED_TRIES = 12;
    private static final int MAX_UNDER_TICKS = 240;
    private static final int REST_TICKS = 100;
    private static final int MAX_AIR_TICKS = 100;
    private static final int NIP_GAP_TICKS = 24;
    private static final int PIT_GAP_TICKS = 240;
    private static final int FIRST_PIT_TICKS = 100;
    private static final int MOST_UNDER = 5;
    private static final int SPOT_TRIES = 12;
    private static final double START_RANGE = 8.0D;
    private static final double LOSE_RANGE = 20.0D;
    private static final double CREW_RANGE = 24.0D;
    private static final double FLOOR_RANGE = 16.0D;
    private static final double TUNNEL_SPEED = 0.35D;
    private static final double HILL_DISTANCE = 1.1D;
    private static final double HOP_SPEED = 0.16D;
    private static final double HOP_LIFT = 0.25D;
    private static final double BITE_REACH = 0.35D;
    private static final double THROW_SPEED = 0.71D;
    private static final double THROW_LIFT = 0.6D;
    private static final double TUMBLE_DEGREES = 48.0D;

    private final MolewormEntity pup;
    private final MoleClods clods;
    private int age;
    private int rest;
    private int misses;
    private boolean bites;
    private boolean bitten;
    private float yaw;
    private Vec3 spot = Vec3.ZERO;
    @Nullable
    private Vec3 home;
    @Nullable
    private Vec3 thrown;
    @Nullable
    private MolePit pit;
    private int ringPlace;
    private long nippedAt;
    private long pitAt;

    public PupMoves(MolewormEntity pup) {
        this.pup = pup;
        this.clods = new MoleClods(pup);
    }

    public PupAct act() {
        return this.pup.pupAct();
    }

    public MoleClods clods() {
        return this.clods;
    }

    public boolean isBusy() {
        return this.act() != PupAct.NONE;
    }

    public boolean isUnder() {
        PupAct act = this.act();
        return act == PupAct.BURIED || act == PupAct.CHURN || act == PupAct.HILL && this.age < HIDDEN_TICKS;
    }

    @Nullable
    public Vec3 home() {
        return this.home;
    }

    public void actChanged() {
        this.age = 0;
    }

    public boolean playsDig() {
        PupAct act = this.act();
        return act == PupAct.HILL || act == PupAct.DIG_IN || act == PupAct.NIP && this.age < HOP_TICKS;
    }

    public double clipTick(float partialTick) {
        double time = this.age + partialTick;
        return switch (this.act()) {
            case HILL -> outOfHill(time);
            case NIP -> this.age < HOP_TICKS ? Math.max(0.0D, outOfHill(HILL_TICKS) - 5.0D * time) : NOT_PLAYING;
            case DIG_IN -> Math.min(39.0D, time * 40.0D / DIG_IN_TICKS);
            case TUMBLE -> time * 4.0D % 20.0D;
            default -> NOT_PLAYING;
        };
    }

    private static double outOfHill(double time) {
        return 35.0D - 0.35D * Math.max(0.0D, time - HIDDEN_TICKS);
    }

    public float tumble(float partialTick) {
        return this.act() == PupAct.TUMBLE ? (float) ((this.age + partialTick) * TUMBLE_DEGREES % 360.0D) : 0.0F;
    }

    public static boolean isBusyAround(Level level, LivingEntity target) {
        AABB around = target.getBoundingBox().inflate(FLOOR_RANGE);
        return !level.getEntitiesOfClass(MolewormEntity.class, around, pup -> pup.isAlive() && pup.moves().isAttacking()).isEmpty();
    }

    private boolean isAttacking() {
        PupAct act = this.act();
        return act == PupAct.CHURN || this.bites && (act == PupAct.HILL || act == PupAct.NIP);
    }

    public void throwAway(Entity attacker) {
        Vec3 away = this.pup.position().subtract(attacker.position()).multiply(1.0D, 0.0D, 1.0D);
        if (away.lengthSqr() < 1.0E-4D) {
            away = attacker.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        }
        if (away.lengthSqr() > 1.0E-4D && GravityApi.getGravityDirection(this.pup) == GravityDirection.DOWN) {
            this.thrown = away.normalize();
        }
    }

    public void stop() {
        if (this.isBusy()) {
            this.set(PupAct.NONE);
        }
    }

    public void beforeTick() {
        boolean server = this.pup.level() instanceof ServerLevel;
        if (server && this.thrown != null) {
            Vec3 way = this.thrown;
            this.thrown = null;
            if (this.pup.isAlive()) {
                this.yaw = yawOf(way);
                this.set(PupAct.TUMBLE);
            } else {
                this.stop();
            }
            this.launch(way, THROW_SPEED, THROW_LIFT);
        }
        this.pup.noPhysics = this.act().isPinned();
        if (server && this.isBusy()) {
            this.pup.getNavigation().stop();
            this.pup.setZza(0.0F);
            this.face();
        }
    }

    public void tick() {
        this.age++;
        if (!(this.pup.level() instanceof ServerLevel level)) {
            this.clods.tick(this.act(), this.age);
            return;
        }
        if (this.rest > 0) {
            this.rest--;
        }
        if (!this.pup.isAlive()) {
            this.stop();
            return;
        }
        switch (this.act()) {
            case NONE -> {
                if ((this.pup.tickCount + this.pup.getId()) % 5 == 0 && this.wantsUnder(level)) {
                    this.digIn(level);
                }
            }
            case DIG_IN -> this.tickDigIn(level);
            case BURIED -> this.tickBuried(level);
            case HILL -> this.tickHill();
            case NIP -> this.tickNip(level);
            case CHURN -> this.tickChurn(level);
            case TUMBLE -> this.tickTumble(level);
        }
        if (this.isBusy()) {
            this.face();
        }
    }

    private void set(PupAct act) {
        this.age = 0;
        this.misses = 0;
        this.home = null;
        this.pit = null;
        this.pup.setPupAct(act);
        this.pup.noPhysics = act.isPinned();
    }

    private void face() {
        this.pup.setYRot(this.yaw);
        this.pup.setYHeadRot(this.yaw);
        this.pup.setYBodyRot(this.yaw);
    }

    private void pin(Vec3 at) {
        this.pup.setPos(at.x, at.y, at.z);
        this.pup.setDeltaMovement(Vec3.ZERO);
        this.pup.resetFallDistance();
    }

    private void launch(Vec3 way, double speed, double lift) {
        this.pup.setOnGround(false);
        this.pup.setDeltaMovement(way.x * speed, lift, way.z * speed);
        this.pup.syncNow();
    }

    private static float yawOf(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private Vec3 forward() {
        return new Vec3(-Mth.sin(this.yaw * Mth.DEG_TO_RAD), 0.0D, Mth.cos(this.yaw * Mth.DEG_TO_RAD));
    }

    @Nullable
    private LivingEntity prey() {
        LivingEntity target = this.pup.getTarget();
        return target != null && target.isAlive() && target.level() == this.pup.level() && this.pup.canAttack(target)
                && target.distanceToSqr(this.pup) < LOSE_RANGE * LOSE_RANGE ? target : null;
    }

    private boolean isOnDirt(ServerLevel level) {
        Vec3 floor = this.pup.onGround() ? MoleLane.floorUnder(level, this.pup.position().add(0.0D, 0.2D, 0.0D), UP) : null;
        return floor != null && isDirt(level, floor);
    }

    private static boolean isDirt(ServerLevel level, Vec3 floor) {
        BlockPos below = BlockPos.containing(floor.x, floor.y - 0.5D, floor.z);
        return MoleDirt.isDiggable(level, below, level.getBlockState(below));
    }

    private boolean wantsUnder(ServerLevel level) {
        LivingEntity target = this.prey();
        return this.rest <= 0 && target != null && !this.pup.isMerging() && !this.pup.isPassenger() && !this.pup.isInWater()
                && target.distanceToSqr(this.pup) < START_RANGE * START_RANGE
                && GravityApi.getGravityDirection(this.pup) == GravityDirection.DOWN
                && this.isOnDirt(level)
                && this.crew(level, target).stream().filter(friend -> friend.moves().isBusy()).count() < MOST_UNDER
                && this.hillNear(level, target) != null;
    }

    private void digIn(ServerLevel level) {
        this.yaw = this.pup.getYRot();
        if (this.pitAt == 0L) {
            this.pitAt = level.getGameTime() + FIRST_PIT_TICKS - PIT_GAP_TICKS;
        }
        this.set(PupAct.DIG_IN);
        this.pup.setDeltaMovement(Vec3.ZERO);
        this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 0.8F, 1.0F);
    }

    private void tickDigIn(ServerLevel level) {
        Vec3 moving = this.pup.getDeltaMovement();
        this.pup.setDeltaMovement(0.0D, moving.y, 0.0D);
        if (this.age < DIG_IN_TICKS) {
            return;
        }
        if (!this.isOnDirt(level)) {
            this.rest = REST_TICKS;
            this.set(PupAct.NONE);
            return;
        }
        this.goUnder(this.pup.position());
        this.pup.clearFire();
    }

    private void goUnder(Vec3 at) {
        this.spot = at;
        this.set(PupAct.BURIED);
        this.pin(at);
    }

    private void tickBuried(ServerLevel level) {
        this.pin(this.spot);
        LivingEntity target = this.prey();
        if (target == null || this.age > MAX_UNDER_TICKS) {
            this.comeUp(level);
            return;
        }
        if (this.age >= MIN_UNDER_TICKS && (this.age + this.pup.getId()) % 3 == 0) {
            this.takeTurn(level, target);
        }
    }

    private void comeUp(ServerLevel level) {
        this.rest = REST_TICKS;
        Vec3 floor = MoleLane.floorUnder(level, this.spot.add(0.0D, 0.2D, 0.0D), UP);
        this.growHill(floor == null ? this.spot : floor, this.forward(), false);
    }

    private List<MolewormEntity> crew(ServerLevel level, LivingEntity target) {
        return level.getEntitiesOfClass(MolewormEntity.class, target.getBoundingBox().inflate(CREW_RANGE), friend -> friend.isAlive() && friend.getTarget() == target);
    }

    private void takeTurn(ServerLevel level, LivingEntity target) {
        List<MolevoreEntity> parents = level.getEntitiesOfClass(MolevoreEntity.class, target.getBoundingBox().inflate(CREW_RANGE), LivingEntity::isAlive);
        if (parents.stream().anyMatch(MolevoreEntity::isComingThrough)) {
            return;
        }
        List<MolewormEntity> crew = this.crew(level, target);
        long now = level.getGameTime();
        long lastNip = 0L;
        long lastPit = 0L;
        int busy = 0;
        boolean attacking = false;
        boolean churning = false;
        for (MolewormEntity friend : crew) {
            PupMoves moves = friend.moves();
            lastNip = Math.max(lastNip, moves.nippedAt);
            lastPit = Math.max(lastPit, moves.pitAt);
            attacking |= moves.isAttacking();
            churning |= moves.act() == PupAct.CHURN;
            busy += moves.isBusy() ? 1 : 0;
        }
        if (churning) {
            return;
        }
        if (this.pup.canDigHoles() && busy >= MolePit.CREW && now - lastPit >= PIT_GAP_TICKS) {
            MolePit found = MolePit.under(level, target.position(), this.pup.getRandom());
            if (found != null) {
                if (!attacking) {
                    this.startPit(crew, found, now);
                }
                return;
            }
        }
        if (now - lastNip < NIP_GAP_TICKS || parents.stream().anyMatch(MolevoreEntity::wantsFloor)) {
            return;
        }
        Vec3 hill = this.hillNear(level, target);
        if (hill == null) {
            if (!isInPit(level, target) && ++this.misses >= STRANDED_TRIES) {
                this.comeUp(level);
            }
            return;
        }
        this.misses = 0;
        if (this.age >= hill.distanceTo(this.spot) / TUNNEL_SPEED) {
            this.nippedAt = now;
            this.growHill(hill, target.position().subtract(hill), true);
        }
    }

    private static boolean isInPit(ServerLevel level, LivingEntity target) {
        Vec3 floor = MoleLane.floorUnder(level, target.position(), UP);
        return floor != null && MolePit.rimAbove(level, floor, UP) != null;
    }

    private void startPit(List<MolewormEntity> crew, MolePit found, long now) {
        List<PupMoves> ready = new ArrayList<>();
        for (MolewormEntity friend : crew) {
            PupMoves moves = friend.moves();
            if (moves.act() == PupAct.BURIED && moves.age >= MIN_UNDER_TICKS) {
                ready.add(moves);
            }
        }
        if (ready.size() < MolePit.CREW) {
            return;
        }
        ready.sort(Comparator.comparingDouble(moves -> moves.spot.distanceToSqr(found.middle())));
        for (int i = 0; i < MolePit.CREW; i++) {
            ready.get(i).churn(found, i, now);
        }
    }

    private void churn(MolePit found, int place, long now) {
        this.set(PupAct.CHURN);
        this.pit = found;
        this.home = this.spot;
        this.ringPlace = place;
        this.pitAt = now;
        this.nippedAt = now + MolePit.TICKS;
        this.pin(found.ringSpot(place, 0.0D));
    }

    private void tickChurn(ServerLevel level) {
        MolePit found = this.pit;
        Vec3 back = this.home;
        if (found == null || back == null) {
            this.goUnder(this.pup.position());
            return;
        }
        this.pin(found.ringSpot(this.ringPlace, this.age));
        if (this.age % 10 == 1 + this.ringPlace * 3) {
            this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 0.9F, 0.8F);
        }
        if (this.age < MolePit.TICKS) {
            return;
        }
        if (this.ringPlace == 0) {
            Vec3 middle = found.middle();
            found.dig(level, this.pup);
            level.sendParticles(ParticleTypes.POOF, middle.x, middle.y, middle.z, 20, 0.9D, 0.1D, 0.9D, 0.03D);
            level.playSound(null, middle.x, middle.y, middle.z, AntarchySoundEvents.MOLEVORE_DIG.get(), this.pup.getSoundSource(), 1.0F, 0.6F);
        }
        this.goUnder(back);
    }

    @Nullable
    private Vec3 hillNear(ServerLevel level, LivingEntity target) {
        double first = this.pup.getRandom().nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < SPOT_TRIES; i++) {
            double turn = first + i * Mth.TWO_PI / SPOT_TRIES;
            Vec3 way = new Vec3(Math.cos(turn), 0.0D, Math.sin(turn));
            Vec3 over = target.position().add(way.scale(HILL_DISTANCE)).add(0.0D, 1.2D, 0.0D);
            if (!isOpen(level, over)) {
                continue;
            }
            Vec3 floor = MoleLane.floorUnder(level, over, UP);
            if (floor != null && Math.abs(floor.y - target.getY()) <= 0.6D && isDirt(level, floor)
                    && isOpen(level, floor.add(0.0D, 0.2D, 0.0D))
                    && isOpen(level, floor.subtract(way.scale(0.75D)).add(0.0D, 0.2D, 0.0D))
                    && MoleLane.hasDodgeRoom(level, floor.subtract(way.scale(HILL_DISTANCE)), way, UP)) {
                return floor;
            }
        }
        return null;
    }

    private static boolean isOpen(ServerLevel level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        return MoleDirt.isOpen(level, pos, level.getBlockState(pos));
    }

    private void growHill(Vec3 at, Vec3 toward, boolean biting) {
        this.bites = biting;
        this.bitten = false;
        this.spot = at;
        this.yaw = yawOf(toward);
        this.set(PupAct.HILL);
        this.pin(at);
        this.face();
        this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 0.8F, 1.0F);
    }

    private void tickHill() {
        this.pin(this.spot);
        if (this.age == HILL_TICKS / 2) {
            this.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 0.8F, 1.15F);
        }
        if (this.age >= HILL_TICKS) {
            this.set(PupAct.NIP);
            this.launch(this.forward(), HOP_SPEED, HOP_LIFT);
            if (this.bites) {
                this.sound(AntarchySoundEvents.MOLEWORM_ATTACK.get(), 0.6F, 1.1F);
            }
        }
    }

    private void tickNip(ServerLevel level) {
        this.pup.syncNow();
        if (this.bites && !this.bitten && this.age >= BITE_FROM && this.age <= BITE_TO) {
            AABB mouth = this.pup.getBoundingBox().move(this.forward().scale(BITE_REACH));
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, mouth, this::isBitable)) {
                this.bitten = true;
                this.pup.nip(victim);
                break;
            }
        }
        if (this.age < OUT_TICKS || !this.pup.onGround() && this.age < MAX_AIR_TICKS) {
            return;
        }
        if (this.bites && this.prey() != null && this.isOnDirt(level)) {
            this.digIn(level);
        } else {
            this.rest = REST_TICKS;
            this.set(PupAct.NONE);
        }
    }

    private boolean isBitable(LivingEntity victim) {
        return victim == this.pup.getTarget() || victim instanceof Player && this.pup.canAttack(victim);
    }

    private void tickTumble(ServerLevel level) {
        this.pup.syncNow();
        if (this.age < 3 || !this.pup.onGround() && !this.pup.isInWater() && this.age < MAX_AIR_TICKS) {
            return;
        }
        level.sendParticles(ParticleTypes.POOF, this.pup.getX(), this.pup.getY() + 0.1D, this.pup.getZ(), 5, 0.15D, 0.05D, 0.15D, 0.02D);
        if (this.isOnDirt(level)) {
            this.digIn(level);
        } else {
            this.rest = REST_TICKS;
            this.set(PupAct.NONE);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        RandomSource random = this.pup.getRandom();
        this.pup.playSound(sound, volume, pitch + random.nextFloat() * 0.1F);
    }
}
