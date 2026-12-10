package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;

/** GeckoLib 4 controller (state -> PlayState handler taking AnimationState) on GeckoLib 3 */
public class AnimationController<T extends IAnimatable> extends software.bernie.geckolib3.core.controller.AnimationController<T> {
    @FunctionalInterface
    public interface AnimationStateHandler<A extends IAnimatable> { PlayState handle(AnimationState<A> state); }

    private final AnimationStateHandler<T> handler;

    public AnimationController(T animatable, String name, int transitionTicks, AnimationStateHandler<T> handler) {
        super(animatable, name, transitionTicks, e -> PlayState.CONTINUE);
        this.handler = handler;
    }
    @Override
    protected PlayState testAnimationPredicate(AnimationEvent<T> e) {
        e.setController(this);
        return handler.handle(new AnimationState<>(e.getAnimatable(), e.getPartialTick(), this));
    }
    public void setAnimation(RawAnimation a) { setAnimation(a.builder); }
    public void forceAnimationReset() { markNeedsReload(); }
}
