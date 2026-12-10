package com.sqc.nuclearsq.particle;

import com.sqc.nuclearsq.compat.block.TooltipContext;
import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class ParticleClassCardItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public final int tier;

    public ParticleClassCardItem(int tier, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
        this.tier = tier;
    }

    public static int tierOf(ItemStack stack) {
        return stack.getItem() instanceof ParticleClassCardItem c ? c.tier : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        super.appendHoverText(stack, ctx, tip, flag);
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.particle_card." + ParticleClasses.CARDS.get(tier - 1)).withStyle(TextFormatting.GRAY));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.particle_card.slot").withStyle(TextFormatting.DARK_GRAY));
    }
}
