package com.sqc.nuclearsq.compat;

import net.minecraft.util.math.BlockPos;

/** 1.21 SectionPos: 16x16x16 chunk sections */
public record SectionPos(int x, int y, int z) {
    public static int blockToSectionCoord(int c) { return c >> 4; }
    public static int blockToSectionCoord(double c) { return net.minecraft.util.math.MathHelper.floor(c) >> 4; }
    public static int sectionToBlockCoord(int s) { return s << 4; }
    public static int sectionToBlockCoord(int s, int off) { return (s << 4) + off; }
    public static SectionPos of(BlockPos p) { return new SectionPos(p.getX() >> 4, p.getY() >> 4, p.getZ() >> 4); }
    public static SectionPos of(int x, int y, int z) { return new SectionPos(x, y, z); }
    public static long asLong(int x, int y, int z) { return ((long) x & 0x3FFFFFL) << 42 | ((long) y & 0xFFFFFL) | ((long) z & 0x3FFFFFL) << 20; }
    public long asLong() { return asLong(x, y, z); }
    public static int x(long l) { return (int) (l << 0 >> 42); }
    public static int y(long l) { return (int) (l << 44 >> 44); }
    public static int z(long l) { return (int) (l << 22 >> 42); }
    public BlockPos origin() { return new BlockPos(x << 4, y << 4, z << 4); }
}
