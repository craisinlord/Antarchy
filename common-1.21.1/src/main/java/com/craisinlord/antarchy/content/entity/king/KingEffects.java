package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.boss.BossVfx;
import com.craisinlord.antarchy.content.entity.royal.KingEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.shake.CameraShakeSync;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class KingEffects {
    private static final float SHAKE_RADIUS = 64.0F;
    private static final double CHARGE_SCALE = 1.6D;
    private static final float ROAR_SCALE = 1.3F;
    private static final double DUST_OUT = 0.3D;
    private static final double DUST_UP = 0.08D;

    private final KingFight fight;

    KingEffects(KingFight fight) {
        this.fight = fight;
    }

    private KingEntity boss() {
        return this.fight.boss();
    }

    private ServerLevel level() {
        return this.fight.level();
    }

    void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        this.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    void shake(float strength, int ticks) {
        CameraShakeSync.sendNearby(this.level(), this.boss().position(), strength, ticks, SHAKE_RADIUS);
    }

    ParticleOptions particle(ParticleOptions normal) {
        return GlimmerEchoes.particle(this.boss(), normal);
    }

    void puff(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        this.level().sendParticles(this.particle(particle), at.x, at.y, at.z, count, spread, spread * 0.4D, spread, speed);
    }

    void crash(Vec3 at, double radius) {
        int count = Mth.ceil(radius * 5.0D);
        ParticleOptions dust = this.dust(at);
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            Vec3 point = at.add(Math.sin(angle) * radius, 0.15D * this.fight.up(), Math.cos(angle) * radius);
            this.level().sendParticles(this.particle(dust), point.x, point.y, point.z, 0,
                    Math.sin(angle) * DUST_OUT, DUST_UP * this.fight.up(), Math.cos(angle) * DUST_OUT, 1.0D);
        }
        this.puff(ParticleTypes.EXPLOSION, at, Math.max(1, (int) (radius / 4.0D)), radius * 0.35D, 0.0D);
        BossVfx.play(this.level(), dust == ParticleTypes.CLOUD ? BossVfx.KING_CLOUDBURST : BossVfx.GROUND_IMPACT, at, (float) Mth.clamp(radius * 0.08D, 0.4D, 1.0D), this.fight.up() < 0.0D);
    }

    private ParticleOptions dust(Vec3 at) {
        BlockState below = this.level().getBlockState(BlockPos.containing(at.x, at.y - 0.2D * this.fight.up(), at.z));
        if (below.isAir() || below.is(AntarchyObjects.CLOUD_BLOCK.get())) {
            return ParticleTypes.CLOUD;
        }
        return new BlockParticleOption(ParticleTypes.DUST_PILLAR, below);
    }

    void bolt(Vec3 at, boolean loud) {
        this.play(this.boss().getRandom().nextBoolean() ? BossVfx.KING_BOLT : BossVfx.KING_BOLT_ALT, at, 1.0D);
        this.thunder(at, loud);
    }

    private void thunder(Vec3 at, boolean loud) {
        this.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, at, 2.0F, 0.8F + this.boss().getRandom().nextFloat() * 0.2F);
        if (loud) {
            this.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, at, 6.0F, 0.9F + this.boss().getRandom().nextFloat() * 0.2F);
        }
    }

    void charge(KingHead head) {
        this.play(BossVfx.KING_CHARGE + name(head), this.fight.mouth(head), CHARGE_SCALE);
    }

    void burst(KingHead head, Vec3 at, double scale) {
        this.play(BossVfx.KING_BURST + name(head), at, scale);
    }

    void crackle(Vec3 at) {
        this.play(BossVfx.KING_CRACKLE, at, 1.0D);
    }

    void gather(Vec3 feet, double share) {
        this.puff(ParticleTypes.ELECTRIC_SPARK, feet.add(0.0D, 0.1D, 0.0D), 2 + Mth.floor(share * 7.0D), 0.3D + share * 0.4D, 0.05D);
    }

    void distantBolt(Vec3 at, boolean heard, boolean loud) {
        this.play(this.boss().getRandom().nextBoolean() ? BossVfx.KING_BOLT : BossVfx.KING_BOLT_ALT, at, 1.0D);
        if (heard) {
            this.thunder(at, loud);
        }
    }

    void splinters(Vec3 at, int count, double spread) {
        this.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, AntarchyObjects.ROYAL_WOOD.get().defaultBlockState()),
                at.x, at.y, at.z, count, spread, spread * 0.4D, spread, 0.15D);
    }

    void roar() {
        Vec3 mouth = this.fight.mouth(KingHead.CROWN);
        BossVfx.face(this.level(), BossVfx.look(this.boss(), BossVfx.KING_ROAR), mouth, KingFight.angleTo(Vec3.ZERO, this.fight.forward()), ROAR_SCALE);
    }

    void gust() {
        this.play(BossVfx.KING_GUST, this.boss().position(), 1.0D);
    }

    void cloudburst(Vec3 at) {
        this.play(BossVfx.KING_CLOUDBURST, at, 1.5D);
    }

    void lastLight() {
        this.play(BossVfx.KING_LAST_LIGHT, this.boss().position(), 1.0D);
    }

    private void play(String timeline, Vec3 at, double scale) {
        BossVfx.play(this.level(), BossVfx.look(this.boss(), timeline), at, (float) scale, this.fight.up() < 0.0D);
    }

    private static String name(KingHead head) {
        return head.name().toLowerCase(Locale.ROOT);
    }

    void sparks(Vec3 at, int count, double spread) {
        this.puff(ParticleTypes.ELECTRIC_SPARK, at, count, spread, 0.25D);
        this.puff(ParticleTypes.END_ROD, at, count / 3 + 1, spread * 0.6D, 0.05D);
    }

    void flames(Vec3 at, int count, double spread) {
        this.puff(ParticleTypes.FLAME, at, count, spread, 0.03D);
        this.puff(ParticleTypes.SMOKE, at, count / 2 + 1, spread, 0.02D);
    }

    void frost(Vec3 at, int count, double spread) {
        this.puff(ParticleTypes.SNOWFLAKE, at, count, spread, 0.05D);
        this.puff(ParticleTypes.ITEM_SNOWBALL, at, count / 2 + 1, spread, 0.1D);
    }

    void smoke(Vec3 at) {
        this.puff(ParticleTypes.LARGE_SMOKE, at, 6, 0.4D, 0.02D);
    }
}
