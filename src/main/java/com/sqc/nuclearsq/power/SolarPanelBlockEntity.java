package com.sqc.nuclearsq.power;

import com.sqc.nuclearsq.registry.PowerRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import net.minecraftforge.energy.IEnergyStorage;

public class SolarPanelBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public SolarPanelBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int PEAK = 69;
    public static final int BUFFER_TICKS = 400;
    public static final EnumFacing[] SIDES = {EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.DOWN};

    private static final IEnergyStorage PORT = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean simulate) { return 0; }
        @Override public int extractEnergy(int max, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return 0; }
        @Override public int getMaxEnergyStored() { return 0; }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return false; }
    };

    private final int peak;
    private int timer, rate;
    protected int delivered;
    private int stored;

    public SolarPanelBlockEntity(BlockPos pos, IBlockState state) {
        this(PowerRegistry.SOLAR_PANEL_BE.get(), pos, state, PEAK);
    }

    protected SolarPanelBlockEntity(BlockEntityType<?> type, BlockPos pos, IBlockState state, int peak) {
        super(type, pos, state);
        this.peak = peak;
    }

    public IEnergyStorage port(EnumFacing side) {
        return side == EnumFacing.UP ? null : PORT;
    }

    public int peak() { return peak; }

    public int rate() { return rate; }

    public int delivered() { return delivered; }

    public int stored() { return stored; }

    public int capacity() { return peak * BUFFER_TICKS; }

    public void serverTick() {
        if (world == null) return;
        if (timer-- <= 0) {
            timer = 20;
            rate = Math.round(peak * SolarMath.factor(world, pos.up(), tracks()));
            onSecond();
            markDirty();
        }
        int offer = rate + Math.min(stored, peak);
        delivered = offer > 0 ? deliver(offer) : 0;
        stored = Math.max(0, Math.min(capacity(), stored + rate - delivered));
    }

    protected void onSecond() {}

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setInteger("fe", stored);
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = tag.getInteger("fe");
    }

    protected boolean tracks() { return false; }

    public int deliver(int amount) {
        return pushToSinks(amount, amount);
    }

    protected int pushToSinks(int amount, int limit) {
        int left = Math.min(amount, limit);
        int given = 0;
        for (EnumFacing dir : SIDES) {
            if (left <= 0) break;
            BlockPos n = pos.offset(dir);
            if (!world.isBlockLoaded(n) || world.getTileEntity(n) instanceof SolarPanelBlockEntity) continue;
            IEnergyStorage target = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, dir.getOpposite());
            if (target == null || !target.canReceive()) continue;
            int took = target.receiveEnergy(left, false);
            left -= took;
            given += took;
        }
        return given;
    }

    protected boolean hasSink() {
        for (EnumFacing dir : SIDES) {
            BlockPos n = pos.offset(dir);
            if (!world.isBlockLoaded(n) || world.getTileEntity(n) instanceof SolarPanelBlockEntity) continue;
            IEnergyStorage t = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, dir.getOpposite());
            if (t != null && t.canReceive()) return true;
        }
        return false;
    }
}
