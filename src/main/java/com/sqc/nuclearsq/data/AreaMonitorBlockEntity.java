package com.sqc.nuclearsq.data;

import com.sqc.nuclearsq.radiation.RadiationManager;
import com.sqc.nuclearsq.radiation.RadiationValues;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;

public class AreaMonitorBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public AreaMonitorBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int PERIOD = 20;
    public static final double DEFAULT_THRESHOLD = com.sqc.nuclearsq.radiation.RadiationValues.AREA_ALARM_SV_H;
    public static final double MIN_THRESHOLD = 1e-8, MAX_THRESHOLD = 1e6;

    private double rate = RadiationValues.AMBIENT_SV_H;
    private double peak = RadiationValues.AMBIENT_SV_H;
    private double threshold = DEFAULT_THRESHOLD;

    public AreaMonitorBlockEntity(BlockPos pos, IBlockState state) {
        this(DataRegistry.AREA_MONITOR_BE.get(), pos, state);
    }

    protected AreaMonitorBlockEntity(com.sqc.nuclearsq.compat.block.BlockEntityType<?> type, BlockPos pos, IBlockState state) {
        super(type, pos, state);
    }

    public double rate() {
        return rate;
    }

    public double peak() {
        return peak;
    }

    public double threshold() {
        return threshold;
    }

    public boolean alarm() {
        return rate > threshold;
    }

    public void serverTick() {
        if (world == null || world.getTotalWorldTime() % PERIOD != Math.floorMod(pos.toLong(), PERIOD)) return;
        measure();
    }

    public double measure() {
        if (!(world instanceof WorldServer sl)) return rate;
        rate = sample(sl);
        peak = Math.max(peak, rate);
        markDirty();
        updateAlarm();
        return rate;
    }

    protected double sample(WorldServer sl) {
        return RadiationManager.rateAt(sl, com.sqc.nuclearsq.compat.Vecs.atCenterOf(pos)) + RadiationValues.AMBIENT_SV_H;
    }

    public void resetPeak() {
        peak = rate;
        markDirty();
    }

    public void setThreshold(double svH) {
        threshold = Math.max(MIN_THRESHOLD, Math.min(MAX_THRESHOLD, svH));
        markDirty();
        updateAlarm();
    }

    private void updateAlarm() {
        if (world == null || world.isRemote) return;
        IBlockState st = getBlockState();
        if (st.getBlock() instanceof AreaMonitorBlock b && world.getBlockState(pos) == st) b.setAlarm(world, pos, st, alarm());
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setDouble("rate", rate);
        tag.setDouble("peak", peak);
        tag.setDouble("threshold", threshold);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasKey("rate")) rate = tag.getDouble("rate");
        if (tag.hasKey("peak")) peak = tag.getDouble("peak");
        if (tag.hasKey("threshold")) threshold = Math.max(MIN_THRESHOLD, tag.getDouble("threshold"));
    }
}
