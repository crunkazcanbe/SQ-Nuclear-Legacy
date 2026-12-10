package com.sqc.nuclearsq.data;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class DataConsoleBlock extends DataPanelBlock {
    public DataConsoleBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, false, 0, 0, 0, 16, 15, 16);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP sp) DataConsoleMenu.open(sp, pos);
        return EnumActionResult.SUCCESS;
    }
}
