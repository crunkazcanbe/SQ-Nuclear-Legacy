package com.sqc.nuclearsq.data;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class DataMultiBlock extends DataPanelBlock implements EntityBlock {
    public DataMultiBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props, true, 1, 1, 0, 15, 15, 3);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (player instanceof EntityPlayerMP sp) DataMultiMenu.open(sp, pos);
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new DataMultiBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != DataRegistry.MULTI_BE.get()) return null;
        return (lvl, pos, st, be) -> ((DataMultiBlockEntity) be).serverTick();
    }
}
