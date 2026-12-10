package com.sqc.nuclearsq.compat.reg;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;

/** 1.21 Item.Properties: collected here, applied by SqItem */
public class ItemProps {
    int stacksTo = 64, durability = 0;
    boolean fireResistant;
    EnumRarity rarity = EnumRarity.COMMON;
    Item craftRemainder;
    public ItemProps stacksTo(int n) { stacksTo = n; return this; }
    public int maxStack() { return stacksTo; }
    public ItemProps durability(int d) { durability = d; stacksTo = 1; return this; }
    public ItemProps fireResistant() { fireResistant = true; return this; }
    public ItemProps rarity(EnumRarity r) { rarity = r; return this; }
    public ItemProps craftRemainder(Item i) { craftRemainder = i; return this; }
    /** data components have no 1.12 counterpart at the properties level; defaults live in the stack's NBT */
    public <T> ItemProps component(Object type, T value) { return this; }
    public ItemProps setNoRepair() { return this; }
    public ItemProps food(Object food) { return this; }
    public ItemProps equipmentSlot(Object slot) { return this; }
}
