package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.EnumAction;
import net.minecraft.world.World;

public class MedicineItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public static final double REDUCE_SV = RadiationValues.MEDICINE_REDUCE_SV;

    public MedicineItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Override
    public EnumAction getUseAnimation(ItemStack stack) {
        return EnumAction.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, EntityLivingBase entity) {
        return 32;
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, World world, EntityLivingBase entity) {
        if (!world.isRemote) {
            RadiationManager.reduceDose(entity, REDUCE_SV);
            RadiationManager.takeMedicine(entity);
            if (entity instanceof EntityPlayerMP sp) {
                sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.medicine", RadiationValues.MEDICINE_PROTECT_TICKS / 1200), true);
            }
        }
        if (entity instanceof EntityPlayer pl && pl.capabilities.isCreativeMode) return stack;
        stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.medicine").withStyle(TextFormatting.GRAY));
    }
}
