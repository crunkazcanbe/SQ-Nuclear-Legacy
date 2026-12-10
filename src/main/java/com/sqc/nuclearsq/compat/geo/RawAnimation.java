package com.sqc.nuclearsq.compat.geo;

import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.builder.ILoopType;

/** GeckoLib 4 RawAnimation over a GeckoLib 3 AnimationBuilder */
public final class RawAnimation {
    final AnimationBuilder builder = new AnimationBuilder();
    private RawAnimation() {}
    public static RawAnimation begin() { return new RawAnimation(); }
    public RawAnimation thenLoop(String n) { builder.addAnimation(n, ILoopType.EDefaultLoopTypes.LOOP); return this; }
    public RawAnimation thenPlay(String n) { builder.addAnimation(n, ILoopType.EDefaultLoopTypes.PLAY_ONCE); return this; }
    public RawAnimation thenPlayAndHold(String n) { builder.addAnimation(n, ILoopType.EDefaultLoopTypes.HOLD_ON_LAST_FRAME); return this; }
    public AnimationBuilder builder() { return builder; }
}
