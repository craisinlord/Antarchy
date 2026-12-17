package com.craisinlord.antarchy.content.client.vfx;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer.Blade;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer.Look;
import com.craisinlord.antarchy.content.client.vfx.BladeStreakLayer.Swing;
import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.antarchy.content.entity.MolevoreEntity;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaAction;
import com.craisinlord.antarchy.content.entity.antzilla.AntzillaEntity;
import com.craisinlord.antarchy.content.entity.basilisk.BasiliskEntity;
import com.craisinlord.antarchy.content.entity.brutalfly.BrutalflyEntity;
import com.craisinlord.antarchy.content.entity.emperor.EmperorAction;
import com.craisinlord.antarchy.content.entity.emperor.EmperorSkin;
import com.craisinlord.antarchy.content.entity.mantis.MantisAction;
import com.craisinlord.antarchy.content.entity.mantis.MantisPath;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.geckolib.renderer.base.GeoRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

public final class BladeStreaks {
    private static final double SHORT = 0.15D;
    private static final double BLADE = 0.17D;
    private static final double LONG = 0.2D;
    private static final double BIG_SWING_FROM = 17.0D;
    private static final double BIG_SWING_TO = BIG_SWING_FROM + MantisPath.SWING_TICKS;
    private static final Identifier GLIMMER = texture("glimmer");

    private BladeStreaks() {
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<AlphaMantisEntity, R> alphaMantis(GeoRenderer<AlphaMantisEntity, Void, R> renderer) {
        Look<AlphaMantisEntity> blade = look("alpha_mantis_blade");
        Look<AlphaMantisEntity> wing = look("alpha_mantis_wing");
        return new BladeStreakLayer<>(renderer,
                new Blade<>("right_razor2", at(-43.0F, 96.0F, 8.0F), at(-100.0F, 96.0F, 8.0F), BLADE, blade,
                        either(clip("extra.slash", 9.4D, 14.2D), (alpha, partialTick) -> alpha.action() == MantisAction.BIG_SWING
                                && within(alpha.actionTick(partialTick), BIG_SWING_FROM, BIG_SWING_TO))),
                new Blade<>("left_razor2", at(43.0F, 96.0F, 8.0F), at(100.0F, 96.0F, 8.0F), BLADE, blade,
                        either(clip("extra.slash", 13.8D, 18.6D), clip("extra.flying_cut", 13.8D, 18.0D))),
                new Blade<>("right_wing", at(-4.5F, 33.0F, 94.0F), at(-4.5F, 33.0F, 40.0F), LONG, wing,
                        clip("extra.wing_slice_right", 22.4D, 25.6D)),
                new Blade<>("left_wing", at(4.5F, 33.0F, 94.0F), at(4.5F, 33.0F, 40.0F), LONG, wing,
                        clip("extra.wing_slice_left", 22.4D, 25.6D)));
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<MantisEntity, R> mantis(GeoRenderer<MantisEntity, Void, R> renderer) {
        return new BladeStreakLayer<>(renderer,
                new Blade<>("right_razor2", at(-17.0F, 27.0F, -16.75F), at(-34.0F, 30.0F, -16.75F), SHORT, look("mantis_claw"),
                        clip("extra.lunge", 23.8D, 28.0D)),
                new Blade<>("left_razor2", at(17.0F, 27.0F, -16.75F), at(34.0F, 30.0F, -16.75F), SHORT, look("mantis_claw"),
                        clip("extra.lunge", 23.8D, 28.0D)));
    }

    private static <T extends MantisEntity> Swing<T> clip(String clip, double from, double to) {
        return (mantis, partialTick) -> within(mantis.clipTick(clip), from, to);
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<EmperorScorpionEntity, R> emperor(GeoRenderer<EmperorScorpionEntity, Void, R> renderer) {
        Identifier shell = texture("emperor_claw");
        Identifier moltedShell = texture("emperor_claw_molted");
        Look<EmperorScorpionEntity> claw = look(emperor -> emperor.skin() == EmperorSkin.MOLTED ? moltedShell : shell);
        return new BladeStreakLayer<>(renderer,
                new Blade<>("tail2", at(0.0F, 38.0F, 108.0F), at(0.0F, 34.0F, 84.0F), LONG, look("emperor_tail"),
                        emperor(EmperorAction.TAIL_DUEL, false, 4.1D, 4.8D)),
                new Blade<>("right_claw", at(-91.0F, 13.0F, -24.0F), at(-72.0F, 13.0F, -24.0F), BLADE, claw,
                        either(emperor(EmperorAction.SNAP, true, 1.66D, 1.78D), emperor(EmperorAction.SNAP, true, 4.16D, 4.28D))),
                new Blade<>("left_claw", at(91.0F, 13.0F, -24.0F), at(72.0F, 13.0F, -24.0F), BLADE, claw,
                        emperor(EmperorAction.SNAP, true, 2.91D, 3.03D)));
    }

    private static Swing<EmperorScorpionEntity> emperor(EmperorAction action, boolean onCeiling, double from, double to) {
        return (emperor, partialTick) -> emperor.action() == action
                && within(emperor.actionTime(BossClock.renderTime(partialTick)), from, to)
                && (!onCeiling || GravityApi.getGravityDirection(emperor) != GravityDirection.DOWN);
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<BrutalflyEntity, R> brutalfly(GeoRenderer<BrutalflyEntity, Void, R> renderer) {
        Identifier wing = texture("brutalfly_wing");
        Identifier moltedWing = texture("brutalfly_wing_molted");
        return new BladeStreakLayer<>(renderer,
                new Blade<>("left_wing", at(158.0F, 52.0F, -22.0F), at(129.0F, 52.0F, -22.0F), LONG,
                        look(brutalfly -> brutalfly.molted() ? moltedWing : wing),
                        (brutalfly, partialTick) -> brutalfly.isSlicing()));
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<AntzillaEntity, R> antzilla(GeoRenderer<AntzillaEntity, Void, R> renderer) {
        return new BladeStreakLayer<>(renderer,
                new Blade<>("right_arm3", at(-212.0F, 131.0F, -32.0F), at(-164.0F, 131.0F, -32.0F), BLADE, look("antzilla_pincer"),
                        scissors(1.64D, 1.96D)),
                new Blade<>("left_arm3", at(212.0F, 131.0F, -32.0F), at(164.0F, 131.0F, -32.0F), BLADE, look("antzilla_pincer"),
                        scissors(3.04D, 3.36D)));
    }

    private static Swing<AntzillaEntity> scissors(double from, double to) {
        return (antzilla, partialTick) -> antzilla.action() == AntzillaAction.SCISSORS
                && within(antzilla.actionTime(BossClock.renderTime(partialTick)), from, to)
                && AntarchySettings.antzillaParticleScale() > 0.0D;
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<MolevoreEntity, R> molevore(GeoRenderer<MolevoreEntity, Void, R> renderer) {
        return new BladeStreakLayer<>(renderer,
                new Blade<>("right_arm", at(-21.0F, 0.1F, -31.0F), at(-6.0F, 0.1F, -31.0F), SHORT, look("molevore_claw"),
                        (molevore, partialTick) -> within(molevore.swipeTick(), 17.0D, 19.8D)),
                new Blade<>("left_arm", at(21.0F, 0.1F, -31.0F), at(6.0F, 0.1F, -31.0F), SHORT, look("molevore_claw"),
                        (molevore, partialTick) -> within(molevore.swipeTick(), 23.0D, 25.6D)));
    }

    public static <R extends LivingEntityRenderState> BladeStreakLayer<BasiliskEntity, R> basilisk(GeoRenderer<BasiliskEntity, Void, R> renderer) {
        return new BladeStreakLayer<>(renderer,
                new Blade<>("tail_5", at(0.0F, 7.0F, 118.0F), at(0.0F, 7.0F, 99.0F), LONG, look("basilisk_tail"),
                        (basilisk, partialTick) -> within(basilisk.sweepTick(), 25.4D, 33.4D)));
    }

    private static <T> Swing<T> either(Swing<T> first, Swing<T> second) {
        return (mob, partialTick) -> first.isOn(mob, partialTick) || second.isOn(mob, partialTick);
    }

    private static boolean within(double time, double from, double to) {
        return time >= from && time <= to;
    }

    private static Vector3f at(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    private static <T extends LivingEntity> Look<T> look(String name) {
        Identifier texture = texture(name);
        return look(mob -> texture);
    }

    private static <T extends LivingEntity> Look<T> look(Look<T> own) {
        return mob -> GlimmerEchoes.isGlimmerEcho(mob) ? GLIMMER : own.texture(mob);
    }

    private static Identifier texture(String name) {
        return Antarchy.id("textures/entity/streak/" + name + ".png");
    }
}
