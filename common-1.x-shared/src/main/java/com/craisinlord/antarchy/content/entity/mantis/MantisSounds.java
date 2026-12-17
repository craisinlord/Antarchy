package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.Antarchy;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class MantisSounds {
    static final int PEAK_TICKS = 2;

    public static final Supplier<SoundEvent> CHATTER = sound("alpha_mantis_chatter");
    public static final Supplier<SoundEvent> STEP = sound("alpha_mantis_step");
    public static final Supplier<SoundEvent> HURT = sound("alpha_mantis_hurt");
    public static final Supplier<SoundEvent> HURT_OPEN = sound("alpha_mantis_hurt_open");
    public static final Supplier<SoundEvent> DEFEAT = sound("alpha_mantis_defeat");
    public static final Supplier<SoundEvent> WINGS = sound("alpha_mantis_wings");
    public static final Supplier<SoundEvent> SLASH = sound("alpha_mantis_slash");
    public static final Supplier<SoundEvent> CRUNCH = sound("alpha_mantis_crunch");
    public static final Supplier<SoundEvent> SMALL_WINGS = sound("mantis_wings");
    public static final Supplier<SoundEvent> SMALL_STRIKE = sound("mantis_strike");
    public static final Supplier<SoundEvent> SMALL_HURT = sound("mantis_squeal");
    public static final Supplier<SoundEvent> SMALL_DEATH = sound("mantis_death");
    static final Supplier<SoundEvent> TAP = sound("alpha_mantis_tap");
    static final Supplier<SoundEvent> LOCK = sound("alpha_mantis_lock");
    static final Supplier<SoundEvent> WING_OPEN = sound("alpha_mantis_wing_open");
    static final Supplier<SoundEvent> WING_CUT = sound("alpha_mantis_wing_cut");
    static final Supplier<SoundEvent> LUNGE = sound("alpha_mantis_lunge");
    static final Supplier<SoundEvent> SNAP = sound("alpha_mantis_snap");
    static final Supplier<SoundEvent> SWALLOW = sound("alpha_mantis_swallow");
    static final Supplier<SoundEvent> STAMP = sound("alpha_mantis_stamp");
    static final Supplier<SoundEvent> SCREAM = sound("alpha_mantis_scream");
    static final Supplier<SoundEvent> CALL = sound("alpha_mantis_call");
    static final Supplier<SoundEvent> RAGE = sound("alpha_mantis_rage");
    static final Supplier<SoundEvent> LAND = sound("alpha_mantis_land");
    static final Supplier<SoundEvent> SKID = sound("alpha_mantis_skid");
    static final Supplier<SoundEvent> STAB = sound("alpha_mantis_stab");
    static final Supplier<SoundEvent> STRAIN = sound("alpha_mantis_strain");
    static final Supplier<SoundEvent> BIG_SWING = sound("alpha_mantis_big_swing");
    static final Supplier<SoundEvent> CRACK = sound("alpha_mantis_crack");
    static final Supplier<SoundEvent> DIVE = sound("alpha_mantis_dive");
    static final Supplier<SoundEvent> WING_BURST = sound("alpha_mantis_wing_burst");
    static final Supplier<SoundEvent> THROW = sound("alpha_mantis_throw");

    private MantisSounds() {
    }

    private static Supplier<SoundEvent> sound(String path) {
        ResourceLocation id = Antarchy.id(path);
        return () -> BuiltInRegistries.SOUND_EVENT.getOptional(id)
                .orElseThrow(() -> new IllegalStateException("Unknown Antarchy sound event " + id));
    }
}
