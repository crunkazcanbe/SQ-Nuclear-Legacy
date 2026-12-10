package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.EnumAction;
import net.minecraft.world.World;

public class IodineItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public static final int USE_TICKS = 20;

    public IodineItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Override
    public EnumAction getUseAnimation(ItemStack stack) {
        return EnumAction.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack, EntityLivingBase entity) {
        return USE_TICKS;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, World world, EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer pl)) return stack;
        if (!world.isRemote) RadiationManager.takeIodine(pl);
        if (!pl.capabilities.isCreativeMode) stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.iodine_tablets").withStyle(TextFormatting.GRAY));
    }
}
