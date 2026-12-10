package com.sqc.nuclearsq.compat.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** 1.21 Window (mc.getWindow()) on 1.12 display + ScaledResolution */
public final class Window {
    private static final Window INSTANCE = new Window();
    public static Window get() { return INSTANCE; }
    private Window() {}
    private static Minecraft mc() { return Minecraft.getMinecraft(); }
    public int getGuiScaledWidth() { return new ScaledResolution(mc()).getScaledWidth(); }
    public int getGuiScaledHeight() { return new ScaledResolution(mc()).getScaledHeight(); }
    public double getGuiScale() { return new ScaledResolution(mc()).getScaleFactor(); }
    public int getScreenWidth() { return mc().displayWidth; }
    public int getScreenHeight() { return mc().displayHeight; }
    public int getWidth() { return mc().displayWidth; }
    public int getHeight() { return mc().displayHeight; }
    /** GLFW window handle stand-in (1.12 has one LWJGL2 display) */
    public long getWindow() { return 0L; }
}
