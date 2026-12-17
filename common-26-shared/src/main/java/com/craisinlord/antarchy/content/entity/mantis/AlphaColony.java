package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public final class AlphaColony {
    private static final double SCAN_RANGE = 64.0D;
    private static final double RECRUIT_RANGE = 24.0D;
    private static final int COMPANY = 2;
    private static final int FIRST_STAGE_CAP = 3;
    private static final int GLIMMER_EXTRA_WAVE = 1;
    private static final int GLIMMER_EXTRA_CAP = 2;
    private static final int WAVE = 3;
    private static final int FLY_IN_TICKS = 38;
    private static final int FLY_IN_SPACING = 7;
    private static final double FLY_FROM = 20.0D;
    private static final double FLY_HEIGHT = 11.0D;
    private static final double LAND_RADIUS = 7.0D;
    private static final double DART_LENGTH = 8.2D;
    private static final double DART_HALF_WIDTH = 0.95D;
    private static final double DART_NEAREST = 3.5D;
    private static final double DART_FARTHEST = 9.5D;
    private static final double DART_BODY = 2.6D;
    private static final int DART_TELL = 24;
    private static final int DART_HOLD = 6;
    private static final int DART_SPACING = 27;
    private static final int RETRY = 6;
    private static final double KNOCK_REACH = 3.4D;

    private final AlphaFight fight;
    private final AlphaMantisEntity boss;
    private long fightUntil;
    private long nextDart;

    AlphaColony(AlphaFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    public List<MantisEntity> members() {
        UUID owner = this.boss.getUUID();
        return this.fight.level().getEntitiesOfClass(MantisEntity.class, this.boss.getBoundingBox().inflate(SCAN_RANGE),
                mantis -> mantis.isAlive() && mantis.isOwnedBy(owner));
    }

    public boolean owns(Entity entity) {
        return entity instanceof MantisEntity mantis && mantis.isOwnedBy(this.boss.getUUID());
    }

    public void release() {
        this.fightUntil = 0L;
        this.members().forEach(MantisEntity::releaseFromAlpha);
    }

    public boolean fighting() {
        return this.fight.now() < this.fightUntil;
    }

    void letFight(int ticks) {
        if (!this.members().isEmpty()) {
            this.fightUntil = this.fight.now() + ticks;
            this.nextDart = this.fight.now() + RETRY;
        }
    }

    private int cap() {
        int configured = AntarchySettings.alphaMantisMaxMinions();
        return (this.boss.stage() > 1 ? configured : Math.min(FIRST_STAGE_CAP, configured)) + (this.boss.isGlimmerEcho() ? GLIMMER_EXTRA_CAP : 0);
    }

    boolean wantsCall() {
        return this.boss.stage() < 3 && this.cap() > 0 && this.members().size() <= 1;
    }

    void gather() {
        int wanted = Math.min(COMPANY, this.cap()) - this.members().size();
        List<MantisEntity> wild = new ArrayList<>(this.fight.level().getEntitiesOfClass(MantisEntity.class, this.boss.getBoundingBox().inflate(RECRUIT_RANGE),
                mantis -> mantis.getClass() == MantisEntity.class && mantis.isAlive() && !mantis.hasAlpha() && !mantis.hasCustomName()
                        && mantis.isGlimmerEcho() == this.boss.isGlimmerEcho()));
        wild.sort(Comparator.comparingDouble(mantis -> mantis.distanceToSqr(this.boss)));
        for (MantisEntity mantis : wild) {
            if (wanted <= 0) {
                return;
            }
            mantis.recruit(this.boss);
            mantis.setTarget(this.boss.getTarget());
            wanted--;
        }
        this.flyIn(wanted);
    }

    void call() {
        this.boss.restartSummonCooldown();
        int wave = WAVE + (this.boss.isGlimmerEcho() ? GLIMMER_EXTRA_WAVE : 0);
        this.flyIn(Math.min(wave, this.cap() - this.members().size()));
    }

    private void flyIn(int count) {
        double turn = this.fight.random().nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < count; i++) {
            this.flyIn(turn + i * Math.PI * 2.0D / count, FLY_IN_TICKS + i * FLY_IN_SPACING);
        }
    }

    private void flyIn(double angle, int ticks) {
        LivingEntity foe = this.fight.foe();
        Vec3 middle = foe == null ? this.boss.position() : this.boss.position().lerp(foe.position(), 0.5D);
        Vec3 wanted = AlphaFight.off(middle, angle, LAND_RADIUS, 0.0D);
        Vec3 land = this.fight.floor().nearestOpen(wanted.x, wanted.z);
        MantisEntity mantis = AntarchyObjects.MANTIS.get().create(this.fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (mantis == null || land == null) {
            return;
        }
        Vec3 over = land.add(0.0D, 1.5D, 0.0D);
        Vec3 far = AlphaFight.off(land, angle, FLY_FROM, 0.0D).add(0.0D, FLY_HEIGHT, 0.0D);
        Vec3 hit = this.fight.level().clip(new ClipContext(over, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mantis)).getLocation();
        Vec3 from = over.add(hit.subtract(over).scale(Math.max(0.0D, 1.0D - 2.0D / Math.max(2.0D, hit.distanceTo(over)))));
        mantis.snapTo(from.x, from.y, from.z, (float) -Math.toDegrees(angle + Math.PI), 0.0F);
        mantis.setAlphaOwner(this.boss);
        GlimmerEchoes.markSummon(this.boss, mantis);
        mantis.finalizeSpawn(this.fight.level(), this.fight.level().getCurrentDifficultyAt(mantis.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
        mantis.setTarget(foe);
        this.fight.level().addFreshEntity(mantis);
        mantis.follower().flyIn(from, land, ticks);
    }

    void tick(boolean mayAttack) {
        long now = this.fight.now();
        if (mayAttack && now < this.fightUntil && now >= this.nextDart) {
            this.nextDart = now + (this.dart() ? DART_SPACING : RETRY);
        }
    }

    private boolean dart() {
        LivingEntity foe = this.fight.foe();
        if (foe == null) {
            return false;
        }
        Vec3 aimed = this.fight.footing(foe);
        List<MantisEntity> ready = new ArrayList<>(this.members());
        ready.removeIf(mantis -> !mantis.follower().free() || !mantis.onGround() || Math.abs(mantis.getY() - aimed.y) > 1.6D
                || AlphaFight.flatDistance(mantis.position(), aimed) < DART_NEAREST
                || AlphaFight.flatDistance(mantis.position(), aimed) > DART_FARTHEST || !mantis.hasLineOfSight(foe));
        if (ready.isEmpty()) {
            return false;
        }
        MantisEntity mantis = ready.get(this.fight.random().nextInt(ready.size()));
        long now = this.fight.now();
        Vec3 from = mantis.position();
        double angle = AlphaFight.angleTo(from, aimed);
        double run = this.fight.floor().reach(from, angle, DART_LENGTH - 1.4D);
        GroundMark mark = this.fight.laneMark(AlphaFight.off(from, angle, 0.6D, 0.0D), angle, DART_HALF_WIDTH, run + 1.4D, now, now + DART_TELL, DART_HOLD);
        if (run < 2.0D || !this.fight.staysFair(mark)) {
            return false;
        }
        AlphaStrike strike = this.fight.strike(mark, (float) mantis.getAttributeValue(Attributes.ATTACK_DAMAGE), 0.4D, null).unmarked();
        strike.source = mantis;
        strike.reaching(victim -> mantis.isAlive() && mantis.action() == MantisAction.MINI_LUNGE
                && Math.abs(mark.along(victim.getX(), victim.getZ()) - mark.along(mantis.getX(), mantis.getZ())) < DART_BODY);
        mantis.follower().dart(angle, AlphaFight.off(from, angle, run, 0.0D), now + DART_TELL);
        return true;
    }

    void cutDown(MantisEntity mantis, Vec3 away) {
        Vec3 from = mantis.position();
        Vec3 land = this.fight.stepToward(from, Math.atan2(away.x, away.z), KNOCK_REACH);
        mantis.follower().knock(this.fight.floor().onGround(land.x, land.z), true, mantis::dieWhereItLies);
        this.fight.effects().crit(from.add(0.0D, 1.2D, 0.0D));
    }

    void knockAside(MantisEntity mantis, double angle) {
        Vec3 land = this.fight.stepToward(mantis.position(), angle, KNOCK_REACH * 1.6D);
        mantis.follower().knock(this.fight.floor().onGround(land.x, land.z), false, null);
        this.fight.effects().crit(mantis.position().add(0.0D, 1.2D, 0.0D));
    }

    void drop(MantisEntity mantis) {
        Vec3 at = mantis.position();
        mantis.follower().knock(this.fight.floor().onGround(at.x, at.z), true, mantis::dieWhereItLies);
    }
}
