package com.sqc.nuclearsq.compat.render;

/** 1.12 has no overlay (hurt flash) texture: kept as a value only */
public final class OverlayTexture {
    private OverlayTexture() {}
    public static final int NO_OVERLAY = 0xA0000;
    public static int pack(int u, int v) { return u | v << 16; }
}
