package com.sqc.nuclearsq.compat.render;

public final class LightTexture {
    private LightTexture() {}
    public static final int FULL_BRIGHT = 0xF000F0, FULL_SKY = 0xF00000, FULL_BLOCK = 0xF0;
    public static int pack(int block, int sky) { return block << 4 | sky << 20; }
    public static int block(int packed) { return (packed >> 4) & 0xF; }
    public static int sky(int packed) { return (packed >> 20) & 0xF; }
}
