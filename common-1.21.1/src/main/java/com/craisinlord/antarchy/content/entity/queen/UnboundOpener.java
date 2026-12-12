package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

final class UnboundOpener extends QueenBodyAttack {
    private static final float AURA = 15.0F;
    private static final double CLOSES = 1.2D;

    UnboundOpener(QueenFight fight, @Nullable LivingEntity target) {
        super(fight, target);
    }

    @Override
    double warning() {
        return 0.0D;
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
        this.boss.stopPath();
        this.play(QueenTrack.BODY, QueenMove.ROAR, 0.0D);
        this.sound(AntarchySoundEvents.QUEEN_ROAR.get(), this.boss.position(), 5.0F, 1.1F);
        this.at(CLOSES, () -> {
            if (this.boss.broken(QueenHead.RIGHT)) {
                return;
            }
            QueenShellEntity aura = QueenShellEntity.spawn(this.fight.level(), QueenShellEntity.Kind.FAST, this.boss.position(), AURA, this.boss);
            aura.cling(this.boss, this.boss.getBbHeight() * 0.5D);
            this.fight.leave(aura, QueenHead.Law.TIME);
            this.sound(SoundEvents.BEACON_ACTIVATE, this.boss.position(), 3.0F, 1.4F);
        });
        this.until(QueenMove.ROAR.length());
    }
}
