package com.sqc.nuclearsq.radiation;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.entity.player.EntityPlayer;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.HorizontalDirectionalBlock;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class ContaminationMonitorBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyDirection FACING = HorizontalDirectionalBlock.FACING;
    public static final PropertyBool ALARM = PropertyBool.create("alarm");

    private static final VoxelShape NORTH = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(3, 3, 12, 13, 13, 16), com.sqc.nuclearsq.compat.block.SqBlock.box(6, 13, 13, 10, 15, 15));
    private static final VoxelShape SOUTH = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(3, 3, 0, 13, 13, 4), com.sqc.nuclearsq.compat.block.SqBlock.box(6, 13, 1, 10, 15, 3));
    private static final VoxelShape WEST = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(12, 3, 3, 16, 13, 13), com.sqc.nuclearsq.compat.block.SqBlock.box(13, 13, 6, 15, 15, 10));
    private static final VoxelShape EAST = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(0, 3, 3, 4, 13, 13), com.sqc.nuclearsq.compat.block.SqBlock.box(1, 13, 6, 3, 15, 10));

    public ContaminationMonitorBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(ALARM, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) {
        b.add(FACING, ALARM);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        EnumFacing face = ctx.getClickedFace();
        EnumFacing facing = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().withProperty(FACING, facing);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected IBlockState rotate(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected IBlockState mirror(IBlockState state, Mirror mirror) {
        return rotate(state, mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    protected boolean isSignalSource(IBlockState state) {
        return true;
    }

    @Override
    protected int getSignal(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing dir) {
        return state.getValue(ALARM) ? 15 : 0;
    }

    public static boolean isContaminated(EntityPlayer p) {
        return ContaminationMonitorBlockEntity.reading(p) >= ContaminationMonitorBlockEntity.THRESHOLD_SV_H;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new ContaminationMonitorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != ProtectionRegistry.MONITOR_BE.get()) return null;
        return (lvl, pos, st, be) -> ((ContaminationMonitorBlockEntity) be).serverTick();
    }
}
