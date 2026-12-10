package com.sqc.nuclearsq.turbine;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class TurbineShellBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public static final PropertyInteger SHAPE = PropertyInteger.create("shape", 0, TurbineShapes.COUNT - 1);
    public static final PropertyInteger ROT = PropertyInteger.create("rot", 0, 3);

    private static final VoxelShape[][] CACHE = new VoxelShape[TurbineShapes.COUNT][4];

    public TurbineShellBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
        registerDefaultState(blockState.getBaseState().withProperty(SHAPE, 0).withProperty(ROT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(SHAPE, ROT);
    }

    public static VoxelShape shape(int idx, int rot) {
        VoxelShape s = CACHE[idx][rot];
        if (s != null) return s;
        s = Shapes.empty();
        for (double[] b : TurbineShapes.BOXES[idx]) {
            double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
            for (int r = 0; r < rot; r++) {
                double nx0 = 16 - z1, nx1 = 16 - z0;
                z0 = x0;
                z1 = x1;
                x0 = nx0;
                x1 = nx1;
            }
            s = Shapes.or(s, com.sqc.nuclearsq.compat.block.SqBlock.box(x0, b[1], z0, x1, b[4], z1));
        }
        CACHE[idx][rot] = s;
        return s;
    }

    private static VoxelShape shape(IBlockState state) {
        return shape(state.getValue(SHAPE), state.getValue(ROT));
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shape(state);
    }

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return shape(state);
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return TurbineShapes.LADDER[state.getValue(SHAPE)];
    }
}
