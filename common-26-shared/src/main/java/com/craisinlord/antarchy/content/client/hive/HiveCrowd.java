package com.craisinlord.antarchy.content.client.hive;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.client.HordeClientState;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaHiveEntity;
import com.craisinlord.antarchy.content.entity.antzilla.HiveMood;
import com.craisinlord.antarchy.content.entity.antzilla.HiveSeats;
import com.craisinlord.antarchy.content.entity.antzilla.HiveShape;
import com.craisinlord.antarchy.content.util.BlockSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public final class HiveCrowd {
    private static final Map<AntzillaHiveEntity, HiveCrowd> CROWDS = new WeakHashMap<>();
    private static final double HEARD = 70.0D;
    private static final double FADES = 16.0D;
    private static final int WARM_TICKS = 90;
    private static final float WALK_SPEED = 1.0F / 18.0F;
    private static final float RUN_SPEED = 1.0F / 9.0F;
    private static final int STAGGER_TICKS = 22;
    private static final double MOUTH_INSIDE = 53.5D;
    private static final double MOUTH_EDGE = 48.0D;
    private static final float DIG_UP_SPEED = 1.0F / 34.0F;
    private static final float DIG_DOWN_SPEED = 1.0F / 18.0F;
    private static final float DUCK_SPEED = 1.0F / 8.0F;
    private static final float RISE_SPEED = 1.0F / 24.0F;
    private static final float DUCK_HEARD = 0.3F;
    private static final int DIRT = 5;
    private static final int DUCK_DIRT = 2;
    private static final float THROUGH_MOUTH = 0.45F;
    private static final float TURN = 0.3F;
    private static final int BLEND_TICKS = 6;
    private static final int LIGHT_EVERY = 20;
    private static final int DARKEST = 7;
    private static final double HACKLES = 13.0D;
    private static final String[] DANCES = {"dance_bounce", "dance_headbang", "dance_sway", "dance_shuffle"};
    private static final int BEATS_PER_DANCE = 16;
    private static final int CRY_COOLDOWN = 70;
    private static final float ARENA_LIGHT = 0.45F;
    private static final float BEAT_LIGHT = 0.1F;
    private static final int SHARDS = 90;
    private static final Identifier BEETLE_MOVES = Antarchy.id("hercules_beetle_fight");
    private static final String HEAVE = "attack.heave_rock";
    private static final int HEAVE_TICKS = 32;
    private static final double HEAVE_LAST = 1.85D;

    private final Seat[] seats = new Seat[HiveSeats.ALL.size()];
    private final RandomSource random = RandomSource.create();
    private HiveMood mood = HiveMood.BURIED;
    private int ticks;
    private long lastBeat = Long.MIN_VALUE;
    private boolean offBeat;
    private int lastCry = -CRY_COOLDOWN;
    private boolean hissed;
    private float heard;
    private float lamp;
    private float lampO;
    private float crown;
    private float crownO;
    private boolean crowned;

    private HiveCrowd(AntzillaHiveEntity hive) {
        for (int i = 0; i < this.seats.length; i++) {
            this.seats[i] = new Seat(HiveSeats.ALL.get(i));
        }
        this.crowned = hive.crowned();
        this.crown = this.crowned ? 1.0F : 0.0F;
        this.crownO = this.crown;
        this.mood = hive.mood();
        if (this.mood.out()) {
            for (Seat seat : this.seats) {
                seat.arrive();
            }
        }
    }

    static HiveCrowd of(AntzillaHiveEntity hive) {
        HiveCrowd crowd = CROWDS.get(hive);
        if (crowd == null) {
            crowd = new HiveCrowd(hive);
            CROWDS.put(hive, crowd);
        }
        return crowd;
    }

    public static void tick(AntzillaHiveEntity hive) {
        of(hive).follow(hive);
    }

    public static void clientTick() {
        if (!CROWDS.isEmpty()) {
            CROWDS.keySet().removeIf(hive -> hive.isRemoved() || hive.level() != Minecraft.getInstance().level);
            if (CROWDS.isEmpty()) {
                HiveDancer.forget();
            }
        }
    }

    Seat[] seats() {
        return this.seats;
    }

    float ticks(float partialTick) {
        return this.ticks + partialTick;
    }

    float lamp(float partialTick) {
        return Mth.lerp(partialTick, this.lampO, this.lamp);
    }

    float crown(float partialTick) {
        return Mth.lerp(partialTick, this.crownO, this.crown);
    }

    static float pulse(double beats) {
        return (float) Mth.square(1.0D - Mth.frac(beats));
    }

    private void follow(AntzillaHiveEntity hive) {
        Player viewer = Minecraft.getInstance().player;
        this.ticks++;
        HiveMood mood = hive.mood();
        double beats = hive.beats(hive.level().getGameTime());
        double away = viewer == null ? HEARD : viewer.distanceTo(hive);
        boolean near = away < HEARD;
        this.heard = (float) Math.clamp((HEARD - away) / FADES, 0.0D, 1.0D);
        if (this.ticks <= WARM_TICKS) {
            HiveDancer.warm(this.ticks - 1);
        }
        if (mood != this.mood) {
            if (near) {
                this.react(hive, viewer, mood);
            }
            this.mood = mood;
        }
        this.followCrown(hive, near);
        Player climber = this.climber(hive);
        for (int i = 0; i < this.seats.length; i++) {
            this.seats[i].tick(hive, i, mood, beats, this.ticks, climber);
        }
        this.hiss(viewer, climber);
        if (near) {
            this.play(hive, viewer, mood, beats);
            HordeClientState.hiveTakesOver(this.heard * this.lamp * (ARENA_LIGHT + BEAT_LIGHT * (mood.silent() ? 0.0F : pulse(beats))));
        }
    }

    private void followCrown(AntzillaHiveEntity hive, boolean near) {
        this.lampO = this.lamp;
        this.lamp = Mth.lerp(0.18F, this.lamp, hive.mood().lamp());
        this.crownO = this.crown;
        this.crown = hive.crowned() ? Math.min(1.0F, this.crown + 0.05F) : 0.0F;
        if (this.crowned && !hive.crowned()) {
            this.crownO = 0.0F;
            if (near) {
                this.shatter(hive);
            }
        }
        this.crowned = hive.crowned();
    }

    private void shatter(AntzillaHiveEntity hive) {
        Block amber = BuiltInRegistries.BLOCK.getValue(Antarchy.id("crystallized_amber"));
        BlockParticleOption shard = new BlockParticleOption(ParticleTypes.BLOCK, amber.defaultBlockState());
        for (int i = 0; i < SHARDS; i++) {
            double drop = this.random.nextDouble() * HiveCrown.LENGTH;
            double spread = HiveCrown.radius(drop) * 2.0D;
            hive.level().addAlwaysVisibleParticle(shard, true, hive.getX() + (this.random.nextDouble() - 0.5D) * spread,
                    hive.getY() + hive.height() - drop, hive.getZ() + (this.random.nextDouble() - 0.5D) * spread, 0.0D, -0.1D, 0.0D);
        }
        hive.level().playLocalSound(hive.getX(), hive.getY() + 12.0D, hive.getZ(), BlockSounds.vanilla("block.amethyst_cluster.break"), SoundSource.HOSTILE, 5.0F, 0.5F, false);
    }

    @Nullable
    private Player climber(AntzillaHiveEntity hive) {
        if (!this.mood.out()) {
            return null;
        }
        Player nearest = null;
        double closest = Double.MAX_VALUE;
        Player viewer = Minecraft.getInstance().player;
        for (Player player : hive.level().players()) {
            double distance = viewer == null ? 0.0D : player.distanceToSqr(viewer);
            if (distance < closest && hive.climbing(player)) {
                closest = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    private void hiss(@Nullable Player viewer, @Nullable Player climber) {
        if (climber == null) {
            this.hissed = false;
        } else if (!this.hissed && viewer != null && climber.distanceTo(viewer) < HEARD) {
            this.hissed = true;
            for (int i = 0; i < 3; i++) {
                climber.level().playLocalSound(climber.getX() + this.random.nextGaussian() * 5.0D, climber.getY(), climber.getZ() + this.random.nextGaussian() * 5.0D,
                        SoundEvents.SPIDER_HURT, SoundSource.HOSTILE, 1.3F, 0.5F + i * 0.08F, false);
            }
        }
    }

    private void react(AntzillaHiveEntity hive, Player viewer, HiveMood mood) {
        switch (mood) {
            case PEEKING -> this.cry(viewer, AntarchySoundEvents.CAVARYN_HIVE_STIR.get(), 0.8F);
            case CHEERING -> this.cry(viewer, AntarchySoundEvents.CAVARYN_HIVE_ANSWER.get(), 1.0F);
            case FLED -> this.cry(viewer, AntarchySoundEvents.CAVARYN_HIVE_RETREAT.get(), 1.0F);
            case COWERING, HIDING -> {
                for (int i = 0; i < 4; i++) {
                    this.fromSeat(hive, SoundEvents.SILVERFISH_HURT, 1.6F, 0.5F + this.random.nextFloat() * 0.2F);
                }
            }
            default -> {
            }
        }
    }

    private void cry(Player viewer, SoundEvent sound, float volume) {
        if (this.ticks - this.lastCry >= CRY_COOLDOWN) {
            this.lastCry = this.ticks;
            viewer.level().playLocalSound(viewer.getX(), viewer.getY(), viewer.getZ(), sound, SoundSource.HOSTILE, volume, 0.95F + this.random.nextFloat() * 0.1F, false);
        }
    }

    private void fromSeat(AntzillaHiveEntity hive, SoundEvent sound, float volume, float pitch) {
        HiveSeats.Seat seat = HiveSeats.ALL.get(this.random.nextInt(HiveSeats.ALL.size()));
        hive.level().playLocalSound(hive.getX() + seat.x(), hive.getY() + HiveShape.SHELF_HEIGHT, hive.getZ() + seat.z(), sound, SoundSource.HOSTILE, volume, pitch, false);
    }

    private void play(AntzillaHiveEntity hive, Player viewer, HiveMood mood, double beats) {
        long beat = Mth.lfloor(beats + 1.0E-4D);
        boolean started = beat != this.lastBeat;
        boolean off = !started && !this.offBeat && Mth.frac(beats) >= 0.5D;
        if (started) {
            this.lastBeat = beat;
            this.offBeat = false;
        }
        if (off) {
            this.offBeat = true;
        }
        if (mood.silent() || !hive.crowned() || !started && !off) {
            return;
        }
        if (off) {
            if (mood == HiveMood.STAMPING) {
                this.stamp(hive);
            }
            return;
        }
        HordeClientState.hiveBeat();
        SoundEvent sound = FissionHeartPulse.beat();
        if (sound != null) {
            viewer.level().playLocalSound(viewer.getX(), viewer.getY() + 8.0D, viewer.getZ(), sound, SoundSource.HOSTILE, 0.55F * this.heard, beat % 2 == 0 ? 0.8F : 0.9F, false);
        }
        if (mood == HiveMood.STAMPING || mood == HiveMood.CHEERING) {
            this.stamp(hive);
        } else if (mood == HiveMood.DANCING) {
            this.fromSeat(hive, SoundEvents.SPIDER_STEP, 2.5F, 0.6F);
            if (beat % 4 == 0) {
                this.fromSeat(hive, SoundEvents.SILVERFISH_AMBIENT, 2.0F, 0.6F + this.random.nextFloat() * 0.3F);
            }
        }
    }

    private void stamp(AntzillaHiveEntity hive) {
        this.fromSeat(hive, SoundEvents.RAVAGER_STEP, 3.0F, 0.6F + this.random.nextFloat() * 0.1F);
        this.fromSeat(hive, SoundEvents.RAVAGER_STEP, 3.0F, 0.75F + this.random.nextFloat() * 0.1F);
    }

    private static int lightAt(Level level, double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y, z);
        return LightCoordsUtil.pack(Math.max(DARKEST, level.getBrightness(LightLayer.BLOCK, at)), level.getBrightness(LightLayer.SKY, at));
    }

    static final class Seat {
        final HiveSeats.Seat place;
        private final float facing;
        private final double mouthX;
        private final double mouthZ;
        private float out;
        private float outO;
        private float y;
        private float yO;
        private float yaw;
        private float yawO;
        private int light = LightCoordsUtil.pack(DARKEST, 0);
        private int waited;
        private boolean wasOut;
        private float sunk;
        private float sunkO;
        private boolean ducking;
        private String clip = "idle";
        private String before = "idle";
        private int changedAt = -BLEND_TICKS;
        private int heavedAt;

        private Seat(HiveSeats.Seat place) {
            this.place = place;
            this.facing = (float) (Math.toDegrees(place.angle()) + 180.0D + (place.kind().digs() ? 0.0D : (place.chance() - 0.5D) * 30.0D));
            this.mouthX = Math.sin(HiveShape.mouthAngle(place.mouth()));
            this.mouthZ = Math.cos(HiveShape.mouthAngle(place.mouth()));
            this.yaw = this.facing;
            this.yawO = this.facing;
            this.y = HiveShape.SHELF_HEIGHT;
            this.yO = this.y;
        }

        private void arrive() {
            this.out = 1.0F;
            this.outO = 1.0F;
            this.y = HiveShape.floor(this.place.x(), this.place.z());
            this.yO = this.y;
            this.wasOut = true;
        }

        boolean shown() {
            return this.present() && (this.sunk < 1.0F || this.sunkO < 1.0F);
        }

        private boolean present() {
            return this.out > 0.0F || this.outO > 0.0F;
        }

        int light() {
            return this.light;
        }

        double x(float share) {
            return this.place.kind().digs() ? this.place.x() : along(share, this.mouthX, this.place.x());
        }

        double z(float share) {
            return this.place.kind().digs() ? this.place.z() : along(share, this.mouthZ, this.place.z());
        }

        private static double along(float share, double mouth, double seat) {
            return share < THROUGH_MOUTH ? mouth * Mth.lerp(share / THROUGH_MOUTH, MOUTH_INSIDE, MOUTH_EDGE)
                    : Mth.lerp((share - THROUGH_MOUTH) / (1.0F - THROUGH_MOUTH), mouth * MOUTH_EDGE, seat);
        }

        float share(float partialTick) {
            return Mth.lerp(partialTick, this.outO, this.out);
        }

        float sunk(float partialTick) {
            return Mth.lerp(partialTick, this.sunkO, this.sunk);
        }

        float y(float partialTick) {
            return Mth.lerp(partialTick, this.yO, this.y);
        }

        float yaw(float partialTick) {
            return Mth.rotLerp(partialTick, this.yawO, this.yaw);
        }

        HiveDancer.Pose pose(HiveDancer dancer, double beat, double ticks) {
            float blend = (float) Math.clamp((ticks - this.changedAt) / BLEND_TICKS, 0.0D, 1.0D);
            return new HiveDancer.Pose(this.moves(dancer, this.clip), this.moves(dancer, this.before), blend,
                    this.beat(this.clip, beat, ticks), this.beat(this.before, beat, ticks));
        }

        private HiveDancer.Clip moves(HiveDancer dancer, String clip) {
            HiveDancer fighter = clip.equals(HEAVE) ? HiveDancer.of(this.place.kind().model(), BEETLE_MOVES) : dancer;
            return fighter == null ? dancer.clip("still") : fighter.clip(clip);
        }

        private double beat(String clip, double beat, double ticks) {
            if (clip.equals(HEAVE)) {
                return Math.min(HEAVE_LAST, (ticks - this.heavedAt) / 20.0D);
            }
            boolean loose = clip.equals("cheer") || clip.equals("idle") || clip.equals("scuttle");
            return beat - this.place.chance() * (loose ? 1.0D : 0.06D);
        }

        private void tick(AntzillaHiveEntity hive, int index, HiveMood mood, double beats, int ticks, @Nullable Player climber) {
            this.outO = this.out;
            this.yO = this.y;
            this.yawO = this.yaw;
            if (hive.empty(index)) {
                this.out = 0.0F;
                this.outO = 0.0F;
                this.surface();
                return;
            }
            boolean wanted = mood.out();
            this.waited = wanted == this.wasOut ? 0 : this.waited + 1;
            if (this.waited > this.place.chance() * STAGGER_TICKS) {
                this.wasOut = wanted;
            }
            this.out = Mth.approach(this.out, this.wasOut ? 1.0F : 0.0F, this.place.kind().digs() ? this.wasOut ? DIG_UP_SPEED : DIG_DOWN_SPEED : this.wasOut ? WALK_SPEED : RUN_SPEED);
            if (!this.present()) {
                this.surface();
                return;
            }
            double x = this.x(this.out);
            double z = this.z(this.out);
            int floor = x * x + z * z >= MOUTH_EDGE * MOUTH_EDGE ? HiveShape.SHELF_HEIGHT : HiveShape.floor(x, z);
            this.y = this.outO <= 0.0F ? floor : Mth.lerp(0.45F, this.y, floor);
            if (this.outO <= 0.0F) {
                this.yO = this.y;
            }
            if (Math.floorMod(ticks + index, LIGHT_EVERY) == 0 || this.outO <= 0.0F) {
                this.light = lightAt(hive.level(), hive.getX() + x, hive.getY() + floor + 1.0D, hive.getZ() + z);
            }
            this.duck(hive, mood, hive.getX() + x, hive.getY() + this.y, hive.getZ() + z);
            boolean walking = this.out != this.outO;
            boolean digging = walking && this.place.kind().digs();
            if (digging) {
                this.throwDirt(hive, hive.getX() + x, hive.getY() + floor, hive.getZ() + z);
            }
            boolean angry = climber != null && !walking && climber.distanceToSqr(hive.getX() + x, hive.getY() + floor, hive.getZ() + z) < HACKLES * HACKLES;
            float toward = this.facing;
            if (walking && !digging) {
                toward = (float) Math.toDegrees(Math.atan2(x - this.x(this.outO), z - this.z(this.outO)));
            } else if (angry) {
                toward = (float) Math.toDegrees(Math.atan2(climber.getX() - hive.getX() - x, climber.getZ() - hive.getZ() - z));
            }
            this.yaw = Mth.rotLerp(TURN, this.yaw, toward);
            int heave = hive.sinceHeave(index);
            boolean heaving = heave >= 0 && heave < HEAVE_TICKS && !walking && !this.ducking;
            if (heaving) {
                this.heavedAt = ticks - heave;
            }
            this.perform(heaving ? HEAVE : this.ducking ? "cower" : walking ? "scuttle" : angry ? "rear" : this.act(mood, beats), ticks);
        }

        private void surface() {
            this.sunk = 0.0F;
            this.sunkO = 0.0F;
            this.ducking = false;
        }

        private void duck(AntzillaHiveEntity hive, HiveMood mood, double x, double y, double z) {
            Level level = hive.level();
            boolean crowded = level.getNearestPlayer(x, y, z, this.place.shy() + (this.ducking ? HiveSeats.CALM_MARGIN : 0.0D), false) != null;
            this.ducking = crowded || this.ducking && !mood.out();
            this.sunkO = this.sunk;
            this.sunk = Mth.approach(this.sunk, this.ducking ? 1.0F : 0.0F, this.ducking ? DUCK_SPEED : RISE_SPEED);
            if (this.sunk == this.sunkO) {
                return;
            }
            BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState());
            double spread = this.place.kind().reach() * this.place.kind().scale() * 0.25D;
            for (int i = 0; i < DUCK_DIRT; i++) {
                level.addParticle(dirt, x + level.getRandom().nextGaussian() * spread, y + 0.2D, z + level.getRandom().nextGaussian() * spread, 0.0D, 0.2D, 0.0D);
            }
            if ((this.sunkO <= 0.0F || this.sunkO >= 1.0F) && this.place.chance() < DUCK_HEARD) {
                level.playLocalSound(x, y, z, BlockSounds.vanilla("block.rooted_dirt.break"), SoundSource.HOSTILE, 1.0F, 0.6F + this.place.chance(), false);
            }
        }

        private void throwDirt(AntzillaHiveEntity hive, double x, double y, double z) {
            Level level = hive.level();
            BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, AntarchyObjects.CHITIN_BLOCK.get().defaultBlockState());
            for (int i = 0; i < DIRT; i++) {
                level.addParticle(dirt, x + level.getRandom().nextGaussian() * 1.5D, y + 0.2D, z + level.getRandom().nextGaussian() * 1.5D, 0.0D, 0.25D, 0.0D);
            }
            if (this.outO <= 0.0F || this.outO >= 1.0F) {
                level.playLocalSound(x, y, z, SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 2.5F, 0.8F, false);
            }
        }

        private void perform(String clip, int ticks) {
            if (!clip.equals(this.clip)) {
                this.before = this.clip;
                this.clip = clip;
                this.changedAt = ticks;
            }
        }

        private String act(HiveMood mood, double beats) {
            return switch (mood) {
                case DANCING -> DANCES[Math.floorMod(Mth.floor(beats / BEATS_PER_DANCE) + this.place.row(), DANCES.length)];
                case STAMPING -> "stamp";
                case CHEERING -> "cheer";
                case HUSHED, STOPPED -> "still";
                case COWERING -> "cower";
                default -> "idle";
            };
        }
    }
}
