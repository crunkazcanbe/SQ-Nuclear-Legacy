package com.sqc.nuclearsq.data;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyDirection;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public abstract class DataPanelBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements DataDevice {
    public static final PropertyDirection FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final Map<EnumFacing, VoxelShape> shapes = new EnumMap<>(EnumFacing.class);
    private final boolean wall;

    protected DataPanelBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, boolean wall, double x0, double y0, double z0, double x1, double y1, double z1) {
        super(props);
        this.wall = wall;
        for (EnumFacing d : EnumFacing.Plane.HORIZONTAL) shapes.put(d, rotate(d, x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16));
        registerDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    private static VoxelShape rotate(EnumFacing d, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (d) {
            case NORTH -> Shapes.box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
            case EAST -> Shapes.box(z0, y0, 1 - x1, z1, y1, 1 - x0);
            case WEST -> Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1);
            default -> Shapes.box(x0, y0, z0, x1, y1, z1);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        EnumFacing face = ctx.getClickedFace();
        EnumFacing f = wall && face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().withProperty(FACING, f);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected IBlockState rotate(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected IBlockState mirror(IBlockState state, Mirror mirror) {
        return rotate(state, com.sqc.nuclearsq.compat.M12.getRotation(mirror, state.getValue(FACING)));
    }
}
