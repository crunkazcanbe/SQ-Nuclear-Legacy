package com.sqc.nuclearsq.turbine;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.RotatedPillarBlock;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class ShaftCouplingBlock extends RotatedPillarBlock {
    private static final VoxelShape X = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(0, 5, 5, 16, 11, 11), com.sqc.nuclearsq.compat.block.SqBlock.box(4, 1, 1, 12, 15, 15));
    private static final VoxelShape Y = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(5, 0, 5, 11, 16, 11), com.sqc.nuclearsq.compat.block.SqBlock.box(1, 4, 1, 15, 12, 15));
    private static final VoxelShape Z = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(5, 5, 0, 11, 11, 16), com.sqc.nuclearsq.compat.block.SqBlock.box(1, 1, 4, 15, 15, 12));

    public ShaftCouplingBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        EnumFacing d = ctx.getHorizontalDirection();
        return defaultBlockState().withProperty(AXIS, d.getAxis());
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }
}
