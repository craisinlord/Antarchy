package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class Grounded extends QueenHeadAttack {
    private static final double PULL_DOWN = 0.55D;
    private static final double BURST_AFTER = 1.6D;
    private static final double TURN_AFTER = 2.6D;
    private static final double RADIUS = 3.0D;
    private static final float GRIP = 1.4F;

    @Nullable
    private QueenShellEntity grip;
    private Vec3 grabbed = Vec3.ZERO;
    private Vec3 landing = Vec3.ZERO;
    private long grabAt;
    private long landAt;

    Grounded(QueenFight fight, LivingEntity target, @Nullable QueenHead head) {
        super(fight, target, head);
    }

    @Override
    double warning() {
        return QueenMove.WHIP;
    }

    @Override
    protected void script() {
        this.shoot(0.0D);
        double grab = QueenMove.WHIP;
        double land = grab + PULL_DOWN;
        double burst = land + BURST_AFTER;
        this.at(grab, () -> {
            if (!this.targetHere()) {
                this.drop();
                return;
            }
            LivingEntity flier = this.target;
            this.grabbed = flier.position();
            this.landing = this.ground(flier.position());
            this.grabAt = this.fight.now();
            this.landAt = this.tick(land);
            QueenShellEntity grip = this.prop(QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.GRIP, flier.position(), GRIP, this.boss));
            grip.cling(flier, flier.getBbHeight() * 0.5D);
            this.grip = grip;
            GroundMark mark = this.circle(this.landing, RADIUS, grab, burst, 0.1D);
            this.strike(mark, QueenHit.GROUNDED, () -> {
                this.fight.effects().burst(this.landing, RADIUS);
                this.sound(SoundEvents.GENERIC_EXPLODE.value(), this.landing, 2.5F, 0.8F);
            });
            this.sound(BlockSounds.vanilla("block.chain.place"), flier.position(), 2.0F, 0.5F);
        });
        this.at(land, () -> {
            if (this.grip != null) {
                this.grip.pop();
            }
            this.fight.effects().crash(this.landing, 1.5D);
            this.fight.turnUnder(this.landing, this.tick(land + TURN_AFTER));
        });
        this.until(burst + 0.2D);
    }

    @Override
    protected void everyTick(long now) {
        LivingEntity flier = this.target;
        if (this.grip == null || !this.targetHere() || now < this.grabAt || now > this.landAt
                || flier.isPassenger() || this.fight.upOf(flier) != this.up()) {
            return;
        }
        double part = (double) (now - this.grabAt) / Math.max(1L, this.landAt - this.grabAt);
        Vec3 at = this.grabbed.lerp(this.landing, part * part);
        if (flier instanceof Player player) {
            player.stopFallFlying();
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
        flier.teleportTo(at.x, at.y, at.z);
        flier.setDeltaMovement(Vec3.ZERO);
        flier.resetFallDistance();
    }
}
