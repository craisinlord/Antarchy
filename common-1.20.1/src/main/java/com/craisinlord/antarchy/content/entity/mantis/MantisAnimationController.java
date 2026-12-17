package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;

public final class MantisAnimationController extends AnimationController<MantisEntity> {
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final MantisAction.Cut STAND = MantisAction.Cut.loop("idle", 40.0D);
    private static final MantisAction.Cut WALK = MantisAction.Cut.stride("walk", 40.0D);
    private static final MantisAction.Cut SMALL_WALK = MantisAction.Cut.stride("walk", 20.0D);
    private static final MantisAction.Cut FALL_DEAD = MantisAction.Cut.play("death");
    private static final int EVERYDAY_BLEND_TICKS = 3;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private MantisAction.Cut cut;
    private MantisAction action = MantisAction.NONE;
    private double cutTick;
    private double cutSince;
    private double changedAt;
    private double phase;
    private double phaseFrom;
    private double clipTick = -1.0D;
    private int changes;

    public MantisAnimationController(MantisEntity mantis, AnimationStateHandler<MantisEntity> everyday) {
        super(mantis, "main_controller", EVERYDAY_BLEND_TICKS, state -> choose(state, everyday));
    }

    public double clipTick(String clip) {
        return this.cut != null && this.cut.clip().equals(clip) ? this.clipTick : -1.0D;
    }

    private static PlayState choose(AnimationState<MantisEntity> state, AnimationStateHandler<MantisEntity> everyday) {
        MantisAnimationController controller = (MantisAnimationController) state.<MantisEntity>getController();
        MantisAction.Cut cut = controller.cut;
        if (cut == null) {
            controller.transitionLength(EVERYDAY_BLEND_TICKS);
            return everyday.handle(state);
        }
        controller.transitionLength(controller.blends() ? controller.action.blendTicks() : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.changes > 1 && this.cutSince < this.action.blendTicks() * 2.0D;
    }

    @Nullable
    private MantisAction.Cut everyday() {
        if (this.animatable.walksUpright()) {
            return this.animatable.motion().striding() ? WALK : STAND;
        }
        if (this.animatable.fallsDead()) {
            return FALL_DEAD;
        }
        return this.animatable.walks() ? SMALL_WALK : null;
    }

    @Override
    public void process(CoreGeoModel<MantisEntity> model, AnimationState<MantisEntity> state, Map<String, CoreGeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        float partialTick = state.getPartialTick();
        double now = BossClock.renderTime(partialTick);
        MantisAction.Cut before = this.cut;
        this.action = this.animatable.action();
        this.phase = this.animatable.motion().phase(partialTick);
        if (this.action == MantisAction.NONE) {
            this.cut = this.everyday();
            this.cutTick = this.cut == FALL_DEAD ? this.animatable.deathTime + partialTick : now;
        } else {
            this.cutTick = now - this.animatable.actionStart();
            this.cut = this.action.cut();
        }
        if (!Objects.equals(before, this.cut)) {
            this.changedAt = now;
            this.phaseFrom = this.phase;
            this.changes++;
        }
        this.cutSince = now - this.changedAt;
        if (this.changes > 1 && this.cutSince < this.action.blendTicks()) {
            this.phaseFrom = this.phase;
        }
        this.clipTick = -1.0D;
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        if (this.cut.loopLength() > 0.0D) {
            double since = this.cut.strides() ? this.phase - this.phaseFrom : Math.max(0.0D, this.cutSince - (this.changes > 1 ? this.action.blendTicks() : 0));
            this.clipTick = Mth.clamp(Mth.positiveModulo(since, this.cut.loopLength()), 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
            return this.clipTick;
        }
        double time = Math.max(0.0D, this.cutTick);
        if (this.blends()) {
            int blend = this.action.blendTicks();
            time = time < blend * 2.0D ? Math.max(0.0D, (time - blend) * 2.0D) : time;
        }
        this.clipTick = Mth.clamp(time, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
        return this.clipTick;
    }
}
