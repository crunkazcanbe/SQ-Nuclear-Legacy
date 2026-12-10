package com.sqc.nuclearsq.transport;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraftforge.fluids.FluidRegistry;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class BigPipeBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock { // 1.12: WATERLOGGED kept as a state flag only (no fluid inside blocks)
    public static final PropertyEnum<EnumFacing.Axis> AXIS = BlockStateProperties.AXIS;
    public static final PropertyInteger QUAD = PropertyInteger.create("quad", 0, 3);
    public static final PropertyBool WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static boolean noDrop;
    private static boolean cascading;

    public BigPipeBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
        registerDefaultState(blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.Z).withProperty(QUAD, 0).withProperty(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(AXIS, QUAD, WATERLOGGED);
    }

    public static EnumFacing.Axis[] plane(EnumFacing.Axis axis) {
        return switch (axis) {
            case X -> new EnumFacing.Axis[] {EnumFacing.Axis.Y, EnumFacing.Axis.Z};
            case Y -> new EnumFacing.Axis[] {EnumFacing.Axis.X, EnumFacing.Axis.Z};
            case Z -> new EnumFacing.Axis[] {EnumFacing.Axis.X, EnumFacing.Axis.Y};
        };
    }

    private static BlockPos step(BlockPos p, EnumFacing.Axis a, int n) {
        return n == 0 ? p : p.offset(com.sqc.nuclearsq.compat.M12.fromAxisAndDirection(a, EnumFacing.AxisDirection.POSITIVE), n);
    }

    public static BlockPos cell(BlockPos origin, EnumFacing.Axis axis, int quad) {
        EnumFacing.Axis[] pl = plane(axis);
        return step(step(origin, pl[0], quad & 1), pl[1], quad >> 1);
    }

    public static BlockPos origin(BlockPos pos, EnumFacing.Axis axis, int quad) {
        EnumFacing.Axis[] pl = plane(axis);
        return step(step(pos, pl[0], -(quad & 1)), pl[1], -(quad >> 1));
    }

    private static BlockPos[] siblings(BlockPos pos, IBlockState state) {
        EnumFacing.Axis axis = state.getValue(AXIS);
        int quad = state.getValue(QUAD);
        BlockPos o = origin(pos, axis, quad);
        BlockPos[] out = new BlockPos[3];
        int k = 0;
        for (int q = 0; q < 4; q++) if (q != quad) out[k++] = cell(o, axis, q);
        return out;
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return Shapes.block();
    }

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos, BlockPos neighborPos) {
        return super.updateShape(state, dir, neighbor, world, pos, neighborPos);
    }

    @Nullable
    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState();
    }

    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new BigPipeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != TransportRegistry.BIG_PIPE_BE.get()) return null;
        return (l, p, s, be) -> ((BigPipeBlockEntity) be).serverTick();
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (player.isCreative()) noDrop = true;
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && !world.isRemote && !cascading) {
            boolean drop = !noDrop;
            noDrop = false;
            cascading = true;
            try {
                for (BlockPos s : siblings(pos, state)) {
                    IBlockState o = world.getBlockState(s);
                    if (o.getBlock() == this && o.getValue(AXIS) == state.getValue(AXIS)) {
                        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, s, o.getValue(WATERLOGGED) ? net.minecraft.init.Blocks.WATER.getDefaultState() : net.minecraft.init.Blocks.AIR.getDefaultState(), 3);
                    }
                }
            } finally {
                cascading = false;
            }
            if (drop) com.sqc.nuclearsq.compat.M12.popResource(world, pos, new ItemStack(this));
        }
        super.onRemove(state, world, pos, newState, moved);
    }
}
