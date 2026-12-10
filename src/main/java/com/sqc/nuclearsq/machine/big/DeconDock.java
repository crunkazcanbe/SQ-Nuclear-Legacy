package com.sqc.nuclearsq.machine.big;

import com.sqc.nuclearsq.machine.MachineEnergy;

import javax.annotation.Nullable;

import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidTank;

/**
 * Decon robot dock. LATER(stage3): the decon robots (robotics package) are set aside, so the dock has nothing to
 * charge/refill/unload yet; the original logic lives in ~/mc-mods/ports/sq-nuclear-src/.../machine/big/DeconDock.java.
 */
public class DeconDock {
    private final BigMachineBlockEntity be;

    public DeconDock(BigMachineBlockEntity be, MachineEnergy energy, @Nullable FluidTank lye, @Nullable FluidTank diesel) {
        this.be = be;
    }

    public static boolean handles(BigMachine m) {
        return m == BigMachine.DECON_DOCK;
    }

    public int tick(World world, int rot, boolean enabled) {
        return 0; // LATER(stage3): dock DeconRobotEntity in the bay
    }
}
