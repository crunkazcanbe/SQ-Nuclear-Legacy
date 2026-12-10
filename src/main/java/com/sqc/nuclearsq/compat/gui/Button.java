package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.text.ITextComponent;

/** 1.21 Button (+ Button.builder) on 1.12 GuiButton */
public class Button extends GuiButton implements Widget {
    @FunctionalInterface public interface OnPress { void onPress(Button b); }
    private final OnPress onPress;
    private ITextComponent message;

    protected Button(int x, int y, int w, int h, ITextComponent msg, OnPress onPress) {
        super(0, x, y, w, h, msg.getFormattedText());
        this.onPress = onPress; this.message = msg;
    }
    public static Builder builder(ITextComponent msg, OnPress onPress) { return new Builder(msg, onPress); }

    public void setMessage(ITextComponent m) { message = m; displayString = m.getFormattedText(); }
    public ITextComponent getMessage() { return message; }
    public void setX(int v) { x = v; } public void setY(int v) { y = v; }
    public int getX() { return x; } public int getY() { return y; }
    public int getWidth() { return width; } public int getHeight() { return height; }
    public void setWidth(int w) { width = w; }
    public boolean isHovered() { return hovered; }
    public boolean isActive() { return enabled; }
    public void setActive(boolean a) { enabled = a; }
    public void setTooltip(Object t) {}
    public void onPress() { if (onPress != null) onPress.onPress(this); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) { drawButton(Minecraft.getMinecraft(), mx, my, pt); }
    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (b != 0 || !mousePressed(Minecraft.getMinecraft(), (int) mx, (int) my)) return false;
        playPressSound(Minecraft.getMinecraft().getSoundHandler());
        onPress();
        return true;
    }

    public static final class Builder {
        private final ITextComponent msg; private final OnPress p; private int x, y, w = 150, h = 20;
        Builder(ITextComponent msg, OnPress p) { this.msg = msg; this.p = p; }
        public Builder bounds(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; return this; }
        public Builder pos(int x, int y) { this.x = x; this.y = y; return this; }
        public Builder size(int w, int h) { this.w = w; this.h = h; return this; }
        public Builder width(int w) { this.w = w; return this; }
        public Builder tooltip(Object t) { return this; }
        public Button build() { return new Button(x, y, w, h, msg, p); }
    }
}
