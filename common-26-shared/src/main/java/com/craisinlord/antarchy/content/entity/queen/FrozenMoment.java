package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.anthology.time.TimeDilationApi;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FrozenMoment extends QueenHeadAttack {
    private static final String RATE_KEY = "antarchy:queen_frozen_moment";
    private static final double CAST = QueenMove.WHIP;
    private static final double LENGTH = 4.6D;
    private static final double RADIUS = 40.0D;
    private static final double STOPPED_RATE = 0.02D;
    private static final double PLAYER_RATE = 0.5D;
    private static final double HANG = 7.0D;
    private static final double HANG_RISE = 2.0D;
    private static final double LANE = 22.0D;
    private static final double LANE_HALF = 1.0D;
    private static final double TELL = 1.4D;
    private static final double SPEED = 24.0D;
    private static final double BALL_RADIUS = 1.0D;
    private static final double[] SHOWN = {0.5D, 2.3D};
    private static final int KNOCKDOWN_HITS = 8;
    private static final int STORE_COOLDOWN_TICKS = 10;
    private static final float SIZE = 1.6F;

    private final List<Entity> stopped = new ArrayList<>();
    private final List<QueenFireballEntity> hanging = new ArrayList<>();
    private final Map<Object, StoredHit> recent = new HashMap<>();
    @Nullable
    private DamageSource lastHit;
    private float stored;
    private int hits;
    private boolean storing;

    FrozenMoment(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return CAST + SHOWN[0];
    }

    @Override
    boolean interruptible() {
        return false;
    }

    boolean storing() {
        return this.storing;
    }

    void store(DamageSource source, float amount) {
        long now = this.fight.now();
        Object attacker = attacker(source);
        StoredHit last = this.recent.get(attacker);
        if (last != null && now - last.tick() < STORE_COOLDOWN_TICKS) {
            if (amount > last.amount()) {
                this.lastHit = source;
                this.stored += amount - last.amount();
                this.recent.put(attacker, new StoredHit(last.tick(), amount));
            }
            return;
        }
        this.recent.put(attacker, new StoredHit(now, amount));
        this.lastHit = source;
        this.stored += amount;
        this.hits++;
        Vec3 at = this.boss.position().add(0.0D, this.boss.getBbHeight() * 0.5D * this.fight.up(), 0.0D);
        this.fight.effects().puff(ParticleTypes.ENCHANTED_HIT, at, 10, 3.0D, 0.2D);
        this.sound(BlockSounds.vanilla("block.amethyst_block.hit"), at, 2.0F, 0.6F + this.hits * 0.08F);
    }

    private static Object attacker(DamageSource source) {
        if (source.getEntity() != null) {
            return source.getEntity();
        }
        if (source.getDirectEntity() != null) {
            return source.getDirectEntity();
        }
        return source.type();
    }

    @Override
    protected void script() {
        this.move(QueenMove.TIME_STOP, CAST - QueenMove.HALT);
        this.at(CAST, this::stopTime);
        Vec3 aim = this.aim();
        double base = this.fight.random().nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < 4; i++) {
            Vec3 hang = this.ground(aim.add(QueenFight.heading(base + i * Math.PI * 0.5D).scale(HANG))).add(0.0D, HANG_RISE * this.up(), 0.0D);
            this.at(CAST, () -> this.hang(hang));
        }
        for (int pair = 0; pair < SHOWN.length; pair++) {
            int first = pair;
            this.at(CAST + SHOWN[pair], () -> this.aimPair(first, CAST + SHOWN[first]));
        }
        this.at(CAST + LENGTH, this::startTime);
        this.until(CAST + LENGTH + 0.1D);
    }

    private void stopTime() {
        this.storing = true;
        this.fight.freeze(this);
        Vec3 center = this.boss.position();
        this.prop(QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.STOP, center, (float) RADIUS, this.boss));
        this.roar(center, 4.0F, 0.6F);
        this.sound(SoundEvents.BELL_RESONATE, center, 3.0F, 0.5F);
        AABB reach = new AABB(center, center).inflate(RADIUS);
        for (Entity entity : this.fight.level().getEntities(this.boss, reach, entity -> entity.distanceTo(this.boss) < RADIUS)) {
            if (entity instanceof QueenEntity || entity instanceof QueenShellEntity || entity instanceof QueenTearEntity
                    || entity instanceof QueenBeamEntity || entity instanceof QueenFireballEntity
                    || this.fight.cage() != null && this.fight.upAt(entity.position()) != this.up()) {
                continue;
            }
            TimeDilationApi.setPersonalRate(entity, RATE_KEY, entity instanceof Player ? PLAYER_RATE : STOPPED_RATE);
            this.stopped.add(entity);
        }
    }

    private void hang(Vec3 at) {
        long now = this.fight.now();
        QueenFireballEntity ball = this.prop(QueenFireballEntity.launch(this.fight.level(), this.boss,
                this.fight.route(now, this.mouth(this.head), 8, at, MotionPath.Ease.OUT).to(this.span(LENGTH), at, MotionPath.Ease.LINEAR).build(), SIZE));
        ball.setDeflectable(false);
        this.hanging.add(ball);
    }

    private void aimPair(int pair, double show) {
        LivingEntity victim = this.target;
        if (victim == null || this.hanging.size() < 4) {
            return;
        }
        Vec3 aim = this.ground(victim.position());
        List<QueenFireballEntity> balls = List.of(this.hanging.get(pair), this.hanging.get(pair + 2));
        List<GroundMark> lanes = new ArrayList<>();
        for (QueenFireballEntity ball : balls) {
            Vec3 from = ball.center();
            Vec3 end = from.add(QueenFight.flat(from, aim).scale(LANE));
            lanes.add(this.front(from, end, LANE_HALF, show, show + TELL, LANE / SPEED));
        }
        if (!this.fight.staysFair(lanes, this.up())) {
            return;
        }
        for (int i = 0; i < balls.size(); i++) {
            QueenFireballEntity hung = balls.get(i);
            GroundMark lane = lanes.get(i);
            Vec3 from = hung.center();
            Vec3 end = from.add(QueenFight.flat(from, aim).scale(LANE));
            long fly = this.tick(show + TELL);
            hung.flicker(this.fight.now(), fly);
            QueenFireballEntity ball = this.prop(QueenFireballEntity.launch(this.fight.level(), this.boss,
                    MotionPath.from(this.fight.now(), from).to(fly - this.fight.now(), from, MotionPath.Ease.LINEAR)
                            .to(fly - this.fight.now() + this.span(LANE / SPEED), end, MotionPath.Ease.LINEAR).build(), SIZE));
            ball.setDeflectable(false);
            ball.flicker(this.fight.now(), fly);
            this.release(hung);
            hung.discard();
            this.at(show + TELL, () -> this.sound(BlockSounds.vanilla("entity.blaze.shoot"), from, 1.5F, 0.7F));
            this.strike(lane, QueenHit.FROZEN, null).rolling(ball::center, BALL_RADIUS);
        }
    }

    private void startTime() {
        this.restoreTime();
        this.sound(SoundEvents.BELL_BLOCK, this.boss.position(), 3.0F, 0.7F);
        if (this.stored > 0.0F && this.lastHit != null) {
            this.boss.hurt(this.lastHit, this.stored);
        }
        if (this.hits >= KNOCKDOWN_HITS && this.fight.chooser().mayKnockDown() && this.boss.isAlive()) {
            this.drop();
            this.fight.chooser().knockDown();
        }
    }

    void thaw() {
        if (this.storing) {
            this.restoreTime();
        }
    }

    private void restoreTime() {
        this.storing = false;
        this.recent.clear();
        this.fight.freeze(null);
        for (Entity entity : this.stopped) {
            TimeDilationApi.clearPersonalRate(entity, RATE_KEY);
        }
        this.stopped.clear();
    }

    @Override
    protected void stop() {
        super.stop();
        if (this.storing) {
            this.restoreTime();
        }
    }

    private record StoredHit(long tick, float amount) {
    }
}
