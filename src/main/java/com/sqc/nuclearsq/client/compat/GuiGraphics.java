package com.sqc.nuclearsq.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * 1.12 stand-in for 1.21's GuiGraphics, same method names and argument order, so SQ Nuclear's
 * screens (drawn almost entirely with fill/drawString) port line for line and look identical.
 */
public class GuiGraphics {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final GuiScreen screen;
    private final PoseStack pose = new PoseStack();
    private final Deque<int[]> scissors = new ArrayDeque<>();

    public GuiGraphics(GuiScreen screen) { this.screen = screen; }

    public PoseStack pose() { return this.pose; }

    public int guiWidth() { return new ScaledResolution(this.mc).getScaledWidth(); }
    public int guiHeight() { return new ScaledResolution(this.mc).getScaledHeight(); }

    public void fill(int x1, int y1, int x2, int y2, int argb) { Gui.drawRect(x1, y1, x2, y2, argb); }

    public void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        color(top); GL11.glVertex2f(x2, y1); GL11.glVertex2f(x1, y1);
        color(bottom); GL11.glVertex2f(x1, y2); GL11.glVertex2f(x2, y2);
        GL11.glEnd();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void color(int argb) {
        GL11.glColor4f((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
    }

    public int drawString(FontRenderer font, String text, int x, int y, int color) { return drawString(font, text, x, y, color, true); }

    public int drawString(FontRenderer font, String text, int x, int y, int color, boolean shadow) {
        if ((color & 0xFC000000) == 0) color |= 0xFF000000; // 1.21 treats alpha 0 as opaque
        return font.drawString(text, x, y, color, shadow);
    }

    public void drawCenteredString(FontRenderer font, String text, int x, int y, int color) {
        drawString(font, text, x - font.getStringWidth(text) / 2, y, color, true);
    }

    public int drawString(FontRenderer font, net.minecraft.util.text.ITextComponent text, int x, int y, int color) { return drawString(font, text.getFormattedText(), x, y, color, true); }
    public int drawString(FontRenderer font, net.minecraft.util.text.ITextComponent text, int x, int y, int color, boolean shadow) { return drawString(font, text.getFormattedText(), x, y, color, shadow); }
    public void drawCenteredString(FontRenderer font, net.minecraft.util.text.ITextComponent text, int x, int y, int color) { drawCenteredString(font, text.getFormattedText(), x, y, color); }
    public void renderTooltip(FontRenderer font, List<String> lines, int x, int y) { renderComponentTooltip(font, lines, x, y); }
    public void renderTooltip(FontRenderer font, net.minecraft.util.text.ITextComponent line, int x, int y) { renderTooltip(font, line.getFormattedText(), x, y); }
    public void renderComponentTooltipC(FontRenderer font, List<? extends net.minecraft.util.text.ITextComponent> lines, int x, int y) {
        java.util.List<String> l = new java.util.ArrayList<>(); for (net.minecraft.util.text.ITextComponent c : lines) l.add(c.getFormattedText());
        renderComponentTooltip(font, l, x, y);
    }

    public int drawString(FontRenderer font, com.sqc.nuclearsq.compat.gui.FormattedCharSequence text, int x, int y, int color) { return drawString(font, text.text(), x, y, color, true); }
    public int drawString(FontRenderer font, com.sqc.nuclearsq.compat.gui.FormattedCharSequence text, int x, int y, int color, boolean shadow) { return drawString(font, text.text(), x, y, color, shadow); }
    public void renderTooltipSeq(FontRenderer font, List<com.sqc.nuclearsq.compat.gui.FormattedCharSequence> lines, int x, int y) {
        java.util.List<String> l = new java.util.ArrayList<>(); for (com.sqc.nuclearsq.compat.gui.FormattedCharSequence c : lines) l.add(c.text());
        renderComponentTooltip(font, l, x, y);
    }

    /** one flat-coloured quad in gui coordinates (1.21 bufferSource().getBuffer(RenderType.gui()) + 4 vertices) */
    public void quad(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int argb) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glBegin(GL11.GL_QUADS);
        color(argb);
        GL11.glVertex2f(x1, y1); GL11.glVertex2f(x2, y2); GL11.glVertex2f(x3, y3); GL11.glVertex2f(x4, y4);
        GL11.glEnd();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    public void setColor(float r, float g, float b, float a) { GlStateManager.color(r, g, b, a); }

    public void blit(ResourceLocation tex, int x, int y, int u, int v, int w, int h) { blit(tex, x, y, u, v, w, h, 256, 256); }

    public void blit(ResourceLocation tex, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        this.mc.getTextureManager().bindTexture(tex);
        GlStateManager.enableBlend();
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, w, h, texW, texH);
    }

    public void blit(ResourceLocation tex, int x, int y, int w, int h, float u, float v, int uw, int vh, int texW, int texH) {
        this.mc.getTextureManager().bindTexture(tex);
        GlStateManager.enableBlend();
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, uw, vh, w, h, texW, texH);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        this.mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
    }

    public void renderItemDecorations(FontRenderer font, ItemStack stack, int x, int y) {
        this.mc.getRenderItem().renderItemOverlayIntoGUI(font, stack, x, y, null);
    }

    public void renderItemDecorations(FontRenderer font, ItemStack stack, int x, int y, String text) {
        this.mc.getRenderItem().renderItemOverlayIntoGUI(font, stack, x, y, text);
    }

    public void renderTooltip(FontRenderer font, ItemStack stack, int x, int y) {
        GuiUtils.preItemToolTip(stack);
        GuiUtils.drawHoveringText(stack, this.screen.getItemToolTip(stack), x, y, guiWidth(), guiHeight(), -1, font);
        GuiUtils.postItemToolTip();
    }

    public void renderComponentTooltip(FontRenderer font, List<String> lines, int x, int y) {
        GuiUtils.drawHoveringText(lines, x, y, guiWidth(), guiHeight(), -1, font);
    }

    public void renderTooltip(FontRenderer font, String line, int x, int y) { renderComponentTooltip(font, java.util.Collections.singletonList(line), x, y); }

    /** nested scissor like 1.21: each box is clipped to the one around it; coordinates are gui pixels */
    public void enableScissor(int x1, int y1, int x2, int y2) {
        int[] box = {x1, y1, x2, y2};
        int[] outer = this.scissors.peek();
        if (outer != null) box = new int[]{Math.max(x1, outer[0]), Math.max(y1, outer[1]), Math.min(x2, outer[2]), Math.min(y2, outer[3])};
        this.scissors.push(box);
        apply(box);
    }

    public void disableScissor() {
        this.scissors.poll();
        int[] outer = this.scissors.peek();
        if (outer == null) GL11.glDisable(GL11.GL_SCISSOR_TEST); else apply(outer);
    }

    private void apply(int[] b) {
        int s = new ScaledResolution(this.mc).getScaleFactor();
        int w = Math.max(0, b[2] - b[0]), h = Math.max(0, b[3] - b[1]);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(b[0] * s, this.mc.displayHeight - (b[1] + h) * s, w * s, h * s);
    }

    /** 1.21 PoseStack over the GL matrix stack */
    public static class PoseStack {
        public void pushPose() { GlStateManager.pushMatrix(); }
        public void popPose() { GlStateManager.popMatrix(); }
        public void translate(double x, double y, double z) { GlStateManager.translate(x, y, z); }
        public void scale(float x, float y, float z) { GlStateManager.scale(x, y, z); }
    }
}
