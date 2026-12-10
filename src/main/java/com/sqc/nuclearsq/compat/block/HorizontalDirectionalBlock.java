package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;

public abstract class HorizontalDirectionalBlock extends SqBlock {
    public static final PropertyDirection FACING = BlockStateProperties.HORIZONTAL_FACING;
    protected HorizontalDirectionalBlock(BlockProps p) { super(p); }
    @Override protected IBlockState rotate(IBlockState s, Rotation r) { return s.withProperty(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected IBlockState mirror(IBlockState s, Mirror m) { return s.withRotation(m.toRotation(s.getValue(FACING))); }
    protected Object codec() { return null; }
}
