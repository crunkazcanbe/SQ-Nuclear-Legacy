package com.sqc.nuclearsq.data;

import com.sqc.nuclearsq.radiation.RadiationManager;
import com.sqc.nuclearsq.radiation.RadiationValues;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;

public class AreaSensorBlockEntity extends AreaMonitorBlockEntity {
    public static final int DEFAULT_RADIUS = RadiationValues.AREA_SENSOR_RADIUS, MIN_RADIUS = 1, MAX_RADIUS = 16;
    private static final int GRID = 2;

    private int radius = DEFAULT_RADIUS;
    private double average = RadiationValues.AMBIENT_SV_H;
    private BlockPos hottest;

    public AreaSensorBlockEntity(BlockPos pos, IBlockState state) {
        super(DataRegistry.AREA_SENSOR_BE.get(), pos, state);
        hottest = pos;
    }

    public int radius() {
        return radius;
    }

    public double average() {
        return average;
    }

    public BlockPos hottest() {
        return hottest;
    }

    public void setRadius(int r) {
        radius = MathHelper.clamp(r, MIN_RADIUS, MAX_RADIUS);
        markDirty();
        measure();
    }

    @Override
    protected double sample(WorldServer sl) {
        double r2 = (double) radius * radius;
        int step = Math.max(1, (int) Math.ceil(radius / (double) GRID));
        Vec3d c = com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos);
        double max = RadiationManager.rateAt(sl, c), sum = max;
        int n = 1;
        BlockPos hot = pos;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -GRID * step; dx <= GRID * step; dx += step) {
            for (int dy = -GRID * step; dy <= GRID * step; dy += step) {
                for (int dz = -GRID * step; dz <= GRID * step; dz += step) {
                    if (dx == 0 && dy == 0 && dz == 0 || dx * dx + dy * dy + dz * dz > r2) continue;
                    p.setPos(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (!sl.isBlockLoaded(p) || com.sqc.nuclearsq.compat.M12.isSolidRender(sl.getBlockState(p), sl, p)) continue;
                    double v = RadiationManager.rateAt(sl, com.sqc.nuclearsq.compat.Vecs.atCenterOf(p));
                    sum += v;
                    n++;
                    if (v > max) {
                        max = v;
                        hot = p.toImmutable();
                    }
                }
            }
        }
        for (long l : RadiationManager.debugSources(sl, c, radius).keySet()) {
            Vec3d s = com.sqc.nuclearsq.compat.Vecs.atCenterOf(BlockPos.fromLong(l));
            Vec3d d = c.subtract(s);
            Vec3d at = d.lengthSquared() < 1 ? c : s.add(d.normalize());
            BlockPos ab = com.sqc.nuclearsq.compat.Vecs.containing(at);
            if (!ab.equals(pos) && (!sl.isBlockLoaded(ab) || com.sqc.nuclearsq.compat.M12.isSolidRender(sl.getBlockState(ab), sl, ab))) continue;
            double v = RadiationManager.rateAt(sl, at);
            if (v > max) {
                max = v;
                hot = ab;
            }
        }
        average = sum / n + RadiationValues.AMBIENT_SV_H;
        hottest = hot;
        return max + RadiationValues.AMBIENT_SV_H;
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setInteger("radius", radius);
        tag.setDouble("average", average);
        tag.setLong("hottest", hottest.toLong());
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasKey("radius")) radius = MathHelper.clamp(tag.getInteger("radius"), MIN_RADIUS, MAX_RADIUS);
        if (tag.hasKey("average")) average = tag.getDouble("average");
        if (tag.hasKey("hottest")) hottest = BlockPos.fromLong(tag.getLong("hottest"));
    }
}
