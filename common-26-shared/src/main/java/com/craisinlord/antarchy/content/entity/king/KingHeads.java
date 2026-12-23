package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.boss.EntityLinkedServerBossEvent;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.Nullable;

public final class KingHeads {
    private static final float BODY_SHARE = 0.5F;
    private static final KingHead[] SIDES = {KingHead.FIRE, KingHead.ICE};

    private final KingEntity boss;
    private final float[] health = new float[KingHead.values().length];
    private final ServerBossEvent bar;
    private boolean filled;
    private boolean shown;
    @Nullable
    private Component decree;

    public KingHeads(KingEntity boss) {
        this.boss = boss;
        this.bar = new EntityLinkedServerBossEvent(boss, boss.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
        this.bar.setVisible(false);
        this.bar.setDarkenScreen(false);
    }

    public void fill(float total) {
        if (this.filled) {
            return;
        }
        this.filled = true;
        for (KingHead head : KingHead.values()) {
            this.health[head.ordinal()] = this.boss.broken(head) ? 0.0F : total / KingHead.values().length;
        }
    }

    public void pool(float total) {
        this.filled = false;
        this.fill(total);
    }

    public void scale(float factor) {
        for (int i = 0; i < this.health.length; i++) {
            this.health[i] *= factor;
        }
    }

    public void reset() {
        this.filled = false;
        this.decree = null;
    }

    public float total() {
        float total = 0.0F;
        for (float left : this.health) {
            total += Math.max(0.0F, left);
        }
        return total;
    }

    public float health(KingHead head) {
        return this.health[head.ordinal()];
    }

    public boolean shielded(KingHead head) {
        return head == KingHead.CROWN && (!this.boss.broken(KingHead.FIRE) || !this.boss.broken(KingHead.ICE));
    }

    @Nullable
    public KingHead inPlay() {
        KingHead weakest = null;
        for (KingHead side : SIDES) {
            if (!this.boss.broken(side) && (weakest == null || this.health(side) < this.health(weakest))) {
                weakest = side;
            }
        }
        return weakest != null ? weakest : this.boss.broken(KingHead.CROWN) ? null : KingHead.CROWN;
    }

    public float bodyShare(float amount) {
        return amount * BODY_SHARE;
    }

    public boolean wound(KingHead head, float amount) {
        int slot = head.ordinal();
        if (this.boss.broken(head) || amount <= 0.0F) {
            return false;
        }
        this.health[slot] = Math.max(0.0F, this.health[slot] - amount);
        return this.health[slot] <= 0.0F;
    }

    public void decree(@Nullable Component decree) {
        this.decree = decree;
    }

    public void show(boolean shown) {
        this.shown = shown;
    }

    public void tick() {
        float max = this.boss.getMaxHealth();
        this.bar.setProgress(max <= 0.0F ? 0.0F : Math.min(1.0F, this.total() / max));
        boolean dying = this.boss.isDeadOrDying() && this.boss.deathTicks() > 60;
        this.bar.setVisible(this.shown && this.filled && !dying);
        this.bar.setColor(this.boss.isGlimmerEcho() ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.YELLOW);
        this.bar.setName(this.decree != null ? this.decree : this.boss.getDisplayName());
    }

    public void addPlayer(ServerPlayer player) {
        this.bar.addPlayer(player);
    }

    public void removePlayer(ServerPlayer player) {
        this.bar.removePlayer(player);
    }

    public void removeAllPlayers() {
        this.bar.removeAllPlayers();
    }

    public void save(CompoundTag tag) {
        if (!this.filled) {
            return;
        }
        CompoundTag heads = new CompoundTag();
        for (KingHead head : KingHead.values()) {
            heads.putFloat(head.name(), this.health(head));
        }
        tag.put("HeadHealth", heads);
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("HeadHealth")) {
            return;
        }
        CompoundTag heads = tag.getCompoundOrEmpty("HeadHealth");
        this.filled = true;
        for (KingHead head : KingHead.values()) {
            this.health[head.ordinal()] = heads.getFloatOr(head.name(), 0.0F);
        }
    }
}
