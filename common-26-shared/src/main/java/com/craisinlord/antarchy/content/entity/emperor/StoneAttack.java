package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.ground.GroundMark;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class StoneAttack extends EmperorAttack {
    private static final int CRACKS_TO_BREAK = 3;
    private static final double PATIENCE_SECONDS = 9.0D;
    private static final int RING = 4;
    private static final double RING_RADIUS = 8.2D;
    private static final double BODY = 2.6D;
    private static final double BODY_WIDTH = 2.3D;
    private static final double LINE = 11.0D;
    private static final double WARN = 0.9D;
    private static final double TELL = 1.3D;
    private static final double PAUSE = 0.35D;
    private static final int FEWEST = 2;
    private static final float CRACK_SHARE = 0.06F;
    private static final int CRACK_GAP_TICKS = 12;
    private static final int CHIP_FEEDBACK_TICKS = 5;
    private static final double BURST = 2.2D;

    private final Map<ScorpionEntity, Vec3> posts = new HashMap<>();
    private final Vec3[] ring = new Vec3[RING];
    private int cracks;
    private float chipped;
    private long crackedAt;
    private long chippedAt;
    private int turn;
    private boolean over;

    StoneAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.STONE;
    }

    @Override
    boolean fits() {
        if (this.small.limit() < FEWEST) {
            return false;
        }
        int open = 0;
        Vec3 center = this.ground();
        for (int i = 0; i < 8; i++) {
            if (this.fight.run(center, i * Math.PI / 4.0D, RING_RADIUS) >= 5.5D) {
                open++;
            }
        }
        return open >= 5;
    }

    @Override
    protected void script() {
        this.until(600.0D);
        double facing = this.aim(this.ground());
        this.face(facing);
        for (int i = 0; i < RING; i++) {
            double angle = facing + Math.PI / 4.0D + i * Math.PI / 2.0D;
            this.ring[i] = this.fight.onFloor(EmperorFight.off(this.ground(), angle, this.fight.run(this.ground(), angle, RING_RADIUS)));
        }
        this.at(0.4D, () -> {
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 0.75F);
            this.boss.shake(0.3F, 16);
            this.boss.revealBossBar();
        });
        for (int i = 0; i < RING; i++) {
            int number = i;
            this.at(1.2D + i * 0.12D, () -> this.sendOut(number));
        }
        this.at(1.55D, () -> {
            this.hold();
            this.boss.showSkin(EmperorSkin.STONE);
            this.sound(BlockSounds.vanilla("block.deepslate.place"), 2.0F, 0.5F);
        });
        this.at(3.0D, this::warn);
        this.at(1.55D + PATIENCE_SECONDS * this.speed(), this::burst);
    }

    private void sendOut(int number) {
        List<ScorpionEntity> riders = this.small.available();
        riders.removeAll(this.posts.keySet());
        ScorpionEntity scorpion;
        if (!riders.isEmpty()) {
            scorpion = riders.getFirst();
            this.small.leap(scorpion, this.ring[number], this.tick(2.3D + number * 0.12D), 3.0D, false);
        } else if (this.posts.size() < FEWEST) {
            scorpion = this.small.emerge(this.ring[number]);
        } else {
            return;
        }
        if (scorpion != null) {
            this.small.reserve(scorpion);
            this.posts.put(scorpion, this.ring[number]);
        }
    }

    @Nullable
    private ScorpionEntity next() {
        this.posts.keySet().removeIf(scorpion -> !scorpion.isAlive() || scorpion.isRemoved());
        for (int i = 0; i < RING; i++) {
            Vec3 post = this.ring[(this.turn + i) % RING];
            for (Map.Entry<ScorpionEntity, Vec3> entry : this.posts.entrySet()) {
                if (entry.getValue() == post && this.small.ready(entry.getKey()) && !entry.getKey().scripted()) {
                    this.turn += i + 1;
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private void warn() {
        if (this.over) {
            return;
        }
        ScorpionEntity scorpion = this.next();
        LivingEntity target = this.fight.smallTarget();
        if (scorpion == null || target == null) {
            if (this.posts.size() < FEWEST) {
                int free = this.freePost();
                ScorpionEntity called = free < 0 ? null : this.small.emerge(this.ring[free]);
                if (called != null) {
                    this.small.reserve(called);
                    this.posts.put(called, this.ring[free]);
                }
            }
            this.after(0.8D, this::warn);
            return;
        }
        this.small.ready(scorpion, EmperorFight.angleTo(scorpion.position(), target.position()));
        this.after(WARN, () -> this.send(scorpion));
    }

    private int freePost() {
        for (int i = 0; i < RING; i++) {
            if (!this.posts.containsValue(this.ring[i])) {
                return i;
            }
        }
        return -1;
    }

    private void send(ScorpionEntity scorpion) {
        LivingEntity target = this.fight.smallTarget();
        if (this.over) {
            return;
        }
        if (target == null || !this.small.ready(scorpion)) {
            this.after(0.3D, this::warn);
            return;
        }
        double angle = EmperorFight.angleTo(scorpion.position(), target.position());
        double reach = this.reachesHim(scorpion.position(), angle);
        double strike = this.time() + TELL;
        Vec3 contact = EmperorFight.off(scorpion.position(), angle, Math.max(0.0D, reach)).add(0.0D, 1.4D, 0.0D);
        boolean sent = this.small.dart(scorpion, angle, reach < 0.0D ? LINE : reach, this.tick(strike), this.span(0.2D), true,
                reach < 0.0D ? null : () -> this.crack(contact));
        if (sent) {
            this.at(strike + 0.6D, () -> {
                if (this.small.ready(scorpion) && this.posts.containsKey(scorpion)) {
                    Vec3 post = this.posts.get(scorpion);
                    long ticks = Math.max(4L, Math.round(post.distanceTo(scorpion.position()) / 0.45D));
                    this.small.scuttle(scorpion, post, this.fight.now(), this.fight.now() + ticks);
                }
            });
        }
        this.at(strike + PAUSE, this::warn);
    }

    private double reachesHim(Vec3 from, double angle) {
        Vec3 to = this.boss.position().subtract(from);
        double along = to.x * Math.sin(angle) + to.z * Math.cos(angle);
        double across = Math.abs(to.x * Math.cos(angle) - to.z * Math.sin(angle));
        if (along <= 0.0D || across >= BODY_WIDTH) {
            return -1.0D;
        }
        double reach = along - Math.sqrt(BODY * BODY - across * across);
        return reach < 1.5D || reach > LINE ? -1.0D : reach;
    }

    boolean chip(LivingEntity attacker, float amount) {
        if (this.over || !this.boss.skin().stone() || amount <= 0.0F) {
            return false;
        }
        long now = this.fight.now();
        Vec3 at = EmperorFight.off(this.boss.position(), EmperorFight.angleTo(this.boss.position(), attacker.position()), BODY).add(0.0D, 1.4D, 0.0D);
        float needed = this.boss.getMaxHealth() * CRACK_SHARE;
        this.chipped = Math.min(needed, this.chipped + amount);
        if (this.chipped >= needed && now - this.crackedAt >= CRACK_GAP_TICKS) {
            this.crack(at);
        } else if (now - this.chippedAt >= CHIP_FEEDBACK_TICKS) {
            this.chippedAt = now;
            this.fight.effects().chips(at);
            this.sound(BlockSounds.vanilla("block.stone.hit"), 1.5F, 0.7F);
        }
        return true;
    }

    private void crack(Vec3 at) {
        if (this.over) {
            return;
        }
        this.chipped = 0.0F;
        this.crackedAt = this.fight.now();
        this.cracks++;
        this.boss.showSkin(this.boss.skin().cracked());
        this.show(EmperorAction.STONE_HIT);
        this.fight.effects().chips(at);
        this.boss.shake(0.45F, 7);
        this.sound(BlockSounds.vanilla("block.stone.break"), 2.5F, 0.6F + this.cracks * 0.15F);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_HURT.get(), 1.5F, 0.9F);
        if (this.cracks >= CRACKS_TO_BREAK) {
            this.over = true;
            this.after(0.3D, this::breakOpen);
        }
    }

    private void breakOpen() {
        this.boss.showSkin(EmperorSkin.NORMAL);
        this.show(EmperorAction.STONE_SHATTER);
        this.fight.effects().shatter(this.ground(), 1.3D);
        this.boss.shake(0.9F, 12);
        this.sound(BlockSounds.vanilla("block.deepslate.break"), 2.5F, 0.5F);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 1.3F);
        this.small.releaseAll();
        this.until(this.time() + EmperorAction.STONE_SHATTER.length());
    }

    private void burst() {
        if (this.over) {
            return;
        }
        this.over = true;
        this.show(EmperorAction.STONE_BURST);
        double start = this.time();
        double strike = start + BURST;
        Vec3 center = this.ground();
        double turn = this.boss.facingAngle() + Math.PI / 8.0D;
        for (int i = 0; i < 8; i++) {
            double angle = turn + i * Math.PI / 4.0D;
            double length = this.fight.run(center, angle, 12.0D);
            GroundMark mark = this.lane(center, angle, 0.8D, Math.max(2.0D, length), start, strike, 0.25D);
            this.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.SHARD, () -> this.fight.effects().shards(center, angle, length)));
        }
        for (int i = 0; i < 8; i++) {
            this.at(start + i * 0.27D, () -> {
                this.fight.effects().flakes(center);
                this.boss.shake(0.15F, 6);
                this.sound(BlockSounds.vanilla("block.gravel.break"), 1.6F, 0.6F);
            });
        }
        this.at(strike, () -> {
            this.boss.showSkin(EmperorSkin.NORMAL);
            this.fight.effects().shatter(center, 1.2D);
            this.boss.shake(0.9F, 12);
            this.sound(BlockSounds.vanilla("block.deepslate.break"), 3.0F, 0.4F);
        });
        this.until(start + EmperorAction.STONE_BURST.length());
    }

    @Override
    protected void stop() {
        this.boss.showSkin(EmperorSkin.NORMAL);
    }
}
