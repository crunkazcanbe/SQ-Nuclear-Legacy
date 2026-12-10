package com.sqc.nuclearsq.storage;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class ComputeModuleItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public final String valuesId;

    public ComputeModuleItem(com.sqc.nuclearsq.compat.reg.ItemProps props, String valuesId) {
        super(props.stacksTo(16));
        this.valuesId = valuesId;
    }

    public StorageValues.Compute values() {
        return StorageValues.module(valuesId);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        StorageValues.Compute c = values();
        if (c.cpu() > 0) lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.compute.cpu", c.cpu()).withStyle(TextFormatting.GRAY));
        if (c.ram() > 0) lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.compute.ram", StorageValues.gb(c.ram())).withStyle(TextFormatting.GRAY));
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.drive.power", c.fePerTick()).withStyle(TextFormatting.DARK_GRAY));
    }
}
