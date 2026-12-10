package com.sqc.nuclearsq.compat.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

@FunctionalInterface
public interface BlockEntityTicker<T extends TileEntity> {
    void tick(World level, BlockPos pos, IBlockState state, T be);
}
