package com.sqc.nuclearsq.machine;
import com.sqc.nuclearsq.compat.fluid.Fluids;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import com.sqc.nuclearsq.registry.TestSourceRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

public class CreativeSourceBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public CreativeSourceBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int FE_PER_TICK = 100_000, MB_PER_TICK = 16000;

    private Fluid fluid = Fluids.WATER;

    public CreativeSourceBlockEntity(BlockPos pos, IBlockState state) {
        super(TestSourceRegistry.SOURCE_BE.get(), pos, state);
    }

    private boolean isEnergy() {
        return getBlockState().getBlock() instanceof CreativeSourceBlock b && b.energy();
    }

    public Fluid fluid() {
        return fluid;
    }

    public void setFluid(Fluid f) {
        fluid = f;
        markDirty();
    }

    void serverTick() {
        boolean e = isEnergy();
        for (EnumFacing d : EnumFacing.values()) {
            BlockPos n = pos.offset(d);
            if (e) {
                IEnergyStorage s = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, n, d.getOpposite());
                if (s != null && s.canReceive()) s.receiveEnergy(FE_PER_TICK, false);
            } else {
                IFluidHandler h = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.FluidHandler.BLOCK, n, d.getOpposite());
                if (h != null) h.fill(new FluidStack(fluid, MB_PER_TICK), true);
            }
        }
    }

    public final IEnergyStorage energy = new IEnergyStorage() {
        @Override public int receiveEnergy(int max, boolean simulate) { return 0; }
        @Override public int extractEnergy(int max, boolean simulate) { return max; }
        @Override public int getEnergyStored() { return Integer.MAX_VALUE; }
        @Override public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return false; }
    };

    public final IFluidHandler tank = new com.sqc.nuclearsq.compat.fluid.SqFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return new FluidStack(fluid, Integer.MAX_VALUE); }
        @Override public int getTankCapacity(int t) { return Integer.MAX_VALUE; }
        @Override public boolean isFluidValid(int t, FluidStack s) { return false; }
        @Override public int fill(FluidStack s, boolean a) { return 0; }
        @Override public FluidStack drain(FluidStack s, boolean a) {
            return s.getFluid() == fluid ? s.copy() : null;
        }
        @Override public FluidStack drain(int max, boolean a) { return new FluidStack(fluid, max); }
    };

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setString("fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasKey("fluid")) {
            Fluid f = BuiltInRegistries.FLUID.get(new ResourceLocation(tag.getString("fluid")));
            fluid = f == Fluids.EMPTY ? Fluids.WATER : f;
        }
    }
}
