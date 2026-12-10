package com.sqc.nuclearsq.compat;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** small 1.21 helpers with no 1.12 method of the same shape */
public final class Vecs {
    private Vecs() {}
    public static Vec3d atCenterOf(BlockPos p) { return new Vec3d(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5); }
    public static Vec3d atBottomCenterOf(BlockPos p) { return new Vec3d(p.getX() + 0.5, p.getY(), p.getZ() + 0.5); }
    public static Vec3d atLowerCornerOf(BlockPos p) { return new Vec3d(p.getX(), p.getY(), p.getZ()); }
    public static BlockPos containing(double x, double y, double z) { return new BlockPos(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z)); }
    public static BlockPos containing(Vec3d v) { return containing(v.x, v.y, v.z); }
    public static double lerp(double t, double a, double b) { return a + t * (b - a); }
    public static float lerp(float t, float a, float b) { return a + t * (b - a); }
    public static ItemStack copyWithCount(ItemStack s, int n) { ItemStack c = s.copy(); c.setCount(n); return c; }
    public static float frac(float f) { return f - MathHelper.floor(f); }
    public static double frac(double d) { return d - MathHelper.floor(d); }

    /** 1.21 ItemStack.isSameItemSameComponents: same item + same data, any count */
    public static boolean sameItemSameComponents(ItemStack a, ItemStack b) {
        return ItemStack.areItemsEqual(a, b) && ItemStack.areItemStackTagsEqual(a, b);
    }
    // distanceToSqr in every shape 1.21 offers
    public static double distanceToSqr(net.minecraft.entity.Entity e, double x, double y, double z) { return e.getDistanceSq(x, y, z); }
    public static double distanceToSqr(net.minecraft.entity.Entity e, Vec3d v) { return e.getDistanceSq(v.x, v.y, v.z); }
    public static double distanceToSqr(net.minecraft.entity.Entity e, net.minecraft.entity.Entity o) { return e.getDistanceSq(o); }
    public static double distanceToSqr(Vec3d a, Vec3d b) { return a.squareDistanceTo(b); }
    public static double distanceToSqr(Vec3d a, double x, double y, double z) { return a.squareDistanceTo(x, y, z); }
    public static double distanceToSqr(net.minecraft.util.math.Vec3i a, net.minecraft.util.math.Vec3i b) { return a.distanceSq(b); }
    public static double getX(net.minecraft.entity.Entity e) { return e.posX; }
    public static double getY(net.minecraft.entity.Entity e) { return e.posY; }
    public static double getZ(net.minecraft.entity.Entity e) { return e.posZ; }

    /** level.hasChunk(cx, cz): is that chunk loaded right now */
    public static boolean hasChunk(net.minecraft.world.World w, int cx, int cz) {
        return w.getChunkProvider().getLoadedChunk(cx, cz) != null;
    }
}
