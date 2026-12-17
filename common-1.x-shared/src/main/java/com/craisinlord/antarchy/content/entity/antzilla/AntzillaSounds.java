package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

final class AntzillaSounds {
    static final Supplier<SoundEvent> STEP = sound("antzilla_step");
    static final Supplier<SoundEvent> AMBIENT = sound("antzilla_ambient");
    static final Supplier<SoundEvent> GROWL = sound("antzilla_growl");
    static final Supplier<SoundEvent> SHIFT = sound("antzilla_shift");
    static final Supplier<SoundEvent> DIG = sound("antzilla_dig");
    static final Supplier<SoundEvent> CREAK = sound("antzilla_creak");
    static final Supplier<SoundEvent> SLAM_CREAK = sound("antzilla_slam_creak");
    static final Supplier<SoundEvent> SWIPE = sound("antzilla_swipe");
    static final Supplier<SoundEvent> CLICK = sound("antzilla_click");
    static final Supplier<SoundEvent> PATTER = sound("antzilla_patter");
    static final Supplier<SoundEvent> RATTLE = sound("antzilla_rattle");
    static final Supplier<SoundEvent> POP = sound("antzilla_pop");
    static final Supplier<SoundEvent> INHALE = sound("antzilla_inhale");
    static final Supplier<SoundEvent> HEAVE = sound("antzilla_heave");
    static final Supplier<SoundEvent> THUMP = sound("antzilla_thump");
    static final Supplier<SoundEvent> SCREAM = sound("antzilla_scream");
    static final Supplier<SoundEvent> METEOR = sound("antzilla_meteor");
    static final Supplier<SoundEvent> DUD = sound("antzilla_dud");
    static final Supplier<SoundEvent> LAND = sound("antzilla_land");
    static final Supplier<SoundEvent> FIZZ = sound("antzilla_fizz");
    static final Supplier<SoundEvent> CLANG = sound("antzilla_clang");
    static final Supplier<SoundEvent> CRACK = sound("antzilla_crack");
    static final Supplier<SoundEvent> WHINE = sound("antzilla_whine");
    static final Supplier<SoundEvent> BEAM = sound("antzilla_beam");
    static final Supplier<SoundEvent> MISFIRE = sound("antzilla_misfire");
    static final Supplier<SoundEvent> HEARTBEAT = sound("antzilla_heartbeat");
    static final Supplier<SoundEvent> MELTDOWN = sound("antzilla_meltdown");
    static final Supplier<SoundEvent> ROAR = sound("antzilla_roar");
    static final Supplier<SoundEvent> HURT = sound("antzilla_hurt");
    static final Supplier<SoundEvent> HURT_OPEN = sound("antzilla_hurt_open");
    static final Supplier<SoundEvent> DEATH = sound("antzilla_death");
    static final Supplier<SoundEvent> EMERGE = sound("antzilla_emerge");
    static final Supplier<SoundEvent> RIB_RISE = sound("antzilla_rib_rise");
    static final Supplier<SoundEvent> RIB_CRUMBLE = sound("antzilla_rib_crumble");

    private AntzillaSounds() {
    }

    private static Supplier<SoundEvent> sound(String path) {
        ResourceLocation id = Antarchy.id(path);
        return () -> BuiltInRegistries.SOUND_EVENT.getOptional(id)
                .orElseThrow(() -> new IllegalStateException("Unknown Antarchy sound event " + id));
    }
}
