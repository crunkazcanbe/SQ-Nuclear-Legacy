package com.sqc.nuclearsq.door;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.HorizontalDirectionalBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.util.math.RayTraceResult;

public class DoorControllerBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyDirection FACING = HorizontalDirectionalBlock.FACING;

    public DoorControllerBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) {
        b.add(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().withProperty(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new DoorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        return type == DoorRegistry.CONTROLLER_BE.get() ? (l, p, s, be) -> ((DoorBlockEntity) be).tick() : null;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            EntityPlayerMP sp = (EntityPlayerMP) player;
            if (world.getTileEntity(pos) instanceof DoorBlockEntity) {
                DoorBlockEntity be = (DoorBlockEntity) world.getTileEntity(pos);
                if (player.isSneaking()) {
                    ITextComponent err = be.toggle();
                    if (err != null) player.sendStatusMessage(err, true);
                } else {
                    be.openTerminal(sp);
                }
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, world, pos, neighborBlock, neighborPos, movedByPiston);
        if (!world.isRemote && world.getTileEntity(pos) instanceof DoorBlockEntity) {
            DoorBlockEntity be = (DoorBlockEntity) world.getTileEntity(pos);
            be.redstone();
        }
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (state.getBlock() != newState.getBlock() && world.getTileEntity(pos) instanceof DoorBlockEntity) {
            DoorBlockEntity be = (DoorBlockEntity) world.getTileEntity(pos);
            be.release();
        }
        super.onRemove(state, world, pos, newState, moved);
    }
}
