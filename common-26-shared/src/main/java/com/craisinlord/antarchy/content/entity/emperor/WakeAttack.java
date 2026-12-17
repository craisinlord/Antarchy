package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.util.BlockSounds;

final class WakeAttack extends EmperorAttack {
    WakeAttack(EmperorFight fight) {
        super(fight);
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected EmperorAction action() {
        return EmperorAction.WAKE;
    }

    @Override
    protected void script() {
        this.boss.showSkin(EmperorSkin.STONE);
        this.face(this.aim(this.ground()));
        for (int i = 0; i < 5; i++) {
            this.at(1.2D + i * 0.23D, () -> {
                this.fight.effects().flakes(this.ground());
                this.sound(BlockSounds.vanilla("block.gravel.break"), 1.2F, 0.7F);
            });
        }
        this.at(2.35D, () -> {
            this.boss.showSkin(EmperorSkin.NORMAL);
            this.fight.effects().shatter(this.ground(), 0.7D);
            this.boss.shake(0.4F, 8);
            this.sound(BlockSounds.vanilla("block.deepslate.break"), 2.0F, 0.6F);
        });
        this.at(2.5D, this.small::wakeAll);
        this.at(3.5D, () -> {
            this.face(this.aim(this.ground()));
            this.boss.revealBossBar();
            this.boss.shake(0.35F, 22);
            this.sound(AntarchySoundEvents.EMPEROR_SCORPION_ROAR.get(), 2.0F, 0.8F);
        });
        this.stab(8.0D, 1.2D, STAB_HALF, 7.6D, 0.8D);
    }

    @Override
    protected void stop() {
        this.boss.showSkin(EmperorSkin.NORMAL);
        this.boss.revealBossBar();
        this.small.wakeAll();
    }
}
