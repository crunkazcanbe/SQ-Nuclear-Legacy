package com.sqc.nuclearsq.compat.gui;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.ITextComponent;

import java.util.List;

/** font.split(text, width): 1.21 returns FormattedCharSequence lines, here plain formatted Strings */
public final class Fonts {
    private Fonts() {}
    public static List<String> split(FontRenderer f, ITextComponent text, int width) { return f.listFormattedStringToWidth(text.getFormattedText(), width); }
    public static List<String> split(FontRenderer f, String text, int width) { return f.listFormattedStringToWidth(text, width); }

    /** 1.21 Font.DisplayMode */
    public enum DisplayMode { NORMAL, SEE_THROUGH, POLYGON_OFFSET }

    /**
     * 1.21 font.drawInBatch(text, x, y, color, shadow, pose, buffers, mode, bgColor, light): drawn at once with the pose matrix
     * (1.12 fonts are immediate). SEE_THROUGH draws through blocks, POLYGON_OFFSET pulls the text off its panel.
     */
    public static float drawInBatch(FontRenderer f, String text, float x, float y, int color, boolean shadow, org.joml.Matrix4f pose,
                                    Object buffers, DisplayMode mode, int bgColor, int light) {
        java.nio.FloatBuffer fb = org.lwjgl.BufferUtils.createFloatBuffer(16);
        pose.get(fb);
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.multMatrix(fb);
        if (mode == DisplayMode.SEE_THROUGH) net.minecraft.client.renderer.GlStateManager.disableDepth();
        if (mode == DisplayMode.POLYGON_OFFSET) { net.minecraft.client.renderer.GlStateManager.enablePolygonOffset(); net.minecraft.client.renderer.GlStateManager.doPolygonOffset(-1F, -10F); }
        net.minecraft.client.renderer.GlStateManager.disableLighting();
        if ((bgColor >>> 24) != 0) {
            int w = f.getStringWidth(text);
            net.minecraft.client.gui.Gui.drawRect((int) x - 1, (int) y - 1, (int) x + w + 1, (int) y + f.FONT_HEIGHT, bgColor);
        }
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        float end = f.drawString(text, x, y, (color >>> 24) == 0 ? color | 0xFF000000 : color, shadow);
        if (mode == DisplayMode.POLYGON_OFFSET) net.minecraft.client.renderer.GlStateManager.disablePolygonOffset();
        if (mode == DisplayMode.SEE_THROUGH) net.minecraft.client.renderer.GlStateManager.enableDepth();
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        return end;
    }
    public static float drawInBatch(FontRenderer f, ITextComponent text, float x, float y, int color, boolean shadow, org.joml.Matrix4f pose,
                                    Object buffers, DisplayMode mode, int bgColor, int light) {
        return drawInBatch(f, text.getFormattedText(), x, y, color, shadow, pose, buffers, mode, bgColor, light);
    }
    /** font.width(x) for String / Component / FormattedCharSequence */
    public static int width(net.minecraft.client.gui.FontRenderer f, String s) { return f.getStringWidth(s); }
    public static int width(net.minecraft.client.gui.FontRenderer f, net.minecraft.util.text.ITextComponent c) { return f.getStringWidth(c.getFormattedText()); }
    public static int width(net.minecraft.client.gui.FontRenderer f, FormattedCharSequence c) { return f.getStringWidth(c.text()); }
}
