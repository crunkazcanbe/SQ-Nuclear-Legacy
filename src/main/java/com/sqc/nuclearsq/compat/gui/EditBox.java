package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.ITextComponent;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** 1.21 EditBox on 1.12 GuiTextField */
public class EditBox extends GuiTextField implements Widget {
    private Consumer<String> responder;
    private Predicate<String> filter = s -> true;
    private String hint;

    public EditBox(FontRenderer font, int x, int y, int w, int h, ITextComponent msg) { super(0, font, x, y, w, h); }
    public EditBox(FontRenderer font, int x, int y, int w, int h, EditBox old, ITextComponent msg) {
        this(font, x, y, w, h, msg);
        if (old != null) setValue(old.getValue());
    }

    public void setValue(String s) { setText(s); if (responder != null) responder.accept(getText()); }
    public String getValue() { return getText(); }
    public void setResponder(Consumer<String> r) { responder = r; }
    public void setFilter(Predicate<String> f) { filter = f; setValidator(f::test); }
    public void setBordered(boolean b) { setEnableBackgroundDrawing(b); }
    public void setTextColor(int c) { super.setTextColor(c); }
    public void setTextColorUneditable(int c) { setDisabledTextColour(c); }
    private boolean enabled = true;
    public void setEditable(boolean e) { enabled = e; setEnabled(e); }
    public void setHint(ITextComponent h) { hint = h.getFormattedText(); }
    public void setX(int v) { x = v; }
    public void setY(int v) { y = v; }
    public int getX() { return x; }
    public int getY() { return y; }
    public void setWidth(int w) { width = w; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public void moveCursorToEnd(boolean sel) { setCursorPositionEnd(); }
    public void insertText(String s) { writeText(s); }
    public void setMaxLength(int n) { setMaxStringLength(n); }
    public boolean canConsumeInput() { return getVisible() && isFocused() && enabled; }
    public boolean isVisible() { return getVisible(); }

    @Override public boolean isFocused() { return super.isFocused(); }
    public boolean isMouseOver(double mx, double my) { return getVisible() && mx >= x && mx < x + width && my >= y && my < y + height; }
    @Override public void setFocused(boolean f) { super.setFocused(f); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) { renderWidget(g, mx, my, pt); }
    /** 1.21 AbstractWidget.renderWidget: override to draw differently (or nothing) */
    public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        drawTextBox();
        if (hint != null && getText().isEmpty() && !isFocused()) g.drawString(com.sqc.nuclearsq.compat.gui.Mc.font(), hint, x + 4, y + (height - 8) / 2, 0x707070, false);
    }
    @Override
    public boolean mouseClicked(double mx, double my, int b) { return super.mouseClicked((int) mx, (int) my, b); }
    @Override
    public boolean charTyped(char c, int mods) {
        if (!isFocused()) return false;
        String before = getText();
        boolean r = textboxKeyTyped(c, 0);
        if (responder != null && !before.equals(getText())) responder.accept(getText());
        return r;
    }
    /** keys come in as GLFW codes from SqScreen; GuiTextField wants LWJGL2: SqScreen forwards raw keys via typeRaw */
    public boolean typeRaw(char c, int lwjglKey) {
        if (!isFocused()) return false;
        String before = getText();
        boolean r = textboxKeyTyped(c, lwjglKey);
        if (responder != null && !before.equals(getText())) responder.accept(getText());
        return r;
    }
    @Override public void tick() { updateCursorCounter(); }
}
