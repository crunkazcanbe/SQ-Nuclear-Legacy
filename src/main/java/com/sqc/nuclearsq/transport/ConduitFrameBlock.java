package com.sqc.nuclearsq.transport;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class ConduitFrameBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public ConduitFrameBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                              EnumHand hand, RayTraceResult hit) {
        if (!(stack.getItem() instanceof ItemBlock bi) || !(bi.getBlock() instanceof ConduitBlock c)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (!WrenchItem.mayUse(world, pos, player)) return ItemInteractionResult.FAIL;
        IBlockState now = c.getDefaultState();
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, now, 3);
        if (world.getTileEntity(pos) instanceof ConduitBlockEntity be) be.setFrame(true, null);
        c.refresh(world, pos);
        changed(world, pos, now);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return ItemInteractionResult.SUCCESS;
    }

    static ItemInteractionResult useOnConduit(ItemStack stack, World world, BlockPos pos, EntityPlayer player) {
        if (!(world.getTileEntity(pos) instanceof ConduitBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        IBlockState camo = be.framed() && be.camo() == null ? camo(stack, world, pos) : null;
        boolean frame = !be.framed() && com.sqc.nuclearsq.compat.M12.is(stack, TransportRegistry.CONDUIT_FRAME_ITEM.get());
        if (camo == null && !frame) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (!WrenchItem.mayUse(world, pos, player)) return ItemInteractionResult.FAIL;
        be.setFrame(true, camo);
        if (frame) if (!player.capabilities.isCreativeMode) stack.shrink(1);
        changed(world, pos, camo != null ? camo : TransportRegistry.CONDUIT_FRAME.get().getDefaultState());
        return ItemInteractionResult.SUCCESS;
    }

    static EnumActionResult clearCamo(World world, BlockPos pos, EntityPlayer player) {
        if (!player.isSneaking() || !(world.getTileEntity(pos) instanceof ConduitBlockEntity be) || be.camo() == null) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!WrenchItem.mayUse(world, pos, player)) return EnumActionResult.FAIL;
        IBlockState old = be.camo();
        be.setFrame(true, null);
        changed(world, pos, old);
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    private static IBlockState camo(ItemStack stack, World world, BlockPos pos) {
        if (!(stack.getItem() instanceof ItemBlock bi)) return null;
        Block b = bi.getBlock();
        if (b instanceof EntityBlock || b instanceof ConduitBlock || b instanceof ConduitFrameBlock) return null;
        IBlockState s = b.getDefaultState();
        return s.getRenderType() == net.minecraft.util.EnumBlockRenderType.MODEL && s.isFullCube() ? s : null;
    }

    private static void changed(World world, BlockPos pos, IBlockState look) {
        IBlockState st = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, st, st, 3);
        world.playSound(null, pos, look.getBlock().getSoundType().getPlaceSound(), SoundCategory.BLOCKS, 1f, 1f);
    }
}
