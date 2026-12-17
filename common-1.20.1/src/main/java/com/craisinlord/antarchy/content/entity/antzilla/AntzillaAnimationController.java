package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.BossClock;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.state.BoneSnapshot;

public final class AntzillaAnimationController extends AnimationController<AntzillaEntity> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final int BLEND_TICKS = 4;
    private static final double BLEND_SECONDS = BLEND_TICKS / 20.0D;
    private static final double LAST_FRAME_MARGIN = 0.01D;
    private static final float WALKING_SPEED = 0.02F;

    @Nullable
    private AntzillaAction.Cut cut;
    private double time;

    public AntzillaAnimationController(AntzillaEntity antzilla) {
        super(antzilla, "main", BLEND_TICKS, AntzillaAnimationController::choose);
    }

    private static PlayState choose(AnimationState<AntzillaEntity> state) {
        AntzillaAnimationController controller = (AntzillaAnimationController) state.<AntzillaEntity>getController();
        AntzillaAction.Cut cut = controller.cut;
        if (cut == null || cut.clip() == null) {
            controller.transitionLength(BLEND_TICKS);
            return state.setAndContinue(state.getAnimatable().walkAnimation.speed() > WALKING_SPEED ? WALK : IDLE);
        }
        controller.transitionLength(controller.blends() ? BLEND_TICKS : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.cut != null && this.cut.loop() <= 0.0D && this.cut.rate() > 0.0D && this.time - this.cut.from() < BLEND_SECONDS * 2.0D;
    }

    @Override
    public void process(CoreGeoModel<AntzillaEntity> model, AnimationState<AntzillaEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        AntzillaAction action = this.animatable.action();
        this.time = this.animatable.actionTime(BossClock.renderTime(state.getPartialTick()));
        this.cut = action == AntzillaAction.NONE ? null : action.cutAt(this.time);
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.cut.clip() == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double clip = this.cut.clipTime(this.time);
        if (this.blends()) {
            double first = this.cut.clipTime(this.cut.from());
            clip = first + Math.max(0.0D, (clip - first - BLEND_SECONDS) * 2.0D);
        }
        return Mth.clamp(clip * 20.0D, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
