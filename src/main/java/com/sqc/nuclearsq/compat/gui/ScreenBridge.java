package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** shared widget bookkeeping for SqScreen and SqContainerScreen */
final class ScreenBridge {
    final List<Widget> widgets = new ArrayList<>();
    Widget focused;

    void render(GuiGraphics g, int mx, int my, float pt) { for (Widget w : widgets) w.render(g, mx, my, pt); }

    boolean click(double x, double y, int b) {
        for (Widget w : widgets) {
            if (w.mouseClicked(x, y, b)) {
                setFocus(w);
                return true;
            }
        }
        setFocus(null);
        return false;
    }
    void setFocus(Widget w) {
        if (focused != null && focused != w) focused.setFocused(false);
        focused = w;
        if (w != null) w.setFocused(true);
    }
    boolean typeRaw(char c, int lwjglKey) {
        for (Widget w : widgets) if (w instanceof EditBox e && e.isFocused() && e.typeRaw(c, lwjglKey)) return true;
        return false;
    }
    void tick() { for (Widget w : widgets) w.tick(); }
}
