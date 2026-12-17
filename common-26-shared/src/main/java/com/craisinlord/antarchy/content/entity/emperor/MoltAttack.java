package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.ScorpionEntity;
import net.minecraft.world.phys.Vec3;

final class MoltAttack extends EmperorAttack {
    private static final double SPLIT = 4.6D;
    private static final double CLIMB_AHEAD = 5.4D;

    MoltAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.MOLT;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.face(this.roomiest());
        this.at(0.5D, () -> {
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 0.7F);
            this.boss.shake(0.3F, 20);
        });
        this.at(1.0D, () -> {
            for (ScorpionEntity scorpion : this.small.all()) {
                this.small.sendHome(scorpion);
            }
        });
        this.at(1.75D, () -> {
            this.hold();
            this.boss.showSkin(EmperorSkin.STONE);
            this.sound(BlockSounds.vanilla("block.deepslate.place"), 2.0F, 0.5F);
        });
        for (int i = 0; i < 8; i++) {
            this.at(2.6D + i * 0.25D, () -> {
                this.fight.effects().flakes(this.ground());
                this.boss.shake(0.15F, 6);
                this.sound(BlockSounds.vanilla("block.gravel.break"), 1.2F, 0.6F);
            });
        }
        this.at(3.0D, () -> this.crack(EmperorSkin.CRACKED_1, 0.7F));
        this.at(3.8D, () -> this.crack(EmperorSkin.CRACKED_2, 0.85F));
        this.at(SPLIT, this::split);
        this.at(8.2D, () -> {
            this.face(this.aim(this.ground()));
            this.boss.shake(0.35F, 22);
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 1.35F);
        });
    }

    private double roomiest() {
        Vec3 from = this.ground();
        double toward = this.aim(from);
        double best = toward;
        double most = 0.0D;
        for (int i = 0; i < 8; i++) {
            double angle = toward + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 4.0D;
            double room = this.fight.floor().reach(from, angle, CLIMB_AHEAD);
            if (room > most + 0.5D) {
                most = room;
                best = angle;
            }
        }
        return best;
    }

    private void crack(EmperorSkin skin, float pitch) {
        this.boss.showSkin(skin);
        this.fight.effects().chips(this.ground().add(0.0D, 2.0D, 0.0D));
        this.sound(BlockSounds.vanilla("block.deepslate.break"), 2.0F, pitch);
    }

    private void split() {
        Vec3 at = this.ground();
        this.boss.becomeMolted();
        EmptyShellEntity shell = this.fight.upsideDown() ? null : EmptyShellEntity.leaveBehind(this.fight.level(), this.boss, at);
        if (shell != null) {
            this.boss.setShell(shell);
        }
        this.fight.effects().shatter(at, 0.8D);
        this.boss.shake(0.7F, 10);
        this.sound(BlockSounds.vanilla("block.deepslate.break"), 2.5F, 0.5F);
        this.sound(AntarchySoundEvents.EMPEROR_SCORPION_HURT.get(), 1.5F, 0.7F);
        if (this.fight.upsideDown()) {
            return;
        }
        Vec3 out = this.fight.onFloor(EmperorFight.off(at, this.boss.facingAngle(),
                this.fight.floor().reach(at, this.boss.facingAngle(), CLIMB_AHEAD)));
        this.glide(4.8D, 7.0D, out, MotionPath.Ease.SMOOTH);
    }

    @Override
    protected void stop() {
        if (this.boss.skin().stone()) {
            this.boss.showSkin(EmperorSkin.NORMAL);
        }
    }
}
