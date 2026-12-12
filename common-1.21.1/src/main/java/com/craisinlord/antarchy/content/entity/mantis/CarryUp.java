package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CarryUp extends AlphaAttack {
    private static final double LIFT = 7.6D;
    private static final double BODY_HEIGHT = 6.8D;
    private static final double THROW_AHEAD = 8.4D;
    private static final double THROW_RADIUS = 2.6D;
    private static final int GOOD_HITS = 3;
    private static final int RISE_FROM = 4;
    private static final int RISE_TICKS = 24;
    private static final int THROW = 66;
    private static final int THROW_LEAD = 10;
    private static final int FALL_TICKS = 4;
    private static final int TELL = 26;
    private static final int SET_DOWN_TICKS = 14;
    private static final int DESCENT_TICKS = 22;

    private final LivingEntity prey;
    private final Vec3 ground;
    @Nullable
    private AlphaStrike landing;
    private Vec3 land;
    private int hits;
    private boolean over;

    CarryUp(AlphaFight fight, LivingEntity prey) {
        super(fight);
        this.prey = prey;
        this.ground = this.boss.position();
        this.land = this.ground;
    }

    @Override
    boolean prepare() {
        this.act(0, MantisAction.CARRY_UP);
        this.at(0, () -> this.fight.face(this.fight.facing(), 1.0F));
        this.at(RISE_FROM, this::rise);
        this.at(2, () -> {
            if (this.prey instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.antarchy.alpha_mantis_caught"), true);
            }
        });
        this.at(6, this.boss::showFace);
        this.each(RISE_FROM, RISE_FROM + RISE_TICKS, tick -> {
            if (tick % 3 == 0) {
                this.fight.effects().wash(this.ground);
            }
        });
        this.each(0, THROW, tick -> {
            if (tick % 14 == 0) {
                this.boss.sound(AntarchySoundEvents.MANTIS_FLY_LOOP.get(), 1.6F, 0.8F);
            }
        });
        this.at(30, () -> {
            this.boss.sound(AntarchySoundEvents.MANTIS_AMBIENT.get(), 2.6F, 0.6F);
            this.fight.shake(this.boss.position(), 0.5F, 18);
        });
        this.each(1, THROW + FALL_TICKS, tick -> {
            if (!this.over && (!this.boss.isHolding(this.prey) || this.untouchable())) {
                this.settle();
            }
        });
        this.at(THROW + FALL_TICKS - TELL, this::markLanding);
        this.at(THROW - THROW_LEAD, () -> {
            if (!this.over) {
                this.boss.startAction(MantisAction.THROW_DOWN, this.time(this.tick()));
            }
        });
        this.at(THROW, this::throwDown);
        return true;
    }

    private void rise() {
        if (this.over) {
            return;
        }
        double lift = Mth.clamp(this.fight.headroom(this.ground, LIFT + BODY_HEIGHT) - BODY_HEIGHT, 0.0D, LIFT);
        this.fight.glide(MotionPath.from(this.fight.now(), this.ground).to(RISE_TICKS, this.ground.add(0.0D, lift, 0.0D), MotionPath.Ease.SMOOTH).build());
    }

    private void markLanding() {
        if (this.over) {
            return;
        }
        Vec3 there = this.fight.stepToward(this.ground, this.fight.facing(), THROW_AHEAD);
        this.land = this.fight.floor().onGround(there.x, there.z);
        this.landing = this.fight.circle(this.land, THROW_RADIUS, this.fight.now(), this.fight.now() + TELL, this.fight.damage(0.8D), 0.8D);
    }

    private void throwDown() {
        if (this.over) {
            return;
        }
        this.boss.moveHeld(this.land, FALL_TICKS, true);
        this.boss.sound(AntarchySoundEvents.MANTIS_ATTACK.get(), 2.0F, 0.6F);
        this.at(THROW + FALL_TICKS, () -> {
            if (this.over) {
                return;
            }
            this.over = true;
            this.prey.setPos(this.land);
            this.boss.letGo();
            this.prey.teleportTo(this.land.x, this.land.y, this.land.z);
            this.fight.effects().boom(this.land, 2.4D);
            this.fight.shake(this.land, 1.0F, 14);
            this.prey.hurt(this.boss.damageSources().mobAttack(this.boss), this.fight.damage(1.0D));
            this.comeDown(THROW + FALL_TICKS + 6);
        });
    }

    @Override
    void hurtWhile(float amount, boolean good) {
        if (!good || this.over || this.tick() >= THROW - 1 || this.tick() < RISE_FROM) {
            return;
        }
        this.hits++;
        this.fight.effects().crit(this.boss.facePoint());
        this.boss.sound(AntarchySoundEvents.MANTIS_HURT.get(), 1.6F, 0.8F + this.hits * 0.15F);
        if (this.hits >= GOOD_HITS) {
            this.setFree();
        }
    }

    private void setFree() {
        this.over = true;
        this.dropLanding();
        Vec3 below = this.fight.floor().nearestOpen(this.prey.getX(), this.prey.getZ());
        this.boss.moveHeld(below == null ? this.ground : below, SET_DOWN_TICKS, false);
        int now = this.tick();
        this.at(now + SET_DOWN_TICKS, this.boss::letGo);
        this.boss.sound(SoundEvents.SHIELD_BREAK, 1.2F, 0.7F);
        this.comeDown(now + 1);
    }

    private boolean untouchable() {
        return this.prey instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private void settle() {
        this.over = true;
        this.dropLanding();
        this.boss.letGo();
        this.comeDown(this.tick() + 1);
    }

    private void dropLanding() {
        if (this.landing != null) {
            this.fight.end(this.landing);
        }
    }

    private void comeDown(int from) {
        this.at(from, this.boss::hideParts);
        this.act(from, MantisAction.LET_GO, 2);
        this.at(from + 4, () -> this.fight.glide(MotionPath.from(this.fight.now(), this.boss.position())
                .to(DESCENT_TICKS, this.ground, MotionPath.Ease.SMOOTH).build()));
        this.at(from + 4 + DESCENT_TICKS, this.boss::stay);
        this.endAt(from + 36);
    }
}
