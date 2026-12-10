package com.sqc.nuclearsq.machine;

import com.sqc.nuclearsq.registry.TestSourceRegistry;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

public class CreativeSourceBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    private final boolean energy;

    public CreativeSourceBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, boolean energy) {
        super(properties);
        this.energy = energy;
    }

    public boolean energy() {
        return energy;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new CreativeSourceBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != TestSourceRegistry.SOURCE_BE.get()) return null;
        return (l, p, s, be) -> ((CreativeSourceBlockEntity) be).serverTick();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos,
                                              EntityPlayer player, EnumHand hand, RayTraceResult hit) {
        if (energy || stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        FluidStack fs = FluidUtil.getFluidContained(stack);
        if (com.sqc.nuclearsq.compat.M12.isEmpty(fs)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!world.isRemote && world.getTileEntity(pos) instanceof CreativeSourceBlockEntity be) {
            be.setFluid(fs.getFluid());
            player.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.creative_source.fluid", com.sqc.nuclearsq.compat.M12.getTextComponent(fs)));
        }
        return ItemInteractionResult.sidedSuccess(world.isRemote);
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof CreativeSourceBlockEntity be) {
            player.sendMessage(energy
                    ? new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.creative_source.energy")
                    : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.creative_source.fluid", com.sqc.nuclearsq.compat.M12.getTextComponent(new FluidStack(be.fluid(), 1))));
        }
        return EnumActionResult.SUCCESS;
    }
}
