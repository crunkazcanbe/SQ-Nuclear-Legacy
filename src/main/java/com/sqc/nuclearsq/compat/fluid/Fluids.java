package com.sqc.nuclearsq.compat.fluid;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

/** vanilla 1.21 Fluids on 1.12 Forge fluids */
public final class Fluids {
    private Fluids() {}
    public static final Fluid WATER = FluidRegistry.WATER;
    public static final Fluid LAVA = FluidRegistry.LAVA;
    public static final Fluid FLOWING_WATER = FluidRegistry.WATER;
    public static final Fluid FLOWING_LAVA = FluidRegistry.LAVA;
    /** 1.21 Fluids.EMPTY: no fluid */
    public static final Fluid EMPTY = null;
}
