package com.sqc.nuclearsq.particle;

import com.sqc.nuclearsq.compat.block.TooltipContext;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class ParticleUpgradeItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public final ParticleClasses.Upgrade kind;

    public ParticleUpgradeItem(ParticleClasses.Upgrade kind, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
        this.kind = kind;
    }

    @Nullable
    public static ParticleClasses.Upgrade kindOf(ItemStack stack) {
        return stack.getItem() instanceof ParticleUpgradeItem u ? u.kind : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        super.appendHoverText(stack, ctx, tip, flag);
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.particle_upgrade." + kind.key).withStyle(TextFormatting.GRAY));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.particle_upgrade.max", ParticleClasses.get().max(kind)).withStyle(TextFormatting.DARK_GRAY));
    }
}
