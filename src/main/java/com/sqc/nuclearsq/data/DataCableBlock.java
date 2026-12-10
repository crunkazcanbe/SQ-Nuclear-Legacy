package com.sqc.nuclearsq.data;

import com.sqc.nuclearsq.transport.CableBlock;
import com.sqc.nuclearsq.transport.ConduitBlockEntity;
import com.sqc.nuclearsq.transport.TransportTier;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class DataCableBlock extends CableBlock {
    public DataCableBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, TransportTier.BASIC);
    }

    @Override
    public boolean data() {
        return true;
    }

    @Override
    protected boolean hasTarget(World world, BlockPos n, EnumFacing side) {
        return world.getBlockState(n).getBlock() instanceof DataDevice || DataSources.isPort(world, n);
    }

    public static boolean off(IBlockAccess world, BlockPos pos, EnumFacing d) {
        return world.getTileEntity(pos) instanceof ConduitBlockEntity be && be.mode(d) == ConduitBlockEntity.OFF;
    }
}
