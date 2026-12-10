package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;

/** GeckoLib 4 GeoBlockEntity on GeckoLib 3: implement the 4.x methods, the 3.x ones delegate */
public interface GeoBlockEntity extends IAnimatable {
    void registerControllers(AnimatableManager.ControllerRegistrar controllers);
    AnimatableInstanceCache getAnimatableInstanceCache();
    /** GeckoLib 4 GeoAnimatable.getTick: animation clock in ticks; NaN = GeckoLib 3 default clock (see GeoModel.getCurrentTick) */
    default double getTick(Object animatable) { return Double.NaN; }
    @Override default void registerControllers(AnimationData data) { registerControllers(new AnimatableManager.ControllerRegistrar(data)); }
    @Override default AnimationFactory getFactory() { return getAnimatableInstanceCache().factory; }
}
