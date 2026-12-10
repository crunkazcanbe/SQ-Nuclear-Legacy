package com.sqc.nuclearsq.reactor;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.registry.CatalogRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class XenonFilterBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    private static final VoxelShape SHAPE = com.sqc.nuclearsq.compat.block.SqBlock.box(1, 0, 1, 15, 15, 15);

    public XenonFilterBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState oldState, boolean movedByPiston) {
        super.onPlace(state, world, pos, oldState, movedByPiston);
        XenonFilterBlockEntity.register(world, pos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
            EnumHand hand, RayTraceResult hit) {
        if (!com.sqc.nuclearsq.compat.M12.is(stack, CatalogRegistry.ITEM_MAP.get("carbon_filter_sqc").get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (!(world.getTileEntity(pos) instanceof XenonFilterBlockEntity be)) return ItemInteractionResult.FAIL;
        if (be.insert()) {
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.filter_inserted"), true);
        } else {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.xenon_filter.full", XenonFilterBlockEntity.SLOTS), true);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof XenonFilterBlockEntity be) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.xenon_filter.status", be.filters(), XenonFilterBlockEntity.SLOTS,
                    be.leftPercent(), be.energy().getEnergyStored(), be.energy().getMaxEnergyStored()), true);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && !world.isRemote && world.getTileEntity(pos) instanceof XenonFilterBlockEntity be && be.filters() > 1) {
            net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(CatalogRegistry.ITEM_MAP.get("carbon_filter_sqc").get(), be.filters() - 1));
        }
        super.onRemove(state, world, pos, newState, moved);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new XenonFilterBlockEntity(pos, state);
    }
}
