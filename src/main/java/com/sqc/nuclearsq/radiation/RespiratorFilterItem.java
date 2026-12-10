package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ActionResult;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

public class RespiratorFilterItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    private final boolean combo;

    public RespiratorFilterItem(com.sqc.nuclearsq.compat.reg.ItemProps props, boolean combo) {
        super(props);
        this.combo = combo;
    }

    public boolean combo() {
        return combo;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack filter = player.getHeldItem(hand);
        ItemStack mask = player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        if (!(mask.getItem() instanceof RespiratorItem)) {
            if (!world.isRemote) RespiratorItem.message(player, "message.nuclearsq.filter_no_mask");
            return new ActionResult<>(net.minecraft.util.EnumActionResult.FAIL, filter);
        }
        if (world.isRemote) return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, filter);
        return RespiratorItem.insert(player, mask, filter) ? new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, filter) : new ActionResult<>(net.minecraft.util.EnumActionResult.FAIL, filter);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(combo ? "tooltip.nuclearsq.respirator_filter_iodine" : "tooltip.nuclearsq.respirator_filter", RespiratorItem.FILTER_SECONDS / 60).withStyle(TextFormatting.GRAY));
    }
}
