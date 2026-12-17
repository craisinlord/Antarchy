package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public enum HiveKind {
    CRAWLING_BLIGHT("crawling_blight", 0.85F, 2.2F, true),
    SKULKING_FRIGHT("skulking_fright", 0.85F, 2.2F, true),
    STINK_BUG("stink_bug", 1.4F, 0.8F, false),
    SPIT_BUG("spit_bug", 0.85F, 4.5F, true),
    SPRINGBUG("springbug", 0.65F, 7.5F, false),
    MANTIS("mantis", 1.0F, 4.5F, false),
    HERCULES_BEETLE("hercules_beetle", 1.0F, 8.0F, false);

    private final String name;
    private final float scale;
    private final float reach;
    private final boolean fights;

    HiveKind(String name, float scale, float reach, boolean fights) {
        this.name = name;
        this.scale = scale;
        this.reach = reach;
        this.fights = fights;
    }

    public ResourceLocation id() {
        return Antarchy.id(this.name);
    }

    public ResourceLocation model() {
        return Antarchy.id("geo/" + this.name + ".geo.json");
    }

    public ResourceLocation dances() {
        return Antarchy.id("animations/hive_" + this.name + ".animation.json");
    }

    public ResourceLocation texture() {
        return Antarchy.id("textures/entity/" + this.skin() + ".png");
    }

    private String skin() {
        return this == HERCULES_BEETLE ? this.name + "/" + this.name : this.name;
    }

    @Nullable
    public ResourceLocation glow() {
        return this == HERCULES_BEETLE || this == SPRINGBUG ? Antarchy.id("textures/entity/" + this.skin() + "_emissive.png") : null;
    }

    public boolean digs() {
        return this == HERCULES_BEETLE;
    }

    public float scale() {
        return this.scale;
    }

    public float reach() {
        return this.reach;
    }

    boolean fights() {
        return this.fights;
    }
}
