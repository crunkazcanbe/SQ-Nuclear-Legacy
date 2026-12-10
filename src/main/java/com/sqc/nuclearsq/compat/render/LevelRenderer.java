package com.sqc.nuclearsq.compat.render;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** the static 1.21 LevelRenderer helpers the original uses */
public final class LevelRenderer {
    private LevelRenderer() {}

    public static int getLightColor(IBlockAccess world, BlockPos pos) { return world.getCombinedLight(pos, 0); }

    /** 12 edges of a box as line pairs */
    public static void renderLineBox(PoseStack ps, VertexConsumer vc, AxisAlignedBB b, float r, float g, float bl, float a) {
        renderLineBox(ps, vc, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, r, g, bl, a);
    }
    public static void renderLineBox(PoseStack ps, VertexConsumer vc, double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float bl, float a) {
        PoseStack.Pose p = ps.last();
        double[] xs = {x1, x2}, ys = {y1, y2}, zs = {z1, z2};
        for (double y : ys) for (double z : zs) line(p, vc, x1, y, z, x2, y, z, r, g, bl, a, 1, 0, 0);
        for (double x : xs) for (double z : zs) line(p, vc, x, y1, z, x, y2, z, r, g, bl, a, 0, 1, 0);
        for (double x : xs) for (double y : ys) line(p, vc, x, y, z1, x, y, z2, r, g, bl, a, 0, 0, 1);
    }
    private static void line(PoseStack.Pose p, VertexConsumer vc, double ax, double ay, double az, double bx, double by, double bz,
                             float r, float g, float b, float a, float nx, float ny, float nz) {
        vc.addVertex(p, (float) ax, (float) ay, (float) az).setColor(r, g, b, a).setNormal(p, nx, ny, nz);
        vc.addVertex(p, (float) bx, (float) by, (float) bz).setColor(r, g, b, a).setNormal(p, nx, ny, nz);
    }
}
