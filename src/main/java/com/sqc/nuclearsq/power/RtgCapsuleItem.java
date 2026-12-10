package com.sqc.nuclearsq.power;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class RtgCapsuleItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    private final int peak, stepTicks;

    public RtgCapsuleItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        this(props, RtgBlockEntity.PEAK, RtgBlockEntity.STEP_TICKS);
    }

    public RtgCapsuleItem(com.sqc.nuclearsq.compat.reg.ItemProps props, int peak, int stepTicks) {
        super(props.durability(RtgBlockEntity.CAPSULE_STEPS));
        this.peak = peak;
        this.stepTicks = stepTicks;
    }

    public int peak() { return peak; }

    public int stepTicks() { return stepTicks; }

    public int rateFor(int damage) {
        if (damage >= RtgBlockEntity.CAPSULE_STEPS) return 0;
        return (int) Math.round(peak * Math.pow(0.5, damage / (double) RtgBlockEntity.HALF_LIFE_STEPS));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<ITextComponent> tooltip, ITooltipFlag flag) {
        int d = stack.getItemDamage();
        int left = Math.round(100f * (RtgBlockEntity.CAPSULE_STEPS - Math.min(RtgBlockEntity.CAPSULE_STEPS, d)) / RtgBlockEntity.CAPSULE_STEPS);
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(getTranslationKey() + ".tip", rateFor(d), left).withStyle(TextFormatting.GRAY));
    }
}
