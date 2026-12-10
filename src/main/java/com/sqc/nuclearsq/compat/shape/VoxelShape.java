package com.sqc.nuclearsq.compat.shape;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 1.21 VoxelShape as a list of boxes (block-local, 0..1); SqBlock uses it for the outline, collision and exact clicks */
public final class VoxelShape {
    final List<AxisAlignedBB> boxes;
    VoxelShape(List<AxisAlignedBB> boxes) { this.boxes = boxes; }

    public List<AxisAlignedBB> toAabbs() { return Collections.unmodifiableList(boxes); }
    public boolean isEmpty() { return boxes.isEmpty(); }

    /** one box around everything: what 1.12 shows as the selection outline */
    public AxisAlignedBB bounds() {
        if (boxes.isEmpty()) return new AxisAlignedBB(0, 0, 0, 0, 0, 0);
        AxisAlignedBB b = boxes.get(0);
        for (AxisAlignedBB x : boxes) b = b.union(x);
        return b;
    }
    public double min(EnumFacing.Axis a) { AxisAlignedBB b = bounds(); return a == EnumFacing.Axis.X ? b.minX : a == EnumFacing.Axis.Y ? b.minY : b.minZ; }
    public double max(EnumFacing.Axis a) { AxisAlignedBB b = bounds(); return a == EnumFacing.Axis.X ? b.maxX : a == EnumFacing.Axis.Y ? b.maxY : b.maxZ; }

    public VoxelShape move(double x, double y, double z) {
        List<AxisAlignedBB> out = new ArrayList<>(boxes.size());
        for (AxisAlignedBB b : boxes) out.add(b.offset(x, y, z));
        return new VoxelShape(out);
    }
    public VoxelShape optimize() { return this; }
    public void forAllBoxes(BoxConsumer c) { for (AxisAlignedBB b : boxes) c.consume(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ); }

    /** 12 edges per box (1.21 forAllEdges; shared edges of joined boxes are drawn twice) */
    public void forAllEdges(BoxConsumer c) {
        for (AxisAlignedBB b : boxes) {
            double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
            for (double y : ys) for (double z : zs) c.consume(b.minX, y, z, b.maxX, y, z);
            for (double x : xs) for (double z : zs) c.consume(x, b.minY, z, x, b.maxY, z);
            for (double x : xs) for (double y : ys) c.consume(x, y, b.minZ, x, y, b.maxZ);
        }
    }
    public interface BoxConsumer { void consume(double x1, double y1, double z1, double x2, double y2, double z2); }

    /** 1.21 clip(from, to, pos): first hit of the segment with the shape placed at pos, or null */
    public net.minecraft.util.math.RayTraceResult clip(net.minecraft.util.math.Vec3d from, net.minecraft.util.math.Vec3d to, net.minecraft.util.math.BlockPos pos) {
        net.minecraft.util.math.RayTraceResult best = null;
        double bd = Double.MAX_VALUE;
        for (AxisAlignedBB b : boxes) {
            net.minecraft.util.math.RayTraceResult r = b.offset(pos).calculateIntercept(from, to);
            if (r == null) continue;
            double d = r.hitVec.squareDistanceTo(from);
            if (d < bd) { bd = d; best = new net.minecraft.util.math.RayTraceResult(r.hitVec, r.sideHit, pos.toImmutable()); }
        }
        return best;
    }
}
