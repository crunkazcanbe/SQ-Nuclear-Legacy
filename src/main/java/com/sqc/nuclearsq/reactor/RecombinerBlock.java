package com.sqc.nuclearsq.reactor;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.VoxelShape;


public class RecombinerBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    private static final VoxelShape SHAPE = com.sqc.nuclearsq.compat.block.SqBlock.box(1, 0, 1, 15, 15, 15);

    public RecombinerBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState oldState, boolean movedByPiston) {
        super.onPlace(state, world, pos, oldState, movedByPiston);
        RecombinerBlockEntity.register(world, pos);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new RecombinerBlockEntity(pos, state);
    }
}
