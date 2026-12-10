package com.sqc.nuclearsq.compat.sable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** Sable (moving sub-levels) does not exist on 1.12: the original's "Sable not installed" behaviour */
public final class SableCompat {
    private SableCompat() {}
    public static final String SABLE_ID = "sable";
    public static boolean isOnSubLevel(World level, BlockPos pos) { return false; }
    public static Vec3d toWorld(World level, Vec3d pos) { return pos; }
    public static BlockPos toWorld(World level, BlockPos pos) { return pos; }
    public static double distSqr(World level, Vec3d a, Vec3d b) { return a.squareDistanceTo(b); }
    public static double distSqr(World level, BlockPos a, BlockPos b) { return a.distanceSq(b); }
    public static <T extends net.minecraft.entity.Entity> List<T> entitiesIn(World level, Class<T> type, net.minecraft.util.math.AxisAlignedBB box,
                                                                            java.util.function.Predicate<? super T> filter) {
        return level.getEntitiesWithinAABB(type, box, filter::test);
    }
    public static boolean hasPhysics() { return false; }
    public static double distanceSq(World level, BlockPos a, BlockPos b) { return a.distanceSq(b); }
    public static double distanceSq(World level, Vec3d a, Vec3d b) { return a.squareDistanceTo(b); }
    public static boolean makePhysical(World level, BlockPos core, java.util.Collection<BlockPos> parts, Vec3d motion) { return false; }
}
