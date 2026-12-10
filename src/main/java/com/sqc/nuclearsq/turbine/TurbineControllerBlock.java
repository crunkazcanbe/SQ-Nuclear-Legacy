package com.sqc.nuclearsq.turbine;

import com.sqc.nuclearsq.reactor.ReactorProps;
import com.sqc.nuclearsq.registry.MultiblockRegistry;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fluids.FluidUtil;

public class TurbineControllerBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public TurbineControllerBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        super(properties);
        registerDefaultState(blockState.getBaseState().withProperty(ReactorProps.FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(ReactorProps.FORMED);
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return state.getValue(ReactorProps.FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected com.sqc.nuclearsq.compat.shape.VoxelShape getOcclusionShape(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        return state.getValue(ReactorProps.FORMED) ? com.sqc.nuclearsq.compat.shape.Shapes.empty() : super.getOcclusionShape(state, world, pos);
    }

    @Override
    protected boolean useShapeForLightOcclusion(IBlockState state) {
        return state.getValue(ReactorProps.FORMED);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean movedByPiston) {
        com.sqc.nuclearsq.kit.KitMarks.removed(state, world, pos, newState);
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && world.getTileEntity(pos) instanceof TurbineControllerBlockEntity be) {
            be.unhideParts();
            be.dropPart();
            be.unlinkPorts();
        }
        super.onRemove(state, world, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new TurbineControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != MultiblockRegistry.TURBINE_BE.get()) return null;
        return (l, p, s, be) -> ((TurbineControllerBlockEntity) be).serverTick();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos,
                                              EntityPlayer player, EnumHand hand, RayTraceResult hit) {
        if (com.sqc.nuclearsq.reactor.PartStages.translatorStage(stack) > 0) {
            if (!world.isRemote && world.getTileEntity(pos) instanceof TurbineControllerBlockEntity be) be.installPart(player, hand);
            return ItemInteractionResult.sidedSuccess(world.isRemote);
        }
        if (FluidUtil.interactWithFluidHandler(player, hand, world, pos, hit.sideHit)) {
            return ItemInteractionResult.sidedSuccess(world.isRemote);
        }
        return super.useItemOn(stack, state, world, pos, player, hand, hit);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && player instanceof net.minecraft.entity.player.EntityPlayerMP sp
                && world.getTileEntity(pos) instanceof TurbineControllerBlockEntity be) {
            if (!(player.isSneaking() && be.removePart(player))) com.sqc.nuclearsq.compat.menu.MenuOpener.open(sp, be, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected java.util.List<net.minecraft.item.ItemStack> getDrops(IBlockState state, com.sqc.nuclearsq.compat.block.LootParams params) {
        return com.sqc.nuclearsq.kit.KitMarks.drops(params, () -> super.getDrops(state, params));
    }

    @Override
    public net.minecraft.block.material.EnumPushReaction getPistonPushReaction(IBlockState state) {
        return net.minecraft.block.material.EnumPushReaction.BLOCK;
    }
}
