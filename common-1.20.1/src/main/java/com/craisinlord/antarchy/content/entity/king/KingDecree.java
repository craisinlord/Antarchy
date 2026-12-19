package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public enum KingDecree {
    APPROACH(KingHead.FIRE),
    COME_NO_CLOSER(KingHead.ICE),
    HOLD_YOUR_GROUND(KingHead.CROWN),
    KNEEL(null);

    private static final KingDecree[] VALUES = values();

    @Nullable
    private final KingHead head;

    KingDecree(@Nullable KingHead head) {
        this.head = head;
    }

    public static KingDecree byId(int id) {
        return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
    }

    KingHead caster() {
        return this.head == null ? KingHead.CROWN : this.head;
    }

    boolean inForce(KingEntity boss) {
        return !boss.broken(KingHead.CROWN) && (this.head == null || !boss.broken(this.head));
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    Component title() {
        return Component.translatable("entity.antarchy.king.decree." + this.id());
    }
}
