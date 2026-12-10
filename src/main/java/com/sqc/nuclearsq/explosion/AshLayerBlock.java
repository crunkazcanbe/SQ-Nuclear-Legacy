package com.sqc.nuclearsq.explosion;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public final class AshLayerBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public static final int MAX_LAYERS = 4;
    public static final PropertyInteger LAYERS = PropertyInteger.create("layers", 1, MAX_LAYERS);
    private static final VoxelShape[] SHAPES = new VoxelShape[MAX_LAYERS + 1];
    static {
        for (int i = 1; i <= MAX_LAYERS; i++) SHAPES[i] = com.sqc.nuclearsq.compat.block.SqBlock.box(0, 0, 0, 16, i * 2, 16);
    }

    public AshLayerBlock(BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(LAYERS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(LAYERS);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(LAYERS)];
    }

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected boolean useShapeForLightOcclusion(IBlockState state) {
        return true;
    }

    @Override
    protected boolean canSurvive(IBlockState state, IBlockAccess world, BlockPos pos) {
        BlockPos below = pos.down();
        IBlockState b = world.getBlockState(below);
        return b.getBlock() != this && b.getBlock() != Blocks.ICE && b.getBlock() != Blocks.PACKED_ICE && b.isSideSolid(world, below, EnumFacing.UP);
    }

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, world, pos) ? state : Blocks.AIR.getDefaultState();
    }
}
