package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;

/** GeckoLib 4 AnimationState passed to controller handlers / setCustomAnimations */
public final class AnimationState<T extends IAnimatable> {
    private final T animatable; private final float partialTick; AnimationController<T> controller;
    AnimationState(T animatable, float partialTick, AnimationController<T> c) { this.animatable = animatable; this.partialTick = partialTick; this.controller = c; }
    public static <T extends IAnimatable> AnimationState<T> of(T animatable, float partialTick) { return new AnimationState<>(animatable, partialTick, null); }
    public T getAnimatable() { return animatable; }
    public float getPartialTick() { return partialTick; }
    public AnimationController<T> getController() { return controller; }
    public PlayState setAndContinue(RawAnimation a) { controller.setAnimation(a); return PlayState.CONTINUE; }
}
