package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.manager.AnimationData;

public final class AnimatableManager {
    private AnimatableManager() {}
    public static final class ControllerRegistrar {
        private final AnimationData data;
        ControllerRegistrar(AnimationData d) { data = d; }
        public ControllerRegistrar add(software.bernie.geckolib3.core.controller.AnimationController<?> c) { data.addAnimationController(c); return this; }
    }
}
