package com.sqc.nuclearsq.progression;

import com.sqc.nuclearsq.progression.client.ProgressionClient;

import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.util.EnumHand;

public class ProgressionBookItem extends com.sqc.nuclearsq.compat.reg.SqItem {
    public ProgressionBookItem(com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(props);
    }

    @Override
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) ProgressionClient.open();
        return new ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, stack);
    }
}
