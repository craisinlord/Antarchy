package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.menu.RoyalJudgmentMenu;
import com.craisinlord.antarchy.content.menu.RoyalJudgmentState;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingPunishments {
    private final KingEntity king;
    @Nullable
    ServerPlayer exileTarget;
    int exileTicks;
    private boolean exileWingAnimationPending;
    @Nullable
    private ServerPlayer titheTarget;
    private int titheTicks;
    @Nullable
    private ServerPlayer targetShotPlayer;
    @Nullable
    private ServerPlayer targetShotVictim;
    private int targetShotTicks;
    @Nullable
    private ServerPlayer sealedTarget;
    private int sealedTicks;

    KingPunishments(KingEntity king) {
        this.king = king;
    }

    void tickRoyalPunishment() {
        if (this.exileTarget == null && this.titheTarget == null && this.targetShotPlayer == null && this.sealedTarget == null) {
            return;
        }
        if (this.exileTarget != null) {
            this.tickRoyalExile();
        }
        if (this.titheTarget != null) {
            this.tickRoyalTithe();
        }
        if (this.targetShotPlayer != null) {
            this.tickRoyalTargetShot();
        }
        if (this.sealedTarget != null) {
            this.tickRoyalSeal();
        }
    }

    private void tickRoyalExile() {
        if (this.exileTicks-- <= 0 || !this.exileTarget.isAlive() || this.exileTarget.level() != this.king.level()
                || this.king.isDeadOrDying()) {
            this.clearExile();
            return;
        }
        this.exileTarget.lookAt(EntityAnchorArgument.Anchor.EYES, this.king.getEyePosition());
        this.exileTarget.setPose(Pose.CROUCHING);
        this.exileTarget.setShiftKeyDown(true);
        if (this.exileTicks == 1) {
            Vec3 away = this.exileTarget.position().subtract(this.king.position()).multiply(1.0D, 0.0D, 1.0D);
            if (away.lengthSqr() < 1.0E-4D) {
                away = this.king.getLookAngle().multiply(-1.0D, 0.0D, -1.0D);
            }
            away = away.normalize();
            this.exileTarget.setDeltaMovement(away.x * 2.6D, 1.35D, away.z * 2.6D);
            this.exileTarget.hasImpulse = true;
            this.king.playRoyalSound(AntarchySoundEvents.KING_WING_FLAP.get(), 0.82F);
            if (this.king.level() instanceof ServerLevel level) {
                this.king.bodyAttacks.spawnKingWingPressure(level, away);
            }
            this.exileWingAnimationPending = true;
        }
    }

    void tickPendingExileAnimation() {
        if (!this.exileWingAnimationPending
                || !this.king.attackScheduler.ready("exile_wing_animation", RoyalAttackLane.BODY)) {
            return;
        }
        if (this.king.beginRoyalAttack("exile_wing_animation", RoyalAttackLane.BODY, 1, 0, 1,
                this.king.animationRecovery(55, 0, 1, 0), new RoyalAttackScheduler.Action() {
                    @Override
                    public void onStart() {
                        KingPunishments.this.exileWingAnimationPending = false;
                        KingPunishments.this.king.triggerAnim("wing_action", "wing_gust");
                    }
                })) {
            this.exileWingAnimationPending = false;
        }
    }

    private void tickRoyalTithe() {
        if (!this.titheTarget.isAlive() || this.titheTarget.level() != this.king.level()
                || this.king.isDeadOrDying() || !(this.titheTarget.containerMenu instanceof RoyalJudgmentMenu)) {
            this.clearTithe();
            return;
        }
        if (--this.titheTicks <= 0) {
            for (int slot = 0; slot < this.titheTarget.getInventory().getContainerSize(); slot++) {
                ItemStack stack = this.titheTarget.getInventory().getItem(slot);
                if (stack.isEmpty() || !isRoyalTitheItem(stack)) {
                    continue;
                }
                ItemStack thrown = stack.split(1);
                this.titheTarget.getInventory().setChanged();
                this.titheTarget.drop(thrown, true);
                this.clearTithe();
                return;
            }
            this.clearTithe();
        }
    }

    private void tickRoyalTargetShot() {
        if (!this.targetShotPlayer.isAlive() || this.targetShotVictim == null || !this.targetShotVictim.isAlive()
                || this.targetShotPlayer.level() != this.king.level() || this.king.isDeadOrDying()
                || !(this.targetShotPlayer.containerMenu instanceof RoyalJudgmentMenu)) {
            this.clearTargetShot();
            return;
        }
        this.targetShotPlayer.lookAt(EntityAnchorArgument.Anchor.EYES, this.targetShotVictim.getEyePosition());
        if (--this.targetShotTicks <= 0) {
            ItemStack ranged = KingEntity.findRoyalRangedItem(this.targetShotPlayer);
            if (!ranged.isEmpty()) {
                Arrow arrow = new Arrow((ServerLevel) this.king.level(), this.targetShotPlayer.getX(), this.targetShotPlayer.getEyeY() - 0.1D, this.targetShotPlayer.getZ());
                arrow.setOwner(this.targetShotPlayer);
                arrow.setPos(this.targetShotPlayer.getX(), this.targetShotPlayer.getEyeY() - 0.1D, this.targetShotPlayer.getZ());
                Vec3 direction = this.targetShotVictim.getEyePosition().subtract(arrow.position()).normalize();
                arrow.setDeltaMovement(direction.scale(3.0D));
                arrow.setBaseDamage(2.0D * this.king.glimmerEchoDamageMultiplier());
                ((ServerLevel) this.king.level()).addFreshEntity(arrow);
                this.targetShotPlayer.displayClientMessage(Component.literal("The King takes your shot."), true);
            }
            this.clearTargetShot();
        }
    }

    private void tickRoyalSeal() {
        if (!this.sealedTarget.isAlive() || this.sealedTarget.level() != this.king.level() || this.king.isDeadOrDying()
                || !(this.sealedTarget.containerMenu instanceof RoyalJudgmentMenu) || --this.sealedTicks <= 0) {
            this.clearSeal();
        }
    }

    void clearExile() {
        if (this.exileTarget != null && this.exileTarget.isAlive()) {
            this.exileTarget.setShiftKeyDown(false);
            this.exileTarget.setPose(Pose.STANDING);
        }
        this.exileTarget = null;
        this.exileTicks = 0;
        this.exileWingAnimationPending = false;
    }

    void clearTithe() {
        if (this.titheTarget != null && this.titheTarget.containerMenu instanceof RoyalJudgmentMenu) {
            this.titheTarget.closeContainer();
        }
        this.titheTarget = null;
        this.titheTicks = 0;
    }

    void clearTargetShot() {
        if (this.targetShotPlayer != null && this.targetShotPlayer.containerMenu instanceof RoyalJudgmentMenu) {
            this.targetShotPlayer.closeContainer();
        }
        this.targetShotPlayer = null;
        this.targetShotVictim = null;
        this.targetShotTicks = 0;
    }

    void clearSeal() {
        if (this.sealedTarget != null) {
            RoyalJudgmentState.clear(this.sealedTarget.getUUID());
            if (this.sealedTarget.containerMenu instanceof RoyalJudgmentMenu) {
                this.sealedTarget.closeContainer();
            }
        }
        this.sealedTarget = null;
        this.sealedTicks = 0;
    }

    void startTithe(ServerPlayer target) {
        this.clearTithe();
        this.titheTarget = target;
        this.titheTicks = 20;
        target.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("menu.antarchy.royal_judgment");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory,
                                                     Player player) {
                return new RoyalJudgmentMenu(containerId, inventory);
            }
        });
    }

    void startTargetShot(ServerPlayer target, ServerPlayer victim) {
        this.clearTargetShot();
        this.targetShotPlayer = target;
        this.targetShotVictim = victim;
        this.targetShotTicks = 20;
        target.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("menu.antarchy.royal_judgment");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory,
                                                     Player player) {
                return new RoyalJudgmentMenu(containerId, inventory);
            }
        });
    }

    void startSeal(ServerPlayer target) {
        this.clearSeal();
        Set<Integer> slots = new HashSet<>();
        for (int slot = 9; slot < 18; slot++) slots.add(slot);
        RoyalJudgmentState.seal(target.getUUID(), slots);
        this.sealedTarget = target;
        this.sealedTicks = 100;
        target.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("menu.antarchy.royal_judgment");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory,
                                                     Player player) {
                return new RoyalJudgmentMenu(containerId, inventory);
            }
        });
    }

    private static boolean isRoyalTitheItem(ItemStack stack) {
        return stack.is(Items.ARROW)
                || stack.is(Items.BREAD)
                || stack.is(Items.COBBLESTONE)
                || stack.is(Items.POTION);
    }
}
