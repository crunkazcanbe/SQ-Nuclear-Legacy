package com.sqc.nuclearsq.reactor;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.block.Block;

public class FuelRodBlockItem extends com.sqc.nuclearsq.compat.item.SqBlockItem {
    public FuelRodBlockItem(Block block, com.sqc.nuclearsq.compat.reg.ItemProps properties) {
        super(block, properties);
    }

    public static int charge(ItemStack stack) {
        if (unloaded(stack)) return 0;
        return com.sqc.nuclearsq.compat.item.Components.getOrDefault(stack, ModDataComponents.FUEL_CHARGE.get(), FuelRodBlockEntity.UNIT);
    }

    public static boolean mox(ItemStack stack) {
        return com.sqc.nuclearsq.compat.item.Components.has(stack, ModDataComponents.FUEL_MOX.get());
    }

    public static boolean unloaded(ItemStack stack) {
        return com.sqc.nuclearsq.compat.item.Components.has(stack, ModDataComponents.FUEL_UNLOADED.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<ITextComponent> tooltip, ITooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (unloaded(stack)) {
            tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.fuel_rod_block_sqc.unloaded").withStyle(net.minecraft.util.text.TextFormatting.AQUA));
            return;
        }
        if (mox(stack)) tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.fuel_rod_block_sqc.mox").withStyle(net.minecraft.util.text.TextFormatting.LIGHT_PURPLE));
        int remaining = charge(stack);
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.fuel_rod_block_sqc.charge",
                Math.round(remaining * 100f / FuelRodBlockEntity.UNIT)));
        if (remaining <= 0) {
            tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.fuel_rod_block_sqc.spent").withStyle(net.minecraft.util.text.TextFormatting.GOLD));
        }
    }
}
