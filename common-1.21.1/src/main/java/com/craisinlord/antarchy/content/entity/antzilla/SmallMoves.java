package com.craisinlord.antarchy.content.entity.antzilla;

final class SmallMoves {
    private SmallMoves() {
    }

    static final class Turn extends AntzillaAttack {
        private final double angle;
        private final boolean left;

        Turn(AntzillaFight fight, double angle, boolean left) {
            super(fight);
            this.angle = angle;
            this.left = left;
        }

        @Override
        protected AntzillaAction action() {
            return this.left ? AntzillaAction.TURN_LEFT : AntzillaAction.TURN_RIGHT;
        }

        @Override
        protected void script() {
            this.face(this.angle);
            this.sound(AntzillaSounds.CREAK, 1.5F, 0.6F);
        }
    }

    static final class Flinch extends AntzillaAttack {
        Flinch(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.FLINCH;
        }

        @Override
        protected void script() {
            this.hold();
            this.sound(AntzillaSounds.HURT, 3.0F, 0.6F);
        }
    }

    static final class Roar extends AntzillaAttack {
        Roar(AntzillaFight fight) {
            super(fight);
        }

        @Override
        protected AntzillaAction action() {
            return AntzillaAction.ROAR;
        }

        @Override
        protected void script() {
            this.track();
            this.at(0.4D, () -> {
                this.sound(AntzillaSounds.ROAR, 4.0F, 0.6F);
                this.boss.shake(0.3F, 24);
            });
        }
    }
}
