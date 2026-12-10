package com.sqc.nuclearsq.compat.gui;

/** 1.21 DeltaTracker: the frame's partial tick */
public final class DeltaTracker {
    private final float partial;
    public DeltaTracker(float partial) { this.partial = partial; }
    public float getGameTimeDeltaPartialTick(boolean ignoreFreeze) { return partial; }
    public float getGameTimeDeltaTicks() { return partial; }
    public float getRealtimeDeltaTicks() { return partial; }
}
