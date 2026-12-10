package com.sqc.nuclearsq.door;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class AirlockBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public AirlockBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new AirlockBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        return !world.isRemote && type == DoorRegistry.AIRLOCK_BE.get() ? (l, p, s, be) -> ((AirlockBlockEntity) be).serverTick() : null;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP sp && world.getTileEntity(pos) instanceof AirlockBlockEntity be) {
            if (player.isSneaking()) be.cycle();
            else be.openTerminal(sp);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, world, pos, neighborBlock, neighborPos, movedByPiston);
        if (!world.isRemote && world.getTileEntity(pos) instanceof AirlockBlockEntity be) be.redstone(world.isBlockPowered(pos));
    }
}
