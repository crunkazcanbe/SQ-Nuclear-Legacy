package com.sqc.nuclearsq.turbine;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;

import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class TurbinePortBlock extends TurbinePartBlock implements EntityBlock {
    private final TurbinePortType type;

    public TurbinePortBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, TurbinePortType type) {
        super(properties);
        this.type = type;
    }

    public TurbinePortType type() {
        return type;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new TurbinePortBlockEntity(pos, state);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof TurbinePortBlockEntity be) {
            be.sendInfo(player);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos,
                                              EntityPlayer player, EnumHand hand, RayTraceResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }
}
