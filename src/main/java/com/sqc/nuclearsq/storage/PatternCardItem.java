package com.sqc.nuclearsq.storage;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class PatternCardItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public PatternCardItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Nullable
    public static Pattern pattern(ItemStack stack) {
        return stack.getItem() instanceof PatternCardItem ? com.sqc.nuclearsq.compat.item.Components.get(stack, ModDataComponents.PATTERN.get()) : null;
    }

    public static boolean isBlank(ItemStack stack) {
        return stack.getItem() instanceof PatternCardItem && !com.sqc.nuclearsq.compat.item.Components.has(stack, ModDataComponents.PATTERN.get());
    }

    public static ItemStack write(ItemStack blank, Pattern p) {
        ItemStack card = com.sqc.nuclearsq.compat.Vecs.copyWithCount(blank, 1);
        com.sqc.nuclearsq.compat.item.Components.set(card, ModDataComponents.PATTERN.get(), p);
        return card;
    }

    @Override
    public ITextComponent getName(ItemStack stack) {
        Pattern p = pattern(stack);
        return p == null ? super.getName(stack)
                : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.pattern_card_sqc.encoded", p.output().item().getTextComponent());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return pattern(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        Pattern p = pattern(stack);
        if (p == null) {
            lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.pattern_card.blank").withStyle(TextFormatting.GRAY));
            return;
        }
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.pattern_card.output", p.output().count(), p.output().item().getTextComponent())
                .withStyle(TextFormatting.GREEN));
        lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.pattern_card.inputs").withStyle(TextFormatting.GRAY));
        for (Pattern.Part in : p.inputs()) {
            lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.pattern_card.line", in.count(), in.item().getTextComponent())
                    .withStyle(TextFormatting.DARK_GRAY));
        }
        for (Pattern.Part r : p.remainders()) {
            lines.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.pattern_card.remainder", r.count(), r.item().getTextComponent())
                    .withStyle(TextFormatting.DARK_GRAY));
        }
    }

    /** 1.21 DataComponents.MAX_STACK_SIZE = 1 on written cards */
    @Override
    public int getItemStackLimit(ItemStack stack) {
        return com.sqc.nuclearsq.compat.item.Components.has(stack, ModDataComponents.PATTERN.get()) ? 1 : super.getItemStackLimit(stack);
    }
}
