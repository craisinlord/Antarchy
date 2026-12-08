package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.KingEntity.Behavior;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackLane;
import com.craisinlord.antarchy.content.entity.royal.attack.RoyalAttackScheduler;
import com.craisinlord.antarchy.content.entity.royal.beam.RoyalBeamElement;
import com.craisinlord.antarchy.content.entity.royal.decree.CloseQuartersDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.ComeNoCloserDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.NoRespiteDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.RoyalDecree;
import com.craisinlord.antarchy.content.entity.royal.decree.ShowNoMercyDecree;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.network.AntarchyNetwork;
import com.craisinlord.antarchy.content.network.KingJudgmentFlashPayload;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityRotationUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KingDecrees {
    private static final int DECREE_SUPPRESSED_ATTACK_DELAY_TICKS = 100;
    private static final String[] DECREE_SUPPRESSIBLE_ATTACKS = {"stomp", "wing_gust", "ice_spikes", "staggered_volley"};
    private static final double KING_MOVEMENT_GRACE_RANGE = 24.0D;
    private static final double KING_MOVEMENT_GRACE_SPEED = 0.02D;
    private static final int DECREE_DISPLACEMENT_GRACE_TICKS = 40;
    private static final int DECREE_TITLE_HOLD_TICKS = 60;
    private static final int DECREE_PROCLAMATION_RECOVERY_TICKS = 40;
    private static final int CLOSE_QUARTERS_FORCED_SPACING = 2;
    private static final int DECREE_STRIKE_GRACE_TICKS = 40;
    private static final int DECREE_RESPONSE_GRACE_TICKS = 30;
    private static final int DECREE_ANNOUNCEMENT_TICKS = 40;
    private static final int GLIMMER_DECREE_MIN_COOLDOWN = 160;
    private static final int JUDGMENT_ACTIVE_TICKS = 9;
    private static final int GLIMMER_JUDGMENT_ACTIVE_TICKS = 13;
    private final KingEntity king;
    @Nullable
    private String lastDecreeKey;
    private final Map<UUID, Long> decreeDisplacedUntil = new HashMap<>();
    private final Set<UUID> decreeWarned = new HashSet<>();
    private final Map<UUID, Long> decreeStrikeGraceUntil = new HashMap<>();
    private final Map<UUID, Long> royalFavorUntil = new HashMap<>();
    private int activeDecreeDuration = RoyalDecree.DEFAULT_DURATION_TICKS;
    private int decreesSinceCloseQuarters = 2;

    KingDecrees(KingEntity king) {
        this.king = king;
    }

    void tickDecree(ServerLevel level, @Nullable LivingEntity target) {
        if (this.king.isRoyalRecoveryActive() && this.king.activeDecree == null) {
            return;
        }
        List<ServerPlayer> participants = this.king.royalEncounterPlayers(level);
        if (participants.isEmpty()) {
            if (this.king.activeDecree != null) {
                this.endDecree(target);
            }
            this.setActiveDecree(null);
            this.king.activeDecreeTicks = 0;
            this.king.decreeAnnouncementTicks = 0;
            this.king.decreeRetreatPressure = false;
            return;
        }
        if (this.king.activeDecree == null) {
            if (target == null || this.king.decreeCooldownTicks-- > 0) {
                return;
            }
            int decreeCooldown = this.decreeCooldownForPhase();
            if (!this.king.beginRoyalAttack("decree", RoyalAttackLane.DECREE,
                    decreeCooldown, 300)) {
                return;
            }
            this.setActiveDecree(this.pickDecree(target));
            this.startDecreeTimers(level);
            this.king.decreeRetreatPressure = false;
            this.clearDecreeParticipantState();
            this.king.kingCombatWaypoint = null;
            this.startDecreeProclamation();
            this.king.playRoyalSound(AntarchySoundEvents.KING_DECREE_CAST.get(), 0.34F,
                    0.9F + this.king.getRandom().nextFloat() * 0.15F);
            this.king.playRoyalSound(AntarchySoundEvents.KING_ROAR.get(), 0.8F + this.king.getRandom().nextFloat() * 0.12F);
            this.king.projectRoyalSound(AntarchySoundEvents.KING_DECREE.get(), 1.15F, 1.0F, target);
            this.broadcastActiveDecree(level, participants);
        }
        this.broadcastActiveDecree(level, participants);
        if (this.king.decreeAnnouncementTicks > 0) {
            if (--this.king.decreeAnnouncementTicks == 0 && this.king.activeDecree instanceof ShowNoMercyDecree) {
                for (ServerPlayer participant : participants) {
                    this.king.lastPlayerDamageTime.put(participant.getUUID(), level.getGameTime());
                }
            }
            return;
        }
        long gameTime = level.getGameTime();
        boolean anyParticipantActive = false;
        for (ServerPlayer participant : participants) {
            UUID participantId = participant.getUUID();
            if (this.king.decreeViolators.contains(participantId) || this.king.decreeObedient.contains(participantId)) {
                continue;
            }
            if (this.king.activeDecreeTicks % 20 == 0) {
                int deadlineTicks = this.king.activeDecree.countdownTicks(this.king, participant);
                int countdownTicks = deadlineTicks >= 0 ? deadlineTicks : this.king.activeDecreeTicks;
                int seconds = Math.max(0, (countdownTicks + 19) / 20);
                ChatFormatting countdownColor = seconds <= 3 ? ChatFormatting.RED : ChatFormatting.GOLD;
                participant.sendOverlayMessage(Component.empty()
                        .append(Component.translatable(this.king.activeDecree.translationKey())
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                        .append(Component.literal("  " + seconds).withStyle(countdownColor, ChatFormatting.BOLD)));
                float volume = seconds <= 3 ? 0.8F : 0.45F;
                float pitch = 1.0F + Math.max(0, 15 - seconds) * 0.035F;
                playNotifySound(participant, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, volume, pitch);
            }
            this.king.activeDecree.apply(level, this.king, participant);
            if (this.king.activeDecree == null) {
                return;
            }
            if (this.isKingMovementAffecting(participant)) {
                this.markDecreeDisplaced(participant);
            }
            if (this.isDecreeDisplacementGraced(participant, gameTime) || this.isDecreeStrikeGraced(participant, gameTime)) {
                this.king.activeDecree.onKingDisplaced(participant);
                this.king.closeQuartersOutsideTicks.remove(participantId);
                anyParticipantActive = true;
                continue;
            }
            RoyalDecree.Evaluation evaluation = this.king.activeDecree.evaluate(level, this.king, participant);
            if (evaluation == RoyalDecree.Evaluation.VIOLATED && this.king.decreeResponseGraceTicks <= 0) {
                this.breachDecree(participant);
                if (this.king.activeDecree == null) {
                    return;
                }
                if (!this.king.decreeViolators.contains(participantId)) {
                    anyParticipantActive = true;
                }
            } else if (evaluation == RoyalDecree.Evaluation.COMPLETE) {
                this.king.decreeObedient.add(participantId);
                participant.connection.send(new ClientboundClearTitlesPacket(false));
                participant.sendOverlayMessage(Component.translatable("decree.antarchy.obeyed")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                playNotifySound(participant, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 0.6F, 1.8F);
            } else {
                anyParticipantActive = true;
            }
        }
        if (!anyParticipantActive) {
            this.finishActiveDecree(target, participants);
            return;
        }
        if (this.king.decreeResponseGraceTicks > 0) {
            this.king.decreeResponseGraceTicks--;
        }
        if (--this.king.activeDecreeTicks <= 0) {
            this.finishActiveDecree(target, participants);
        }
    }

    private boolean isKingMovementAffecting(ServerPlayer player) {
        boolean keepOut = this.king.activeDecree instanceof ComeNoCloserDecree;
        boolean closeIn = this.king.activeDecree instanceof CloseQuartersDecree && this.king.closeQuartersEntered.contains(player.getUUID());
        if (!keepOut && !closeIn) {
            return false;
        }
        Vec3 toPlayer = player.position().subtract(this.king.position()).multiply(1.0D, 0.0D, 1.0D);
        double distance = toPlayer.length();
        if (distance < 1.0E-3D) {
            return keepOut;
        }
        double closingSpeed = this.king.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).dot(toPlayer.scale(1.0D / distance));
        return keepOut
                ? closingSpeed > KING_MOVEMENT_GRACE_SPEED && distance <= KING_MOVEMENT_GRACE_RANGE
                : closingSpeed < -KING_MOVEMENT_GRACE_SPEED;
    }

    private void finishActiveDecree(@Nullable LivingEntity target, List<ServerPlayer> participants) {
        LivingEntity obeyedTarget = null;
        if (target != null && target.isAlive() && !this.king.decreeViolators.contains(target.getUUID())) {
            obeyedTarget = target;
        } else {
            for (ServerPlayer participant : participants) {
                if (!this.king.decreeViolators.contains(participant.getUUID())) {
                    obeyedTarget = participant;
                    break;
                }
            }
        }
        if (obeyedTarget != null) {
            this.king.projectRoyalSound(AntarchySoundEvents.KING_SUCCESS.get(), 4.0F, 1.0F, obeyedTarget);
            if (this.king.isGlimmerEcho()) {
                this.king.pendingJudgmentTargets.add(obeyedTarget.getUUID());
            }
        }
        List<ServerPlayer> favored = new ArrayList<>();
        for (ServerPlayer participant : participants) {
            UUID id = participant.getUUID();
            if (participant.isAlive() && this.king.decreeRecipients.contains(id)
                    && !this.king.decreeViolators.contains(id) && !this.decreeWarned.contains(id)) {
                favored.add(participant);
            }
        }
        this.endDecree(target);
        for (ServerPlayer participant : favored) {
            this.grantRoyalFavor(participant);
        }
    }

    private void grantRoyalFavor(ServerPlayer player) {
        this.royalFavorUntil.put(player.getUUID(), this.king.level().getGameTime() + Math.max(0, AntarchySettings.royalFavorTicks()));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("decree.antarchy.favor")
                .withStyle(style -> style.withColor(ChatFormatting.GOLD).withBold(true))));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("decree.antarchy.favor.subtitle")
                .withStyle(style -> style.withColor(ChatFormatting.YELLOW))));
        playNotifySound(player, SoundEvents.PLAYER_LEVELUP, SoundSource.HOSTILE, 0.7F, 1.4F);
        if (this.king.level() instanceof ServerLevel level) {
            level.sendParticles(this.king.royalParticle(KingEntity.KING_GOLD_DUST),
                    player.getX(), player.getY() + 1.0D, player.getZ(), 24, 0.4D, 0.8D, 0.4D, 0.05D);
        }
    }

    boolean hasRoyalFavor(ServerPlayer player) {
        Long until = this.royalFavorUntil.get(player.getUUID());
        if (until == null) {
            return false;
        }
        if (until <= this.king.level().getGameTime()) {
            this.royalFavorUntil.remove(player.getUUID());
            return false;
        }
        return true;
    }

    void breachDecree(ServerPlayer player) {
        UUID id = player.getUUID();
        if (this.king.activeDecree == null || !player.isAlive() || this.king.decreeViolators.contains(id)) {
            return;
        }
        long gameTime = this.king.level().getGameTime();
        if (this.isDecreeStrikeGraced(player, gameTime)) {
            return;
        }
        if (!this.decreeWarned.add(id)) {
            this.king.violateDecree(player);
            return;
        }
        this.decreeStrikeGraceUntil.put(id, gameTime + DECREE_STRIKE_GRACE_TICKS);
        this.king.closeQuartersOutsideTicks.remove(id);
        if (this.king.level() instanceof ServerLevel level) {
            this.king.activeDecree.onWarned(level, this.king, player);
        }
        player.hurtServer((ServerLevel) this.king.level(), this.king.damageSources().magic(), (float) this.king.scaleRoyalDamage(Math.max(0.0D, AntarchySettings.royalDecreeWarningDamage())));
        playNotifySound(player, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 1.0F, 0.6F);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(3, 30, 8));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("decree.antarchy.warned")
                .withStyle(style -> style.withColor(ChatFormatting.RED).withBold(true))));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("decree.antarchy.warned.subtitle")
                .withStyle(style -> style.withColor(ChatFormatting.YELLOW))));
    }

    private boolean isDecreeStrikeGraced(ServerPlayer player, long gameTime) {
        return this.decreeStrikeGraceUntil.getOrDefault(player.getUUID(), 0L) > gameTime;
    }

    void startDecreeTimers(ServerLevel level) {
        int baseDuration = this.king.activeDecree == null
                ? RoyalDecree.DEFAULT_DURATION_TICKS : this.king.activeDecree.durationTicks();
        this.activeDecreeDuration = Math.max(40, Mth.floor(baseDuration
                * Math.max(0.25D, AntarchySettings.royalDecreeDurationMultiplier())));
        this.king.activeDecreeTicks = this.activeDecreeDuration;
        this.king.decreeAnnouncementTicks = DECREE_ANNOUNCEMENT_TICKS;
        this.king.decreeResponseGraceTicks = DECREE_RESPONSE_GRACE_TICKS;
        this.king.decreeInForceGameTime = level.getGameTime() + DECREE_ANNOUNCEMENT_TICKS + DECREE_RESPONSE_GRACE_TICKS;
    }

    int activeDecreeElapsedTicks() {
        return this.activeDecreeDuration - this.king.activeDecreeTicks;
    }

    private boolean isDecreeDisplacementGraced(ServerPlayer player, long gameTime) {
        if (this.decreeDisplacedUntil.getOrDefault(player.getUUID(), 0L) > gameTime) {
            return true;
        }
        return player.getLastHurtByMob() == this.king
                && player.tickCount - player.getLastHurtByMobTimestamp() < DECREE_DISPLACEMENT_GRACE_TICKS;
    }

    void markDecreeDisplaced(LivingEntity living) {
        if (this.king.activeDecree != null && living instanceof ServerPlayer) {
            this.decreeDisplacedUntil.put(living.getUUID(), this.king.level().getGameTime() + DECREE_DISPLACEMENT_GRACE_TICKS);
        }
    }

    void clearDecreeParticipantState() {
        this.king.closeQuartersEntered.clear();
        this.king.closeQuartersOutsideTicks.clear();
        this.king.decreeRecipients.clear();
        this.king.decreeViolators.clear();
        this.king.decreeObedient.clear();
        this.decreeDisplacedUntil.clear();
        this.decreeWarned.clear();
        this.decreeStrikeGraceUntil.clear();
        this.king.closeQuartersDeadlines.clear();
    }

    void tickPendingJudgments(ServerLevel level) {
        if (this.king.pendingJudgmentTargets.isEmpty() || !this.king.attackScheduler.ready("royal_judgment", RoyalAttackLane.HAZARD)) {
            return;
        }
        Player player = level.getPlayerByUUID(this.king.pendingJudgmentTargets.poll());
        double range = this.king.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (player != null && player.isAlive() && !player.isCreative() && !player.isSpectator()
                && player.distanceToSqr(this.king) <= range * range) {
            this.startRoyalJudgmentBarrage(player);
        }
    }

    private void startDecreeProclamation() {
        if (this.king.royalChargeActive || this.king.attackScheduler.laneBusy(RoyalAttackLane.BODY)) {
            return;
        }
        this.king.beginRoyalAttack("decree_proclamation", RoyalAttackLane.BODY, 1, 0, 1,
                DECREE_PROCLAMATION_RECOVERY_TICKS, new RoyalAttackScheduler.Action() {
                    @Override public void onStart() {
                        KingDecrees.this.king.triggerAnim("body_action", "minion_spawn");
                    }
                });
    }

    private RoyalDecree pickDecree(LivingEntity target) {
        RoyalDecree picked = this.rollDecree(target);
        this.decreesSinceCloseQuarters = picked instanceof CloseQuartersDecree ? 0 : this.decreesSinceCloseQuarters + 1;
        return picked;
    }

    private RoyalDecree rollDecree(LivingEntity target) {
        if ((this.king.projectilePressure >= 20 || this.king.behaviorScore(Behavior.RANGED) >= 6)
                && this.decreesSinceCloseQuarters >= CLOSE_QUARTERS_FORCED_SPACING) {
            return this.king.decrees.stream()
                    .filter(CloseQuartersDecree.class::isInstance)
                    .findFirst()
                    .orElse(this.king.decrees.get(0));
        }
        int totalWeight = 0;
        int[] weights = new int[this.king.decrees.size()];
        for (int i = 0; i < this.king.decrees.size(); i++) {
            RoyalDecree decree = this.king.decrees.get(i);
            weights[i] = decree.translationKey().equals(this.lastDecreeKey)
                    ? 0 : Math.max(1, decree.contextWeight(this.king, target));
            totalWeight += weights[i];
        }
        int roll = this.king.getRandom().nextInt(totalWeight);
        for (int i = 0; i < this.king.decrees.size(); i++) {
            roll -= weights[i];
            if (roll < 0) {
                return this.king.decrees.get(i);
            }
        }
        return this.king.decrees.get(this.king.getRandom().nextInt(this.king.decrees.size()));
    }

    private void sendDecreeTitle(ServerPlayer player) {
        if (this.king.activeDecree == null) {
            return;
        }
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, DECREE_TITLE_HOLD_TICKS, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(this.king.activeDecree.translationKey())
                .withStyle(style -> style.withColor(ChatFormatting.GOLD).withBold(true))));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(this.king.activeDecree.instructionKey())
                .withStyle(style -> style.withColor(ChatFormatting.WHITE))));
    }

    void broadcastActiveDecree(ServerLevel level) {
        if (this.king.activeDecree == null) {
            return;
        }
        this.broadcastActiveDecree(level, this.king.royalEncounterPlayers(level));
    }

    void broadcastActiveDecree(ServerLevel level, List<ServerPlayer> participants) {
        if (this.king.activeDecree == null) {
            return;
        }
        for (ServerPlayer participant : participants) {
            if (this.king.decreeRecipients.add(participant.getUUID())) {
                if (this.king.activeDecree instanceof ShowNoMercyDecree) {
                    this.king.lastPlayerDamageTime.put(participant.getUUID(), level.getGameTime());
                }
                this.decreeDisplacedUntil.put(participant.getUUID(), level.getGameTime() + DECREE_RESPONSE_GRACE_TICKS);
                this.sendDecreeTitle(participant);
            }
        }
    }

    private int decreeCooldownForPhase() {
        double scale = switch (this.king.phase()) {
            case ONE -> 1.0D;
            case TWO -> 0.82D;
            case THREE -> 0.65D;
        };
        int cooldown = Math.max(200, Mth.floor(AntarchySettings.royalDecreeCooldownTicks() * scale));
        return this.king.isGlimmerEcho()
                ? Math.max(GLIMMER_DECREE_MIN_COOLDOWN, this.king.scaledRoyalCooldown(cooldown))
                : cooldown;
    }

    void endDecree(@Nullable LivingEntity target) {
        if (this.king.level() instanceof ServerLevel level) {
            for (UUID recipientId : this.king.decreeRecipients) {
                Player recipientPlayer = level.getPlayerByUUID(recipientId);
                if (recipientPlayer instanceof ServerPlayer recipient
                        && !this.king.decreeViolators.contains(recipientId) && !this.king.decreeObedient.contains(recipientId)) {
                    recipient.connection.send(new ClientboundClearTitlesPacket(false));
                    recipient.sendOverlayMessage(Component.empty());
                }
            }
        }
        if (this.king.activeDecree != null) {
            this.lastDecreeKey = this.king.activeDecree.translationKey();
            for (String attackId : DECREE_SUPPRESSIBLE_ATTACKS) {
                if (this.king.activeDecree.suppressesAttack(attackId)) {
                    this.king.attackScheduler.delayCooldown(attackId, DECREE_SUPPRESSED_ATTACK_DELAY_TICKS);
                }
            }
            this.king.activeDecree.onEnded();
        }
        this.setActiveDecree(null);
        this.king.activeDecreeTicks = 0;
        this.king.decreeAnnouncementTicks = 0;
        this.king.decreeResponseGraceTicks = 0;
        this.king.decreeRetreatPressure = false;
        this.clearDecreeParticipantState();
        this.king.attackScheduler.cancel(RoyalAttackLane.DECREE);
        this.king.decreeCooldownTicks = this.decreeCooldownForPhase();
        this.king.startRoyalRecovery(40);
    }

    void sendDecreeViolationTitle(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 45, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("decree.antarchy.violated")
                .withStyle(style -> style.withColor(ChatFormatting.GOLD).withBold(true))));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("decree.antarchy.violated.subtitle",
                Math.max(1, Math.max(20, AntarchySettings.royalDecreeViolationPenaltyTicks()) / 20))
                .withStyle(style -> style.withColor(ChatFormatting.YELLOW))));
    }

    private void startRoyalJudgmentBarrage(LivingEntity target) {
        if (!(this.king.level() instanceof ServerLevel level)) {
            return;
        }
        this.king.beginRoyalAttack("royal_judgment", RoyalAttackLane.HAZARD, 80,
                20, this.king.isGlimmerEcho() ? GLIMMER_JUDGMENT_ACTIVE_TICKS : JUDGMENT_ACTIVE_TICKS, 12, new RoyalAttackScheduler.Action() {
                    @Override
                    public void onStart() {
                        for (RoyalHead.Slot slot : RoyalHead.Slot.values()) {
                            KingDecrees.this.king.triggerAnim(slot.controllerName(), "shoot");
                        }
                        level.sendParticles(KingDecrees.this.king.royalParticle(ParticleTypes.ELECTRIC_SPARK),
                                KingDecrees.this.king.getX(), KingDecrees.this.king.getY() + KingDecrees.this.king.getBbHeight() * 0.7D,
                                KingDecrees.this.king.getZ(), 70, 4.0D, 3.0D, 4.0D, 0.12D);
                        KingDecrees.this.sendRoyalJudgmentTelegraph(level, target, 0);
                        Vec3 targetFlash = target.getEyePosition();
                        level.sendParticles(KingDecrees.this.king.royalParticle(ParticleTypes.END_ROD), targetFlash.x, targetFlash.y, targetFlash.z,
                                24, 0.35D, 0.45D, 0.35D, 0.04D);
                    }

                    @Override
                    public void onWindup(int elapsedTicks, int remainingTicks) {
                        if (target.isAlive() && target.level() == level) {
                            KingDecrees.this.sendRoyalJudgmentTelegraph(level, target, elapsedTicks);
                        }
                    }

                    @Override
                    public void onActive(int elapsedTicks) {
                        if (target.isAlive() && target.level() == level) {
                            if (elapsedTicks == 0) {
                                Vec3 targetFlash = target.getEyePosition();
                                level.sendParticles(KingDecrees.this.king.royalParticle(ParticleTypes.END_ROD), targetFlash.x, targetFlash.y, targetFlash.z,
                                        32, 0.45D, 0.55D, 0.45D, 0.05D);
                                if (target instanceof ServerPlayer player) {
                                    AntarchyNetwork.sendToPlayer(player, new KingJudgmentFlashPayload(12));
                                    playNotifySound(player, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 0.8F, 1.65F);
                                }
                                target.hurtServer(level, KingDecrees.this.king.damageSources().magic(),
                                        KingDecrees.this.king.scaleRoyalDamage(6.0D));
                            }
                        }
                        if (elapsedTicks % 4 == 0 && target.isAlive() && target.level() == level) {
                            KingDecrees.this.fireRoyalJudgmentWave(level, target);
                        }
                    }
        });
    }

    private void sendRoyalJudgmentTelegraph(ServerLevel level, LivingEntity target, int elapsedTicks) {
        Vec3 targetPoint = target.position().add(GravityRotationUtil.vecPlayerToWorld(
                0.0D, 0.35D, 0.0D, GravityApi.getGravityDirection(target)));
        double pulse = 0.8D + Math.min(1.0D, elapsedTicks / 20.0D) * 0.5D;
        for (RoyalHead.Slot slot : RoyalHead.Slot.values()) {
            RoyalHead head = this.king.royalHead(slot);
            Vec3 origin = this.king.headAnchor(head);
            Vec3 direction = targetPoint.subtract(origin);
            double length = direction.length();
            if (length < 0.01D) {
                continue;
            }
            direction = direction.scale(1.0D / length);
            int samples = Math.max(4, (int) (length / 2.0D));
            for (int sample = 1; sample <= samples; sample++) {
                Vec3 point = origin.add(direction.scale(length * sample / samples));
                level.sendParticles(this.king.royalParticle(ParticleTypes.ELECTRIC_SPARK), point.x, point.y, point.z,
                        1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
        double radius = 1.4D + pulse * 0.8D;
        for (int index = 0; index < 20; index++) {
            double angle = Mth.TWO_PI * index / 20.0D;
            Vec3 point = targetPoint.add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            level.sendParticles(this.king.royalParticle(ParticleTypes.ELECTRIC_SPARK), point.x, point.y, point.z,
                    1, 0.0D, 0.03D, 0.0D, 0.0D);
        }
    }

    private void fireRoyalJudgmentWave(ServerLevel level, LivingEntity target) {
        Vec3 predicted = target.getEyePosition().add(target.getDeltaMovement().scale(4.0D));
        for (RoyalHead.Slot slot : RoyalHead.Slot.values()) {
            RoyalHead head = this.king.royalHead(slot);
            Vec3 origin = this.king.headAnchor(head);
            Vec3 direction = predicted.subtract(origin).normalize();
            RoyalBoltEntity bolt = new RoyalBoltEntity(AntarchyObjects.ROYAL_BOLT.get(), level);
            bolt.setOwner(this.king);
            bolt.setElement(RoyalBeamElement.KING_GOLD);
            bolt.setPos(origin.x, origin.y, origin.z);
            bolt.shoot(direction.x, direction.y, direction.z, 1.55F, 1.0F);
            GlimmerEchoes.markSummon(this.king, bolt);
            level.addFreshEntity(bolt);
        }
        this.king.playRoyalSound(AntarchySoundEvents.KING_BEAM_SHOOT.get(), 1.15F);
    }

    void setActiveDecree(@Nullable RoyalDecree decree) {
        this.king.activeDecree = decree;
        if (decree instanceof NoRespiteDecree) {
            KingEntity.NO_RESPITE_KINGS.add(this.king);
        } else {
            KingEntity.NO_RESPITE_KINGS.remove(this.king);
        }
    }

    private static void playNotifySound(ServerPlayer player, SoundEvent sound, SoundSource source, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source,
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }
}
