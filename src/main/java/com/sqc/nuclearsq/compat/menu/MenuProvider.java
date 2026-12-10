package com.sqc.nuclearsq.compat.menu;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.text.ITextComponent;

public interface MenuProvider {
    ITextComponent getDisplayName();
    SqMenu createMenu(int windowId, InventoryPlayer inv, EntityPlayer player);
}
