package com.sqc.nuclearsq.transport;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.GlobalPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import com.sqc.nuclearsq.compat.item.UseOnContext;
import net.minecraft.world.World;

public class OverheadWireItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public OverheadWireItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Nullable
    private static BlockPos pending(ItemStack stack, World world) {
        GlobalPos from = com.sqc.nuclearsq.compat.item.Components.get(stack, ModDataComponents.GRID_FROM.get());
        return from == null || from.dimension() != world.provider.getDimension() ? null : from.pos();
    }

    private static void setPending(ItemStack stack, @Nullable BlockPos pos, World world) {
        if (pos == null) com.sqc.nuclearsq.compat.item.Components.remove(stack, ModDataComponents.GRID_FROM.get());
        else com.sqc.nuclearsq.compat.item.Components.set(stack, ModDataComponents.GRID_FROM.get(), GlobalPos.of(world.provider.getDimension(), pos.toImmutable()));
    }

    @Override
    public EnumActionResult useOn(UseOnContext ctx) {
        World world = ctx.getLevel();
        EntityPlayer p = ctx.getPlayer();
        GridNode node = GridNode.at(world, ctx.getClickedPos());
        if (node == null || p == null) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        ItemStack stack = ctx.getHeldItem();
        BlockPos here = node.nodePos();
        if (p.isSneaking()) {
            int back = GridNode.unlinkAll(world, node);
            if (back > 0 && !p.isCreative()) {
                ItemStack give = new ItemStack(this, back);
                if (!p.inventory.addItemStackToInventory(give)) com.sqc.nuclearsq.compat.M12.drop(p, give, false);
            }
            setPending(stack, null, world);
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.unlinked", back), true);
            return EnumActionResult.SUCCESS;
        }
        BlockPos from = pending(stack, world);
        GridNode start = from == null || !world.isBlockLoaded(from) && from.distanceSq(here) > (double) LargePowerMastBlock.SPAN * LargePowerMastBlock.SPAN
                ? null : GridNode.node(world, from);
        if (start == null || start == node) {
            setPending(stack, here, world);
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.start"), true);
            return EnumActionResult.SUCCESS;
        }
        if (start.links().contains(here)) {
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.already").withStyle(TextFormatting.RED), true);
            return EnumActionResult.SUCCESS;
        }
        int span = GridNode.span(start, node);
        if (from.distanceSq(here) > (double) span * span) {
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.too_far", span)
                    .withStyle(TextFormatting.RED), true);
            return EnumActionResult.SUCCESS;
        }
        int cost = GridNode.wireCost(from, here);
        if (!p.isCreative() && stack.getCount() < cost) {
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.need", cost).withStyle(TextFormatting.RED), true);
            return EnumActionResult.SUCCESS;
        }
        GridNode.link(start, node);
        int len = (int) Math.round(Math.sqrt(from.distanceSq(here)));
        setPending(stack, here, world);
        if (!p.isCreative()) stack.shrink(cost);
        p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.linked", len, cost), true);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer p, EnumHand hand) {
        ItemStack stack = p.getHeldItem(hand);
        if (!p.isSneaking() || pending(stack, world) == null) return new ActionResult<>(EnumActionResult.PASS, stack);
        if (!world.isRemote) {
            setPending(stack, null, world);
            p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.grid.cleared"), true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return com.sqc.nuclearsq.compat.item.Components.has(stack, ModDataComponents.GRID_FROM.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.overhead_wire_sqc.tip", GridNode.BLOCKS_PER_WIRE,
                GridNode.MAX_SPAN).withStyle(TextFormatting.GRAY));
    }
}
