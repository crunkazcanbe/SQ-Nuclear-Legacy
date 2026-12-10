package com.sqc.nuclearsq.compat.menu;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.text.ITextComponent;

public final class SimpleMenuProvider implements MenuProvider {
    @FunctionalInterface
    public interface Ctor { SqMenu create(int windowId, InventoryPlayer inv, EntityPlayer player); }
    private final Ctor ctor; private final ITextComponent title;
    public SimpleMenuProvider(Ctor ctor, ITextComponent title) { this.ctor = ctor; this.title = title; }
    public ITextComponent getDisplayName() { return title; }
    public SqMenu createMenu(int id, InventoryPlayer inv, EntityPlayer p) { return ctor.create(id, inv, p); }
}
