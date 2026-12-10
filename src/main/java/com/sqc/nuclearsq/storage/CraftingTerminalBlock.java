package com.sqc.nuclearsq.storage;

import com.sqc.nuclearsq.data.DataPanelBlock;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class CraftingTerminalBlock extends DataPanelBlock {
    public CraftingTerminalBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, false, 1, 0, 2, 15, 15, 15);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP sp && com.sqc.nuclearsq.data.ComputeNet.allow(sp, world, pos)) {
            CraftingTerminalMenu.openBlock(sp, pos);
        }
        return EnumActionResult.SUCCESS;
    }
}
