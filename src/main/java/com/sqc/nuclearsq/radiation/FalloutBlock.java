package com.sqc.nuclearsq.radiation;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import java.util.Random;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public final class FalloutBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    private static final VoxelShape SHAPE = com.sqc.nuclearsq.compat.block.SqBlock.box(0, 0, 0, 16, 2, 16);

    public FalloutBlock(BlockProps props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(IBlockState state, IBlockAccess world, BlockPos pos) {
        BlockPos below = pos.down();
        IBlockState b = world.getBlockState(below);
        return b.getBlock() != this && b.isSideSolid(world, below, EnumFacing.UP);
    }

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos, BlockPos neighborPos) {
        return dir == EnumFacing.DOWN && !canSurvive(state, world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState oldState, boolean movedByPiston) {
        if (world instanceof WorldServer sl && !com.sqc.nuclearsq.compat.M12.is(oldState, state.getBlock())) {
            RadiationManager.addFallout(sl, pos);
            sl.scheduleUpdate(pos, this, RadiationManager.FALLOUT_LIFE);
        }
        super.onPlace(state, world, pos, oldState, movedByPiston);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (world instanceof WorldServer sl && !com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock())) {
            RadiationManager.forgetFallout(sl, pos);
        }
        super.onRemove(state, world, pos, newState, moved);
    }

    @Override
    protected void tick(IBlockState state, WorldServer world, BlockPos pos, Random random) {
        if (random.nextDouble() < Contamination.RESIDUE_CHANCE) Contamination.add(world, pos, Contamination.RESIDUE_SV_H);
        world.setBlockToAir(pos);
    }
}
