package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.BomberEntity;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BomberPack {
    private static final double LAUNCH_SPEED = 1.2D;
    private static final double LAUNCH_LIFT = 0.4D;
    private static final int MOST = 6;
    private static final int AIRBORNE_TICKS = 20;
    private static final double KNOCK_SPEED = 0.9D;
    private static final double KNOCKER_RANGE = 6.0D;
    private static final int KNOCK_TICKS = 14;
    private static final double REACH = 1.1D;
    private static final double REACH_UP = 3.5D;
    private static final int JAM_PAUSE_TICKS = 400;

    private final ToreterrorFight fight;
    private final ToreterrorEntity boss;
    private final List<Flier> fliers = new ArrayList<>();
    private long jamReady;

    BomberPack(ToreterrorFight fight) {
        this.fight = fight;
        this.boss = fight.boss();
    }

    boolean hasRoom() {
        return this.fliers.size() < MOST;
    }

    void launch(Vec3 muzzle, double angle) {
        LivingEntity target = this.fight.aim();
        BomberEntity bomber = AntarchyObjects.BOMBER.get().create(this.fight.level(), EntitySpawnReason.MOB_SUMMONED);
        if (target == null || bomber == null) {
            return;
        }
        bomber.snapTo(muzzle.x, muzzle.y, muzzle.z, (float) -Math.toDegrees(angle), 0.0F);
        bomber.setDeltaMovement(ToreterrorFight.direction(angle).scale(LAUNCH_SPEED).add(0.0D, LAUNCH_LIFT, 0.0D));
        bomber.setTarget(target);
        GlimmerEchoes.markSummon(this.boss, bomber);
        this.fight.level().addFreshEntity(bomber);
        bomber.primeFuse();
        this.fliers.add(new Flier(bomber));
    }

    boolean tick(@Nullable ToreterrorAttack running) {
        this.fliers.removeIf(flier -> flier.bomber.isRemoved());
        long now = this.fight.now();
        for (Flier flier : List.copyOf(this.fliers)) {
            Vec3 from = flier.at;
            Vec3 to = flier.bomber.position();
            flier.at = to;
            if (flier.bomber.tickCount > AIRBORNE_TICKS && to.subtract(from).horizontalDistance() > KNOCK_SPEED && this.swungAt(from)) {
                flier.knockedUntil = now + KNOCK_TICKS;
            }
            if (now < flier.knockedUntil && now >= this.jamReady && this.canJam(running) && this.reaches(from, to)) {
                this.jamReady = now + JAM_PAUSE_TICKS;
                this.fliers.remove(flier);
                flier.bomber.discard();
                return true;
            }
        }
        return false;
    }

    void clear() {
        this.fliers.forEach(flier -> flier.bomber.discard());
        this.fliers.clear();
        this.jamReady = 0L;
    }

    private boolean swungAt(Vec3 spot) {
        return this.fight.foes().stream().anyMatch(foe -> EntityMotionSync.isSwinging(foe) && foe.position().distanceTo(spot) < KNOCKER_RANGE);
    }

    private boolean canJam(@Nullable ToreterrorAttack running) {
        if (this.boss.isAsleep() || this.boss.isTucked()) {
            return false;
        }
        return running == null ? this.boss.onGround() : !(running instanceof JamAttack) && !(running instanceof WakeSequence);
    }

    private boolean reaches(Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from).multiply(1.0D, 0.0D, 1.0D);
        Vec3 toBoss = this.boss.position().subtract(from).multiply(1.0D, 0.0D, 1.0D);
        double along = path.lengthSqr() < 1.0E-6D ? 0.0D : Math.clamp(toBoss.dot(path) / path.lengthSqr(), 0.0D, 1.0D);
        double height = to.y - this.boss.getY();
        return path.scale(along).distanceTo(toBoss) < this.boss.getBbWidth() * 0.5D + REACH && height > -1.0D && height < REACH_UP;
    }

    private static final class Flier {
        private final BomberEntity bomber;
        private Vec3 at;
        private long knockedUntil;

        private Flier(BomberEntity bomber) {
            this.bomber = bomber;
            this.at = bomber.position();
        }
    }
}
