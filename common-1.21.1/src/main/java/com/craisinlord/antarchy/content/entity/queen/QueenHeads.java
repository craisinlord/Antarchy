package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.Nullable;

public final class QueenHeads {
    private static final float BODY_SHARE = 0.5F;
    private static final QueenHead[] SIDES = {QueenHead.RIGHT, QueenHead.LEFT};

    private final QueenEntity boss;
    private final float[] health = new float[QueenHead.values().length];
    private final ServerBossEvent[] bars = new ServerBossEvent[QueenHead.values().length];
    private boolean split;

    public QueenHeads(QueenEntity boss) {
        this.boss = boss;
        for (QueenHead head : QueenHead.values()) {
            ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.antarchy.queen.head." + head.name().toLowerCase(Locale.ROOT)),
                    BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
            bar.setVisible(false);
            this.bars[head.ordinal()] = bar;
        }
    }

    public boolean split() {
        return this.split;
    }

    public void split(float total) {
        if (this.split) {
            return;
        }
        this.split = true;
        for (QueenHead head : QueenHead.values()) {
            this.health[head.ordinal()] = total / QueenHead.values().length;
        }
        this.showBars(true);
    }

    public void join() {
        this.split = false;
        Arrays.fill(this.health, 0.0F);
        this.showBars(false);
    }

    public float total() {
        float total = 0.0F;
        for (float left : this.health) {
            total += Math.max(0.0F, left);
        }
        return total;
    }

    public float health(QueenHead head) {
        return this.health[head.ordinal()];
    }

    public boolean shielded(QueenHead head) {
        return head == QueenHead.CENTER && (!this.boss.broken(QueenHead.RIGHT) || !this.boss.broken(QueenHead.LEFT));
    }

    @Nullable
    public QueenHead bodyShare() {
        QueenHead weakest = null;
        for (QueenHead side : SIDES) {
            if (!this.boss.broken(side) && (weakest == null || this.health(side) < this.health(weakest))) {
                weakest = side;
            }
        }
        return weakest != null ? weakest : this.boss.broken(QueenHead.CENTER) ? null : QueenHead.CENTER;
    }

    public float bodyShare(float amount) {
        return amount * BODY_SHARE;
    }

    public boolean wound(QueenHead head, float amount) {
        int slot = head.ordinal();
        if (this.boss.broken(head) || amount <= 0.0F) {
            return false;
        }
        this.health[slot] = Math.max(0.0F, this.health[slot] - amount);
        return this.health[slot] <= 0.0F;
    }

    public void tick() {
        float full = this.boss.getMaxHealth() * QueenEntity.UNBOUND_FLOOR / QueenHead.values().length;
        for (QueenHead head : QueenHead.values()) {
            ServerBossEvent bar = this.bars[head.ordinal()];
            bar.setProgress(full <= 0.0F ? 0.0F : Math.min(1.0F, this.health(head) / full));
            bar.setVisible(this.split && !this.boss.broken(head) && !this.boss.isDeadOrDying());
            bar.setColor(this.boss.isGlimmerEcho() ? BossEvent.BossBarColor.BLUE : this.shielded(head) ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE);
        }
    }

    private void showBars(boolean visible) {
        for (ServerBossEvent bar : this.bars) {
            bar.setVisible(visible);
        }
    }

    public void addPlayer(ServerPlayer player) {
        for (ServerBossEvent bar : this.bars) {
            bar.addPlayer(player);
        }
    }

    public void removePlayer(ServerPlayer player) {
        for (ServerBossEvent bar : this.bars) {
            bar.removePlayer(player);
        }
    }

    public void removeAllPlayers() {
        for (ServerBossEvent bar : this.bars) {
            bar.removeAllPlayers();
        }
    }

    public void save(CompoundTag tag) {
        if (!this.split) {
            return;
        }
        CompoundTag heads = new CompoundTag();
        for (QueenHead head : QueenHead.values()) {
            heads.putFloat(head.name(), this.health(head));
        }
        tag.put("HeadHealth", heads);
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("HeadHealth")) {
            return;
        }
        CompoundTag heads = tag.getCompound("HeadHealth");
        this.split = true;
        for (QueenHead head : QueenHead.values()) {
            this.health[head.ordinal()] = heads.getFloat(head.name());
        }
    }
}
