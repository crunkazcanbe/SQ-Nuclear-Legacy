package com.sqc.nuclearsq.storage;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class AssemblerTempoItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public AssemblerTempoItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props.stacksTo(StorageValues.assembler().tempoMax()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        StorageValues.Assembler v = StorageValues.assembler();
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.assembler_tempo.max", v.tempoMax()).withStyle(TextFormatting.GRAY));
        int n = Math.min(stack.getCount(), v.tempoMax());
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.assembler_tempo.stack", n, v.speed(n), v.power(n)).withStyle(TextFormatting.DARK_GRAY));
    }
}
