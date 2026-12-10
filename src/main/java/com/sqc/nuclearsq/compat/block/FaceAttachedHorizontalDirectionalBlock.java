package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** 1.21 FaceAttachedHorizontalDirectionalBlock (buttons, levers, wall panels) */
public abstract class FaceAttachedHorizontalDirectionalBlock extends HorizontalDirectionalBlock {
    public static final PropertyEnum<BlockStateProperties.AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
    protected FaceAttachedHorizontalDirectionalBlock(BlockProps p) { super(p); }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        for (EnumFacing d : ctx.getNearestLookingDirections()) {
            IBlockState s;
            if (d.getAxis() == EnumFacing.Axis.Y) {
                s = defaultBlockState().withProperty(FACE, d == EnumFacing.UP ? BlockStateProperties.AttachFace.CEILING : BlockStateProperties.AttachFace.FLOOR)
                        .withProperty(FACING, ctx.getHorizontalDirection());
            } else {
                s = defaultBlockState().withProperty(FACE, BlockStateProperties.AttachFace.WALL).withProperty(FACING, d.getOpposite());
            }
            if (canSurvive(s, ctx.getLevel(), ctx.getClickedPos())) return s;
        }
        return null;
    }

    protected static EnumFacing getConnectedDirection(IBlockState s) {
        return switch (s.getValue(FACE)) {
            case CEILING -> EnumFacing.DOWN;
            case FLOOR -> EnumFacing.UP;
            default -> s.getValue(FACING);
        };
    }

    @Override
    protected boolean canSurvive(IBlockState s, IBlockAccess w, BlockPos pos) {
        EnumFacing d = getConnectedDirection(s).getOpposite();
        BlockPos at = pos.offset(d);
        return w.getBlockState(at).isSideSolid(w, at, d.getOpposite());
    }
}
