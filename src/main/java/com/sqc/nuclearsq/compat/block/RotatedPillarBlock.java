package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;

public class RotatedPillarBlock extends SqBlock {
    public static final PropertyEnum<EnumFacing.Axis> AXIS = BlockStateProperties.AXIS;
    public RotatedPillarBlock(BlockProps p) {
        super(p);
        registerDefaultState(getDefaultState().withProperty(AXIS, EnumFacing.Axis.Y));
    }
    @Override protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) { b.add(AXIS); }
    @Override public IBlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().withProperty(AXIS, ctx.getClickedFace().getAxis()); }
    @Override protected IBlockState rotate(IBlockState s, Rotation r) {
        if (r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90) {
            EnumFacing.Axis a = s.getValue(AXIS);
            if (a == EnumFacing.Axis.X) return s.withProperty(AXIS, EnumFacing.Axis.Z);
            if (a == EnumFacing.Axis.Z) return s.withProperty(AXIS, EnumFacing.Axis.X);
        }
        return s;
    }
}
