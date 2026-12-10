package com.sqc.nuclearsq.compat.fluid;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

import java.util.function.Predicate;

/** NeoForge FluidTank(capacity, validator) on 1.12 */
public class SqFluidTank extends FluidTank {
    private final Predicate<FluidStack> validator;
    public SqFluidTank(int capacity) { this(capacity, s -> true); }
    public SqFluidTank(int capacity, Predicate<FluidStack> validator) { super(capacity); this.validator = validator; }
    @Override public boolean canFillFluidType(FluidStack s) { return s != null && validator.test(s) && super.canFillFluidType(s); }
    public boolean isFluidValid(FluidStack s) { return canFillFluidType(s); }
    public int getSpace() { return Math.max(0, getCapacity() - getFluidAmount()); }
    public boolean isEmpty() { return getFluidAmount() <= 0; }
    public FluidStack getFluidInTank(int i) { return getFluid(); }
    public int getTankCapacity(int i) { return getCapacity(); }
    public int getTanks() { return 1; }
}
