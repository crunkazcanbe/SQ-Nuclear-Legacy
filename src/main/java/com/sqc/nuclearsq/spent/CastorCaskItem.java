package com.sqc.nuclearsq.spent;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import com.sqc.nuclearsq.compat.item.ItemContainerContents;
import net.minecraft.block.Block;

public class CastorCaskItem extends com.sqc.nuclearsq.compat.item.SqBlockItem {
    public CastorCaskItem(Block block, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<ITextComponent> tooltip, ITooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int[] c = CastorCaskBlockEntity.counts(ItemContainerContents.get(stack).nonEmptyItems());
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.castor_large_sqc.contents", c[0], c[1]).withStyle(TextFormatting.GRAY));
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.castor_large_sqc.tip").withStyle(TextFormatting.DARK_GRAY));
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.castor_large_sqc.size").withStyle(TextFormatting.DARK_GRAY));
    }
}
