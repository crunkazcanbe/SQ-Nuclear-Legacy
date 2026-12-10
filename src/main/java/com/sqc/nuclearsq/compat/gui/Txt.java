package com.sqc.nuclearsq.compat.gui;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

/** 1.21 component styling helpers: withStyle(ChatFormatting...) */
public final class Txt {
    private Txt() {}
    public static ITextComponent style(ITextComponent c, TextFormatting... fmts) {
        for (TextFormatting f : fmts) {
            if (f.isColor()) c.getStyle().setColor(f);
            else if (f == TextFormatting.BOLD) c.getStyle().setBold(true);
            else if (f == TextFormatting.ITALIC) c.getStyle().setItalic(true);
            else if (f == TextFormatting.UNDERLINE) c.getStyle().setUnderlined(true);
            else if (f == TextFormatting.STRIKETHROUGH) c.getStyle().setStrikethrough(true);
            else if (f == TextFormatting.OBFUSCATED) c.getStyle().setObfuscated(true);
        }
        return c;
    }
    public static ITextComponent append(ITextComponent a, ITextComponent b) { return a.appendSibling(b); }
    public static ITextComponent append(ITextComponent a, String b) { return a.appendText(b); }
}
