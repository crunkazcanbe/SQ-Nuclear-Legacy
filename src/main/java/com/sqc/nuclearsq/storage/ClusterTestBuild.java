package com.sqc.nuclearsq.storage;

import com.sqc.nuclearsq.data.DataRegistry;
import com.sqc.nuclearsq.machine.big.BigMachine;
import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraft.init.Blocks;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

public final class ClusterTestBuild {
    private ClusterTestBuild() {}

    public static String machine(WorldServer lv, BlockPos lo) {
        BigMachine m = BigMachine.COMPUTE_CLUSTER;
        BlockPos ctrl = lo.subtract(m.structure.world(net.minecraft.util.math.BlockPos.ORIGIN, 0, 0, 0, 0));
        for (var c : m.structure.cells(ctrl, 0)) {
            for (BlockPos p : net.minecraft.util.math.BlockPos.getAllInBoxMutable(c.pos().add(-2, 0, -2), c.pos().add(2, 2, 2))) {
                if (p.getY() >= lo.getY()) com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, Blocks.AIR.getDefaultState());
            }
        }
        for (var c : m.structure.cells(ctrl, 0)) com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, c.pos(), c.block().getDefaultState());
        BlockPos port = m.structure.world(ctrl, 0, m.port("data").x(), m.port("data").y(), m.port("data").z());
        for (EnumFacing d : EnumFacing.values()) {
            if (d == EnumFacing.DOWN) continue;
            if (!lv.getBlockState(port.offset(d)).getMaterial().equals(net.minecraft.block.material.Material.AIR) || !lv.getBlockState(port.offset(d, 2)).getMaterial().equals(net.minecraft.block.material.Material.AIR)) continue;
            com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, port.offset(d), DataRegistry.CABLE.get().getDefaultState());
            com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, port.offset(d, 2), DataRegistry.TERMINAL.get().getDefaultState());
            break;
        }
        if (lv.getTileEntity(ctrl) instanceof BigMachineBlockEntity be) {
            be.energy().add(be.energy().getMaxEnergyStored());
            be.tank("water_in").fill(new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 4000), true);
        }
        return "Maschine Rechencluster steht, Controller bei " + com.sqc.nuclearsq.compat.M12.toShortString(ctrl) + ". Strom und Wasser sind gefuellt.";
    }
}
