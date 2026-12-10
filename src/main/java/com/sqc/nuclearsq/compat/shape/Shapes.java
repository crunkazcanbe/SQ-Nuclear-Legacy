package com.sqc.nuclearsq.compat.shape;

import net.minecraft.util.math.AxisAlignedBB;

import java.util.ArrayList;
import java.util.List;

public final class Shapes {
    private Shapes() {}
    private static final VoxelShape EMPTY = new VoxelShape(List.of());
    private static final VoxelShape BLOCK = new VoxelShape(List.of(new AxisAlignedBB(0, 0, 0, 1, 1, 1)));

    public static VoxelShape empty() { return EMPTY; }
    public static VoxelShape block() { return BLOCK; }
    public static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new VoxelShape(List.of(new AxisAlignedBB(x1, y1, z1, x2, y2, z2)));
    }
    public static VoxelShape create(AxisAlignedBB b) { return new VoxelShape(List.of(b)); }
    public static VoxelShape create(double x1, double y1, double z1, double x2, double y2, double z2) { return box(x1, y1, z1, x2, y2, z2); }
    public static VoxelShape or(VoxelShape first, VoxelShape... more) {
        List<AxisAlignedBB> out = new ArrayList<>(first.boxes);
        for (VoxelShape s : more) out.addAll(s.boxes);
        return new VoxelShape(out);
    }
    /** only union is ever joined in SQ Nuclear's shapes */
    public static VoxelShape join(VoxelShape a, VoxelShape b, Object op) { return or(a, b); }
    /** 1.21 Block.box: 0..16 pixel units */
    public static VoxelShape pixels(double x1, double y1, double z1, double x2, double y2, double z2) {
        return box(x1 / 16, y1 / 16, z1 / 16, x2 / 16, y2 / 16, z2 / 16);
    }
}
