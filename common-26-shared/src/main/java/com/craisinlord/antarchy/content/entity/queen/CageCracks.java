package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.antarchy.content.worldgen.thoraxis.QueenCagePlates;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class CageCracks extends QueenPlateAttack {
    private static final double HITS = 3.4D;
    private static final double LANDS = 5.4D;
    private static final double SLOWS = 6.2D;
    private static final double ENDS = 7.6D;
    private static final double REACH = 26.0D;
    private static final double DEPTH = 15.0D;
    private static final int SLOW_TICKS = 160;

    CageCracks(QueenFight fight, @Nullable LivingEntity target) {
        super(fight, target);
    }

    @Override
    protected double pace() {
        return 1.0D;
    }

    @Override
    boolean fits() {
        return true;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    boolean dangerous() {
        return false;
    }

    @Override
    protected void script() {
        Vec3 start = this.boss.position();
        Vec3 middle = new Vec3(this.cage.centerX(), 0.0D, this.cage.centerZ());
        Vec3 out = this.fight.forward();
        Vec3 wall = this.under(middle.add(out.scale(REACH)), DEPTH);
        this.play(QueenTrack.BODY, QueenMove.ROAR, 0.0D);
        this.roar(start, 5.0F, 1.1F);
        this.at(1.2D, () -> {
            this.boss.setFlying(true);
            this.glide(1.2D, 2.8D, this.under(middle.subtract(out.scale(8.0D)), DEPTH), MotionPath.Ease.SMOOTH);
        });
        this.at(2.8D, () -> {
            this.lookAlong(out);
            this.glide(2.8D, HITS, wall, MotionPath.Ease.IN);
        });
        this.at(HITS, () -> {
            Vec3 hit = wall.add(out.scale(18.0D));
            this.fight.effects().shake(1.4F, 24);
            this.fight.effects().puff(ParticleTypes.END_ROD, hit, 60, 5.0D, 0.25D);
            this.sound(BlockSounds.vanilla("block.glass.break"), hit, 5.0F, 0.5F);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), hit, 4.0F, 0.6F);
            this.glide(HITS, LANDS, this.fight.ground(middle.add(out.scale(8.0D))), MotionPath.Ease.SMOOTH);
        });
        this.touchDown(LANDS);
        this.at(LANDS, () -> {
            this.fight.effects().crash(this.boss.position(), 8.0D);
        });
        this.at(SLOWS, () -> {
            if (this.boss.broken(QueenHead.RIGHT)) {
                return;
            }
            for (LivingEntity foe : this.fight.foes()) {
                int plate = this.fight.plateUnder(foe);
                if (this.plates.free(plate) && !this.plates.has(plate, QueenCagePlates.Rune.SLOW)) {
                    this.plates.show(plate, QueenCagePlates.Rune.SLOW, this.fight.now(), this.fight.now() + SLOW_TICKS);
                    this.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, this.plates.middle(plate), 3.0F, 0.5F);
                }
            }
        });
        this.until(ENDS);
    }
}
