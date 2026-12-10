package com.sqc.nuclearsq.storage;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.data.DataDevice;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class ItemPortBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock, DataDevice {
    public static final PropertyDirection FACING = BlockStateProperties.FACING;

    private static final double T = 4;
    private final Map<EnumFacing, VoxelShape> shapes = new EnumMap<>(EnumFacing.class);

    public ItemPortBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        for (EnumFacing d : EnumFacing.values()) shapes.put(d, plate(d));
        registerDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    private static VoxelShape plate(EnumFacing d) {
        double t = T / 16;
        return switch (d) {
            case NORTH -> Shapes.box(0, 0, 0, 1, 1, t);
            case SOUTH -> Shapes.box(0, 0, 1 - t, 1, 1, 1);
            case WEST -> Shapes.box(0, 0, 0, t, 1, 1);
            case EAST -> Shapes.box(1 - t, 0, 0, 1, 1, 1);
            case DOWN -> Shapes.box(0, 0, 0, 1, t, 1);
            case UP -> Shapes.box(0, 1 - t, 0, 1, 1, 1);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().withProperty(FACING, ctx.getClickedFace().getOpposite());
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
        return state.withProperty(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new ItemPortBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != StorageRegistry.ITEM_PORT_BE.get()) return null;
        return (l, p, s, be) -> ((ItemPortBlockEntity) be).serverTick();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
            EnumHand hand, RayTraceResult hit) {
        if (stack.isEmpty() || player.isSneaking()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (world.getTileEntity(pos) instanceof ItemPortBlockEntity be) {
            boolean added = be.toggleFilter(stack);
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(added ? "message.nuclearsq.item_port.filter_added" : "message.nuclearsq.item_port.filter_removed",
                    stack.getTextComponent()), true);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof ItemPortBlockEntity be) {
            if (player.isSneaking()) {
                be.clearFilters();
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.filter_cleared"), true);
            } else if (player instanceof net.minecraft.entity.player.EntityPlayerMP sp) {
                ItemPortMenu.open(sp, be);
            }
        }
        return EnumActionResult.SUCCESS;
    }
}
