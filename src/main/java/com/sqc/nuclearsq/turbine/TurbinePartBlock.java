package com.sqc.nuclearsq.turbine;

import com.sqc.nuclearsq.reactor.ReactorProps;

import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.multiblock.Waterlog;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;

public class TurbinePartBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public TurbinePartBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false).withProperty(ReactorProps.FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(ReactorProps.FORMED, Waterlog.WATERLOGGED);
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return state.getValue(ReactorProps.FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getOcclusionShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(ReactorProps.FORMED) ? Shapes.empty() : super.getOcclusionShape(state, world, pos);
    }

    @Override
    protected boolean useShapeForLightOcclusion(IBlockState state) {
        return state.getValue(ReactorProps.FORMED);
    }

    @Override
    protected int getLightBlock(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(ReactorProps.FORMED) ? 15 : super.getLightBlock(state, world, pos);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Waterlog.place(super.getStateForPlacement(ctx), ctx);
    }


    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos,
                                     BlockPos neighborPos) {
        Waterlog.tick(state, world, pos);
        return super.updateShape(state, dir, neighbor, world, pos, neighborPos);
    }

    @Override
    protected java.util.List<net.minecraft.item.ItemStack> getDrops(IBlockState state, com.sqc.nuclearsq.compat.block.LootParams params) {
        return com.sqc.nuclearsq.kit.KitMarks.drops(params, () -> super.getDrops(state, params));
    }

    @Override
    public net.minecraft.block.material.EnumPushReaction getPistonPushReaction(IBlockState state) {
        return net.minecraft.block.material.EnumPushReaction.BLOCK;
    }

    @Override
    protected void onRemove(IBlockState state, net.minecraft.world.World world, BlockPos pos, IBlockState newState, boolean movedByPiston) {
        com.sqc.nuclearsq.kit.KitMarks.removed(state, world, pos, newState);
        super.onRemove(state, world, pos, newState, movedByPiston);
    }
}
