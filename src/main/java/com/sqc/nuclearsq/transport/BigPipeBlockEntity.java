package com.sqc.nuclearsq.transport;

import com.sqc.nuclearsq.machine.big.BigMachineBlockEntity;
import com.sqc.nuclearsq.machine.big.BigPortBlockEntity;
import com.sqc.nuclearsq.machine.big.BigPortKind;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import com.sqc.nuclearsq.compat.tags.FluidTags;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.FluidTank;

public class BigPipeBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public BigPipeBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int RATE = 640, CAPACITY = 2000;

    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override public boolean canFillFluidType(net.minecraftforge.fluids.FluidStack fs) { return fs != null && FluidTags.WATER.contains(fs.getFluid()); }
        @Override
        protected void onContentsChanged() {
            markDirty();
        }
    };
    private int recv, recvPrev;

    public BigPipeBlockEntity(BlockPos pos, IBlockState state) {
        super(TransportRegistry.BIG_PIPE_BE.get(), pos, state);
    }

    public FluidTank tank() {
        return tank;
    }

    int receive(EnumFacing from, FluidStack stack) {
        int n = tank.fill(stack, true);
        if (n > 0) recv |= 1 << from.ordinal();
        return n;
    }

    void serverTick() {
        if (world == null) return;
        IBlockState state = getBlockState();
        EnumFacing.Axis axis = state.getValue(BigPipeBlock.AXIS);
        int quad = state.getValue(BigPipeBlock.QUAD);
        EnumFacing[] ends = {com.sqc.nuclearsq.compat.M12.fromAxisAndDirection(axis, EnumFacing.AxisDirection.NEGATIVE),
                com.sqc.nuclearsq.compat.M12.fromAxisAndDirection(axis, EnumFacing.AxisDirection.POSITIVE)};
        int blocked = recv | recvPrev;
        for (EnumFacing d : ends) {
            if (com.sqc.nuclearsq.compat.M12.getSpace(tank) <= 0) break;
            IFluidHandler h = portAt(pos.offset(d));
            if (h == null) continue;
            FluidStack got = h.drain(Math.min(RATE, com.sqc.nuclearsq.compat.M12.getSpace(tank)), true);
            if (!com.sqc.nuclearsq.compat.M12.isEmpty(got)) {
                tank.fill(got, true);
                recv |= 1 << d.ordinal();
                blocked |= 1 << d.ordinal();
            }
        }
        for (EnumFacing d : ends) {
            if (com.sqc.nuclearsq.compat.M12.isEmpty(tank)) break;
            if ((blocked & 1 << d.ordinal()) != 0) continue;
            BlockPos n = pos.offset(d);
            FluidStack offer = tank.drain(Math.min(RATE, tank.getFluidAmount()), false);
            if (com.sqc.nuclearsq.compat.M12.isEmpty(offer)) break;
            int moved = 0;
            IFluidHandler h = portAt(n);
            if (h != null) {
                moved = h.fill(offer, true);
            } else if (world.getTileEntity(n) instanceof BigPipeBlockEntity p) {
                IBlockState ps = p.getBlockState();
                if (ps.getValue(BigPipeBlock.AXIS) == axis && ps.getValue(BigPipeBlock.QUAD) == quad) moved = p.receive(d.getOpposite(), offer);
            }
            if (moved > 0) tank.drain(moved, true);
        }
        recvPrev = recv;
        recv = 0;
    }

    private IFluidHandler portAt(BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof BigPortBlockEntity pe) || pe.kind() != BigPortKind.BIG_WATER) return null;
        BigMachineBlockEntity c = pe.findController();
        return c == null ? null : c.fluidsAt(pe.portName());
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setTag("tank", tank.writeToNBT(new NBTTagCompound()));
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(tag.getCompoundTag("tank"));
    }
}
