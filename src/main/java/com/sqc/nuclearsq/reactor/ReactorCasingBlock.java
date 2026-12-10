package com.sqc.nuclearsq.reactor;

import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyBool;
import com.sqc.nuclearsq.multiblock.Waterlog;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;

public class ReactorCasingBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public static final PropertyBool SKY = PropertyBool.create("sky");

    public ReactorCasingBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false).withProperty(ReactorProps.FORMED, false).withProperty(SKY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(ReactorProps.FORMED, SKY, Waterlog.WATERLOGGED);
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return state.getValue(ReactorProps.FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected int getLightBlock(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        return state.getValue(ReactorProps.FORMED) && !state.getValue(SKY) ? 15 : super.getLightBlock(state, world, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        return state.getValue(SKY) || super.propagatesSkylightDown(state, world, pos);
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
