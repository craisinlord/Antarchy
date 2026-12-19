package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import com.craisinlord.anthology.gravity.GravityDirection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class JerryGrip {
    private static final int BITE_EVERY = 20;
    private static final int JUMPS_IN = 40;
    private static final int JUMPS_NEEDED = 2;
    private static final int HITS_NEEDED = 2;
    private static final int HOLDS_A_MOB = 100;
    private static final double SLOWS = -0.1D;
    private static final double THROWN = 2.0D;
    private static final int THROWN_TICKS = 10;

    private final JerryEntity jerry;
    private LivingEntity host;
    private int slot;
    private int ticks;
    private int jumps;
    private int lastJump;
    private int jumpsEver;
    private int hits;
    private boolean wasOnGround;
    private Vec3 lastHostPosition = Vec3.ZERO;
    private float strength;

    public JerryGrip(JerryEntity jerry) {
        this.jerry = jerry;
    }

    public boolean grab(LivingEntity target) {
        JerryTurns turns = JerryTurns.against(target);
        int free = turns.freeSlot(target);
        if (free < 0) {
            return false;
        }
        this.host = target;
        this.slot = free;
        this.ticks = 0;
        this.jumps = 0;
        this.hits = 0;
        this.lastJump = 0;
        this.jumpsEver = jumpsEver(target);
        this.wasOnGround = target.onGround();
        this.lastHostPosition = target.position();
        this.strength = 1.0F;
        this.jerry.setHost(target, free);
        this.jerry.begin(JerryMove.NONE);
        turns.hold(free, this.jerry);
        turns.done(this.jerry);
        this.jerry.slow(target, free, SLOWS);
        this.jerry.playSound(SoundEvents.SLIME_ATTACK, 0.8F, 1.0F);
        this.jerry.setPos(anchor(this.jerry, target, free, 1.0F));
        return true;
    }

    public void tick() {
        if (this.host == null) {
            return;
        }
        if (!this.jerry.isAlive() || !this.host.isAlive() || this.host.isRemoved() || this.host.isSpectator()
                || this.host.level() != this.jerry.level() || this.jerry.isAdultStage()) {
            this.letGo();
            return;
        }
        this.jerry.setDeltaMovement(Vec3.ZERO);
        this.jerry.setPos(anchor(this.jerry, this.host, this.slot, 1.0F));
        if (this.ticks++ % BITE_EVERY == 0) {
            this.jerry.biteHeld(this.host);
        }
        this.countJumps();
        if (this.host instanceof Player player) {
            this.takeSwing(player);
        }
        if (this.host == null) {
            return;
        }
        if (this.jumps >= JUMPS_NEEDED && this.jerry.getStage() == JerryEntity.Stage.INFANT
                || !(this.host instanceof Player) && this.ticks >= HOLDS_A_MOB) {
            this.shakeOff();
        }
    }

    public void wasHit() {
        if (this.host != null && ++this.hits >= HITS_NEEDED) {
            this.shakeOff();
        }
    }

    public void letGo() {
        LivingEntity held = this.host;
        if (held == null) {
            return;
        }
        this.host = null;
        this.jerry.setHost(null, 0);
        this.jerry.slow(held, this.slot, 0.0D);
    }

    private void shakeOff() {
        LivingEntity held = this.host;
        this.letGo();
        Vec3 out = this.jerry.toLocal(this.jerry.position().subtract(held.position())).multiply(1.0D, 0.0D, 1.0D);
        out = out.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : out.normalize();
        if (!this.jerry.level().noCollision(this.jerry)) {
            this.jerry.setPos(held.position());
            out = out.reverse();
        }
        this.jerry.begin(JerryMove.TUMBLE);
        this.jerry.rest(30);
        JerryThrow.go(this.jerry, held.position().add(this.jerry.toWorld(out.scale(THROWN))), THROWN_TICKS);
        this.jerry.playSound(SoundEvents.SLIME_SQUISH, 0.8F, 1.2F);
    }

    private void countJumps() {
        boolean ground = this.host.onGround();
        GravityDirection gravity = GravityApi.getGravityDirection(this.host);
        int ever = jumpsEver(this.host);
        int made = ever - this.jumpsEver;
        this.jumpsEver = ever;
        if (made <= 0 && gravity != GravityDirection.DOWN && this.wasOnGround && !ground
                && GravityRotationUtil.vecWorldToPlayer(this.host.position().subtract(this.lastHostPosition), gravity).y > 0.02D) {
            made = 1;
        }
        if (made > 0) {
            this.jumps = this.ticks - this.lastJump > JUMPS_IN ? made : this.jumps + made;
            this.lastJump = this.ticks;
        }
        this.wasOnGround = ground;
        this.lastHostPosition = this.host.position();
    }

    private static int jumpsEver(LivingEntity host) {
        return host instanceof ServerPlayer player ? player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP)) : 0;
    }

    private void takeSwing(Player player) {
        if (this.jerry.justSwung(player) && JerryTurns.against(player).firstStuck(player) == this.jerry) {
            this.jerry.takeSwing(player, 0.2F + this.strength * this.strength * 0.8F);
        }
        this.strength = player.getAttackStrengthScale(0.5F);
    }

    public static Vec3 anchor(JerryEntity jerry, LivingEntity host, int slot, float partialTick) {
        double side = (host.getBbWidth() + jerry.getBbWidth()) * 0.5D - 0.12D;
        double up = Math.max(0.0D, host.getBbHeight() * 0.62D - jerry.getBbHeight() * 0.5D);
        double yaw = Math.toRadians(Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot));
        double right = slot == 0 ? side : slot == 1 ? -side : 0.0D;
        double ahead = slot == 2 ? -side : -0.08D;
        Vec3 offset = new Vec3(-Math.cos(yaw) * right - Math.sin(yaw) * ahead, up, -Math.sin(yaw) * right + Math.cos(yaw) * ahead);
        return host.getPosition(partialTick).add(GravityRotationUtil.vecPlayerToWorld(offset, GravityApi.getGravityDirection(host)));
    }
}
