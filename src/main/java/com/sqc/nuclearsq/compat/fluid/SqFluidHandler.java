package com.sqc.nuclearsq.compat.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/** NeoForge-style IFluidHandler (getTanks/getFluidInTank/getTankCapacity/isFluidValid) answering 1.12 getTankProperties */
public abstract class SqFluidHandler implements IFluidHandler {
    public abstract int getTanks();
    public abstract FluidStack getFluidInTank(int tank);
    public abstract int getTankCapacity(int tank);
    public boolean isFluidValid(int tank, FluidStack stack) { return true; }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        IFluidTankProperties[] p = new IFluidTankProperties[getTanks()];
        for (int i = 0; i < p.length; i++) {
            final int t = i;
            FluidStack f = getFluidInTank(i);
            p[i] = new FluidTankProperties(f == null ? null : f.copy(), getTankCapacity(i)) {
                @Override public boolean canFillFluidType(FluidStack s) { return isFluidValid(t, s); }
            };
        }
        return p;
    }
}
