package com.sqc.nuclearsq.compat.jei;

import net.minecraft.item.ItemStack;

/** JEI hookup comes later (HEI in the Pride pack); until then: "JEI not present" */
public final class JeiBridge {
    private JeiBridge() {}
    public static boolean showRecipe(ItemStack stack) { return false; }
}
