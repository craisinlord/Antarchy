package com.craisinlord.antarchy.content.entity.mantis;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class MantisAnimationController extends AnimationController<MantisEntity> {
    private static final Map<String, RawAnimation> CLIPS = new HashMap<>();
    private static final MantisAction.Cut STAND = MantisAction.Cut.loop(0.0D, "alpha.stand", 84.0D);
    private static final MantisAction.Cut WALK = MantisAction.Cut.stride(0.0D, "alpha.walk", 25.0D);
    private static final int EVERYDAY_BLEND_TICKS = 3;
    private static final double LAST_FRAME_MARGIN = 0.01D;

    @Nullable
    private MantisAction.Cut cut;
    private MantisAction action = MantisAction.NONE;
    private double cutTick;
    private double cutSince;
    private double changedAt;
    private double phase;
    private int changes;

    public MantisAnimationController(MantisEntity mantis, AnimationStateHandler<MantisEntity> everyday) {
        super(mantis, "main_controller", EVERYDAY_BLEND_TICKS, state -> choose(state, everyday));
    }

    private static PlayState choose(AnimationState<MantisEntity> state, AnimationStateHandler<MantisEntity> everyday) {
        MantisAnimationController controller = (MantisAnimationController) state.<MantisEntity>getController();
        MantisAction.Cut cut = controller.cut;
        if (cut == null) {
            controller.transitionLength(EVERYDAY_BLEND_TICKS);
            return everyday.handle(state);
        }
        controller.setAnimationSpeed(1.0D);
        controller.transitionLength(controller.blends() ? controller.action.blendTicks() : 0);
        return state.setAndContinue(CLIPS.computeIfAbsent(cut.clip(), name -> RawAnimation.begin().thenPlayAndHold(name)));
    }

    private boolean blends() {
        return this.changes > 1 && this.cutSince < this.action.blendTicks() * 2.0D;
    }

    @Override
    public void process(GeoModel<MantisEntity> model, AnimationState<MantisEntity> state, Map<String, GeoBone> bones,
                        Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        float partialTick = state.getPartialTick();
        double now = BossClock.renderTime(partialTick);
        MantisAction.Cut before = this.cut;
        this.action = this.animatable.action();
        this.phase = this.animatable.motion().phase(partialTick);
        if (this.action == MantisAction.NONE) {
            this.cut = !this.animatable.walksUpright() ? null : this.animatable.motion().striding() ? WALK : STAND;
            this.cutTick = now;
        } else {
            this.cutTick = now - this.animatable.actionStart();
            this.cut = this.action.cutAt(this.cutTick);
        }
        if (before != this.cut) {
            this.changedAt = now;
            this.changes++;
        }
        this.cutSince = now - this.changedAt;
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        double played = super.adjustTick(tick);
        if (this.cut == null || this.currentAnimation == null || this.getAnimationState() != State.RUNNING) {
            return played;
        }
        double time = this.cut.clipTick(this.cutTick, this.phase);
        if (this.blends() && this.cut.loopLength() <= 0.0D) {
            int blend = this.action.blendTicks();
            double passed = time - this.cut.clipFrom();
            time = passed < blend * 2.0D ? this.cut.clipFrom() + Math.max(0.0D, (passed - blend) * 2.0D) : time;
        }
        return Mth.clamp(time, 0.0D, this.currentAnimation.animation().length() - LAST_FRAME_MARGIN);
    }
}
