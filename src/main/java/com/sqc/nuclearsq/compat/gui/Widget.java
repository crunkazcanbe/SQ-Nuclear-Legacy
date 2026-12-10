package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;

/** what addRenderableWidget accepts */
public interface Widget {
    void render(GuiGraphics g, int mx, int my, float pt);
    default boolean mouseClicked(double x, double y, int button) { return false; }
    default boolean keyPressed(int key, int scan, int mods) { return false; }
    default boolean charTyped(char c, int mods) { return false; }
    default void tick() {}
    default boolean isFocused() { return false; }
    default void setFocused(boolean f) {}
}
