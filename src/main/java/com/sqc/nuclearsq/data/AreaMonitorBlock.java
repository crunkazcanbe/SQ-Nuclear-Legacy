package com.sqc.nuclearsq.data;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.radiation.RadiationManager;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class AreaMonitorBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<AreaMonitorBlock> CODEC = null; // 1.12: block codecs unused
    public static final PropertyBool ALARM = PropertyBool.create("alarm");

    private static final VoxelShape SHAPE_FLOOR = com.sqc.nuclearsq.compat.block.SqBlock.box(3, 0, 3, 13, 10, 13);
    private static final VoxelShape SHAPE_CEILING = com.sqc.nuclearsq.compat.block.SqBlock.box(3, 6, 3, 13, 16, 13);
    private static final VoxelShape SHAPE_NORTH = com.sqc.nuclearsq.compat.block.SqBlock.box(3, 3, 6, 13, 13, 16);
    private static final VoxelShape SHAPE_SOUTH = com.sqc.nuclearsq.compat.block.SqBlock.box(3, 3, 0, 13, 13, 10);
    private static final VoxelShape SHAPE_EAST = com.sqc.nuclearsq.compat.block.SqBlock.box(0, 3, 3, 10, 13, 13);
    private static final VoxelShape SHAPE_WEST = com.sqc.nuclearsq.compat.block.SqBlock.box(6, 3, 3, 16, 13, 13);

    public AreaMonitorBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(FACE, com.sqc.nuclearsq.compat.block.BlockStateProperties.AttachFace.WALL)
                .withProperty(ALARM, false));
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(FACE, FACING, ALARM);
    }

    @Override
    protected boolean canSurvive(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> SHAPE_FLOOR;
            case CEILING -> SHAPE_CEILING;
            default -> switch (state.getValue(FACING)) {
                case SOUTH -> SHAPE_SOUTH;
                case EAST -> SHAPE_EAST;
                case WEST -> SHAPE_WEST;
                default -> SHAPE_NORTH;
            };
        };
    }

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return getShape(state, world, pos, ctx);
    }

    @Override
    protected VoxelShape getOcclusionShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof AreaMonitorBlockEntity be) {
            if (player.isSneaking()) {
                be.resetPeak();
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.area_monitor.reset"), true);
            } else {
                player.sendStatusMessage(status(be), true);
            }
        }
        return EnumActionResult.SUCCESS;
    }

    protected ITextComponent status(AreaMonitorBlockEntity be) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.area_monitor.status",
                RadiationManager.fmtRate(be.rate()), RadiationManager.fmtRate(be.peak()), RadiationManager.fmtRate(be.threshold()));
    }

    @Override
    protected boolean isSignalSource(IBlockState state) {
        return true;
    }

    @Override
    protected int getSignal(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction) {
        return state.getValue(ALARM) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction) {
        return state.getValue(ALARM) && getConnectedDirection(state) == direction ? 15 : 0;
    }

    void setAlarm(World world, BlockPos pos, IBlockState state, boolean alarm) {
        if (state.getValue(ALARM) == alarm) return;
        IBlockState next = state.withProperty(ALARM, alarm);
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, next, 3);
        updateNeighbours(world, pos, next);
    }

    private void updateNeighbours(World world, BlockPos pos, IBlockState state) {
        com.sqc.nuclearsq.compat.M12.updateNeighborsAt(world, pos, this);
        com.sqc.nuclearsq.compat.M12.updateNeighborsAt(world, pos.offset(getConnectedDirection(state).getOpposite()), this);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!moved && !com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && state.getValue(ALARM)) updateNeighbours(world, pos, state);
        super.onRemove(state, world, pos, newState, moved);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new AreaMonitorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof AreaMonitorBlockEntity m) m.serverTick();
        };
    }
}
