package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import com.sqc.nuclearsq.compat.menu.SqMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** 1.21 AbstractContainerScreen on 1.12 GuiContainer: renderBg / renderLabels / leftPos / imageWidth ... */
public abstract class SqContainerScreen<T extends SqMenu> extends GuiContainer {
    protected final T menu;
    protected final ITextComponent title;
    protected final ITextComponent playerInventoryTitle;
    protected FontRenderer font;
    protected Minecraft minecraft;
    protected int leftPos, topPos, imageWidth = 176, imageHeight = 166;
    protected int titleLabelX = 8, titleLabelY = 6, inventoryLabelX = 8, inventoryLabelY = 166 - 94;
    final ScreenBridge bridge = new ScreenBridge();

    protected SqContainerScreen(T menu, InventoryPlayer inv, ITextComponent title) {
        super(menu);
        this.menu = menu;
        this.title = title;
        this.playerInventoryTitle = inv.getDisplayName();
        this.minecraft = Minecraft.getMinecraft();
        this.font = minecraft.fontRenderer;
    }
    public T getMenu() { return menu; }
    public ITextComponent getTitle() { return title; }

    // ---- 1.21 API ----
    protected void init() {}
    protected abstract void renderBg(GuiGraphics g, float pt, int mx, int my);
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title.getFormattedText(), titleLabelX, titleLabelY, 0x404040, false);
        g.drawString(font, playerInventoryTitle.getFormattedText(), inventoryLabelX, inventoryLabelY, 0x404040, false);
    }
    private float lastPt;
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.drawScreen(mx, my, pt);          // bg (renderBg) + slots + labels (renderLabels)
        bridge.render(g, mx, my, pt);
    }
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) { drawDefaultBackground(); }
    protected void renderTooltip(GuiGraphics g, int mx, int my) { renderHoveredToolTip(mx, my); }
    /** 1.21 AbstractContainerScreen.getTooltipFromContainerItem */
    protected java.util.List<net.minecraft.util.text.ITextComponent> getTooltipFromContainerItem(net.minecraft.item.ItemStack s) {
        java.util.List<net.minecraft.util.text.ITextComponent> out = new java.util.ArrayList<>();
        for (String l : getItemToolTip(s)) out.add(new net.minecraft.util.text.TextComponentString(l));
        return out;
    }
    public boolean mouseClicked(double x, double y, int b) {
        if (bridge.click(x, y, b)) return true;
        try { super.mouseClicked((int) x, (int) y, b); } catch (IOException ignored) {}
        return true;
    }
    public boolean mouseReleased(double x, double y, int b) { super.mouseReleased((int) x, (int) y, b); return true; }
    public boolean mouseDragged(double x, double y, int b, double dx, double dy) { super.mouseClickMove((int) x, (int) y, b, 0); return true; }
    public boolean mouseScrolled(double x, double y, double sx, double sy) { return false; }
    public void mouseMoved(double x, double y) {}
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256 || mc.gameSettings.keyBindInventory.isActiveAndMatches(scan)) { onClose(); return true; }
        return false;
    }
    public boolean keyReleased(int key, int scan, int mods) { return false; }
    public boolean charTyped(char c, int mods) { return false; }
    protected void containerTick() {}
    public void removed() {}
    public void onClose() { if (mc.player != null) mc.player.closeScreen(); else mc.displayGuiScreen(null); }
    public boolean isPauseScreen() { return false; }
    protected <W extends Widget> W addRenderableWidget(W w) { bridge.widgets.add(w); return w; }
    protected <W extends Widget> W addWidget(W w) { bridge.widgets.add(w); return w; }
    protected void removeWidget(Widget w) { bridge.widgets.remove(w); }
    protected void clearWidgets() { bridge.widgets.clear(); }
    public void setFocused(Widget w) { bridge.setFocus(w); }
    public Widget getFocused() { return bridge.focused; }
    /** 1.21: called after init() */
    protected void setInitialFocus() {}
    protected void setInitialFocus(Widget w) { setFocused(w); }
    public void init(net.minecraft.client.Minecraft mc, int w, int h) { setWorldAndResolution(mc, w, h); }
    protected boolean isHovering(int x, int y, int w, int h, double mx, double my) { return isPointInRegion(x, y, w, h, (int) mx, (int) my); }
    public static boolean hasShiftDown() { return isShiftKeyDown(); }
    public static boolean hasControlDown() { return isCtrlKeyDown(); }

    // ---- 1.12 hooks ----
    @Override
    public void initGui() {
        xSize = imageWidth; ySize = imageHeight;
        super.initGui();
        leftPos = guiLeft; topPos = guiTop;
        Keyboard.enableRepeatEvents(true);
        bridge.widgets.clear();
        init();
        setInitialFocus();
    }
    @Override public void drawScreen(int mx, int my, float pt) { lastPt = pt; xSize = imageWidth; ySize = imageHeight; render(new GuiGraphics(this), mx, my, pt); }
    @Override protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) { renderBg(new GuiGraphics(this), pt, mx, my); }
    @Override protected void drawGuiContainerForegroundLayer(int mx, int my) { renderLabels(new GuiGraphics(this), mx - leftPos, my - topPos); }
    @Override protected void mouseClicked(int x, int y, int b) { mouseClicked((double) x, (double) y, b); }
    @Override protected void mouseReleased(int x, int y, int b) { mouseReleased((double) x, (double) y, b); }
    @Override protected void mouseClickMove(int x, int y, int b, long t) { mouseDragged(x, y, b, 0, 0); }
    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int mx = Mouse.getEventX() * width / mc.displayWidth, my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (wheel != 0) mouseScrolled(mx, my, 0, Math.signum(wheel));
    }
    @Override protected void keyTyped(char c, int key) throws IOException {
        if (bridge.typeRaw(c, key)) return;
        if (key != 0 && keyPressed(Keys.toGlfw(key), key, Keys.mods())) return;
        if (c >= 32 && c != 127) charTyped(c, Keys.mods());
    }
    @Override public void updateScreen() { super.updateScreen(); bridge.tick(); containerTick(); }
    @Override public void onGuiClosed() { Keyboard.enableRepeatEvents(false); removed(); super.onGuiClosed(); }
    @Override public boolean doesGuiPauseGame() { return isPauseScreen(); }
}
