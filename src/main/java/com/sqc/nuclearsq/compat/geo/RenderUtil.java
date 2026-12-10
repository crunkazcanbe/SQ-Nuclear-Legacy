package com.sqc.nuclearsq.compat.geo;

/** GeckoLib 4 RenderUtil bits */
public final class RenderUtil {
    private RenderUtil() {}
    /** client time in ticks (GeckoLib 4: Blaze3D.getTime() * 20) */
    public static double getCurrentTick() { return System.nanoTime() / 50_000_000.0; }
}
