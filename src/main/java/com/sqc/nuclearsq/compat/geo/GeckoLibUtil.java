package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.IAnimatable;

public final class GeckoLibUtil {
    private GeckoLibUtil() {}
    public static AnimatableInstanceCache createInstanceCache(IAnimatable a) { return new AnimatableInstanceCache(a); }
}
