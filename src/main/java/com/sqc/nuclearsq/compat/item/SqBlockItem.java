package com.sqc.nuclearsq.compat.item;

import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import com.sqc.nuclearsq.compat.reg.ItemProps;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 1.21 BlockItem on 1.12: subclasses may override place(BlockPlaceContext); ctx.getClickedPos() is the placement cell like 1.21 */
public class SqBlockItem extends ItemBlock {
    public SqBlockItem(Block block, ItemProps p) {
        super(block);
        if (p != null) setMaxStackSize(p.maxStack());
        setCreativeTab(com.sqc.nuclearsq.NuclearSQ.TAB);
    }

    /** null = vanilla placement */
    public EnumActionResult place(BlockPlaceContext ctx) { return null; }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing face, float hx, float hy, float hz) {
        BlockPos at = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(face);
        EnumActionResult r = place(new BlockPlaceContext(world, at, face, hx + pos.getX() - at.getX(), hy + pos.getY() - at.getY(), hz + pos.getZ() - at.getZ(), player, hand));
        return r != null ? r : super.onItemUse(player, world, pos, hand, face, hx, hy, hz);
    }

    // 1.21 tooltip API -> 1.12 addInformation (the block's own addInformation still runs first)
    public void appendHoverText(ItemStack stack, com.sqc.nuclearsq.compat.block.TooltipContext ctx, java.util.List<net.minecraft.util.text.ITextComponent> tip,
                                net.minecraft.client.util.ITooltipFlag flag) {}
    @Override
    public void addInformation(ItemStack stack, World world, java.util.List<String> tooltip, net.minecraft.client.util.ITooltipFlag flag) {
        super.addInformation(stack, world, tooltip, flag);
        java.util.List<net.minecraft.util.text.ITextComponent> c = new java.util.ArrayList<>();
        appendHoverText(stack, new com.sqc.nuclearsq.compat.block.TooltipContext(world), c, flag);
        for (net.minecraft.util.text.ITextComponent t : c) tooltip.add(t.getFormattedText());
    }
}
