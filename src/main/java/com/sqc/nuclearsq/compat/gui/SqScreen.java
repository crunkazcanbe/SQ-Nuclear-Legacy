package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** 1.21 Screen on 1.12 GuiScreen: subclasses override render / mouseClicked / keyPressed ... with 1.21 signatures */
public abstract class SqScreen extends GuiScreen {
    protected final ITextComponent title;
    protected FontRenderer font;
    protected Minecraft minecraft;
    final ScreenBridge bridge = new ScreenBridge();

    protected SqScreen(ITextComponent title) {
        this.title = title;
        this.minecraft = Minecraft.getMinecraft();
        this.font = minecraft.fontRenderer;
    }
    public ITextComponent getTitle() { return title; }

    // ---- 1.21 API ----
    protected void init() {}
    public void render(GuiGraphics g, int mx, int my, float pt) { bridge.render(g, mx, my, pt); }
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { drawDefaultBackground(); }
    public boolean mouseClicked(double x, double y, int b) { return bridge.click(x, y, b); }
    public boolean mouseReleased(double x, double y, int b) { return false; }
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) { return false; }
    public boolean mouseScrolled(double x, double y, double sx, double sy) { return false; }
    public void mouseMoved(double x, double y) {}
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256 && shouldCloseOnEsc()) { onClose(); return true; }
        return false;
    }
    public boolean keyReleased(int key, int scan, int mods) { return false; }
    public boolean charTyped(char c, int mods) { return false; }
    public void tick() {}
    public void removed() {}
    public void onClose() { minecraft.displayGuiScreen(null); }
    public boolean isPauseScreen() { return true; }
    public boolean shouldCloseOnEsc() { return true; }
    protected <T extends Widget> T addRenderableWidget(T w) { bridge.widgets.add(w); return w; }
    protected <T extends Widget> T addWidget(T w) { bridge.widgets.add(w); return w; }
    protected void removeWidget(Widget w) { bridge.widgets.remove(w); }
    protected void clearWidgets() { bridge.widgets.clear(); }
    protected void rebuildWidgets() { clearWidgets(); init(); }
    public void setFocused(Widget w) { bridge.setFocus(w); }
    public Widget getFocused() { return bridge.focused; }
    /** 1.21: called after init() */
    protected void setInitialFocus() {}
    protected void setInitialFocus(Widget w) { setFocused(w); }
    public void init(net.minecraft.client.Minecraft mc, int w, int h) { setWorldAndResolution(mc, w, h); }
    public static boolean hasShiftDown() { return isShiftKeyDown(); }
    public static boolean hasControlDown() { return isCtrlKeyDown(); }
    public static boolean hasAltDown() { return isAltKeyDown(); }

    // ---- 1.12 hooks ----
    @Override public void initGui() { Keyboard.enableRepeatEvents(true); bridge.widgets.clear(); init(); setInitialFocus(); }
    @Override public void drawScreen(int mx, int my, float pt) { render(new GuiGraphics(this), mx, my, pt); }
    @Override protected void mouseClicked(int x, int y, int b) throws IOException { mouseClicked((double) x, (double) y, b); }
    @Override protected void mouseReleased(int x, int y, int b) { mouseReleased((double) x, (double) y, b); }
    private int lastDragX, lastDragY;
    @Override protected void mouseClickMove(int x, int y, int b, long t) {
        mouseDragged(x, y, b, x - lastDragX, y - lastDragY); lastDragX = x; lastDragY = y;
    }
    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int mx = Mouse.getEventX() * width / mc.displayWidth, my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        lastDragX = Mouse.getEventButtonState() ? mx : lastDragX; lastDragY = Mouse.getEventButtonState() ? my : lastDragY;
        if (wheel != 0) mouseScrolled(mx, my, 0, Math.signum(wheel));
        else if (Mouse.getEventButton() == -1) mouseMoved(mx, my);
    }
    @Override protected void keyTyped(char c, int key) throws IOException {
        if (bridge.typeRaw(c, key)) return;
        if (key != 0 && keyPressed(Keys.toGlfw(key), key, Keys.mods())) return;
        if (c >= 32 && c != 127) charTyped(c, Keys.mods());
    }
    @Override public void updateScreen() { bridge.tick(); tick(); }
    @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); removed(); }
    @Override public boolean doesGuiPauseGame() { return isPauseScreen(); }
}
