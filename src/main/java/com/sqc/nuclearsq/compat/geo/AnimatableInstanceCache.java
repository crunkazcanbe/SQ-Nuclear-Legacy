package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.manager.AnimationFactory;

/** GeckoLib 4 instance cache = GeckoLib 3 AnimationFactory */
public final class AnimatableInstanceCache {
    final AnimationFactory factory;
    AnimatableInstanceCache(IAnimatable a) { factory = new AnimationFactory(a); }
    public AnimationFactory factory() { return factory; }
}
