package com.sqc.nuclearsq.transport;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.util.math.RayTraceResult;

public class PowerGateBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyDirection FACING = BlockStateProperties.FACING;
    private static final EnumFacing[] ORDER = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.UP, EnumFacing.DOWN};

    public PowerGateBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> b) {
        b.add(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().withProperty(FACING, ctx.getNearestLookingDirection());
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new PowerGateBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != TransportRegistry.POWER_GATE_BE.get()) return null;
        return (l, p, s, be) -> ((PowerGateBlockEntity) be).serverTick();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                              EnumHand hand, RayTraceResult hit) {
        if (!(stack.getItem() instanceof WrenchItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!WrenchItem.mayUse(world, pos, player)) return ItemInteractionResult.FAIL;
        if (player.isSneaking()) {
            if (!world.isRemote) WrenchItem.dismantle(world, pos, player);
            return ItemInteractionResult.sidedSuccess(world.isRemote);
        }
        if (!world.isRemote) {
            int i = java.util.Arrays.asList(ORDER).indexOf(state.getValue(FACING));
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, state.withProperty(FACING, ORDER[(i + 1) % ORDER.length]), 3);
            com.sqc.nuclearsq.compat.M12.invalidateCapabilities(world, pos);
            refreshCables(world, pos);
        }
        return ItemInteractionResult.sidedSuccess(world.isRemote);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof EntityPlayerMP sp && world.getTileEntity(pos) instanceof PowerGateBlockEntity be) {
            be.openTerminal(sp);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState old, boolean moved) {
        super.onPlace(state, world, pos, old, moved);
        refreshCables(world, pos);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        super.onRemove(state, world, pos, newState, moved);
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock())) refreshCables(world, pos);
    }

    private static void refreshCables(World world, BlockPos pos) {
        if (world.isRemote) return;
        for (EnumFacing d : EnumFacing.values()) {
            BlockPos n = pos.offset(d);
            if (world.getBlockState(n).getBlock() instanceof ConduitBlock c) c.refresh(world, n);
        }
    }
}
