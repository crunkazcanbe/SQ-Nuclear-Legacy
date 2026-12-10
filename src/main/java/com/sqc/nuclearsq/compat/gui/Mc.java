package com.sqc.nuclearsq.compat.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

public final class Mc {
    private Mc() {}
    public static FontRenderer font() { return Minecraft.getMinecraft().fontRenderer; }
}
