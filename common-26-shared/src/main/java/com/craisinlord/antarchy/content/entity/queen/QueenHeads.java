package com.craisinlord.antarchy.content.entity.queen;

import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

public final class QueenHeads {
    private static final QueenHead[] SIDES = {QueenHead.LEFT, QueenHead.RIGHT};

    private final QueenEntity boss;
    private final float[] health = new float[QueenHead.values().length];
    private boolean split;

    public QueenHeads(QueenEntity boss) {
        this.boss = boss;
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
    }

    public void join() {
        this.split = false;
        Arrays.fill(this.health, 0.0F);
    }

    public void scale(float factor) {
        for (int i = 0; i < this.health.length; i++) {
            this.health[i] *= factor;
        }
    }

    public void matchTotal(float left) {
        float total = this.total();
        if (this.split && total > 0.0F && left > 0.0F) {
            this.scale(left / total);
        }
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

    public boolean wound(QueenHead head, float amount) {
        int slot = head.ordinal();
        if (this.boss.broken(head) || amount <= 0.0F) {
            return false;
        }
        this.health[slot] = Math.max(0.0F, this.health[slot] - amount);
        return this.health[slot] <= 0.0F;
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
        CompoundTag heads = tag.getCompoundOrEmpty("HeadHealth");
        this.split = true;
        for (QueenHead head : QueenHead.values()) {
            this.health[head.ordinal()] = heads.getFloatOr(head.name(), 0.0F);
        }
    }
}
