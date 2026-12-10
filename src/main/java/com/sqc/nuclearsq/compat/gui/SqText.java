package com.sqc.nuclearsq.compat.gui;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

/** text created by ported code: 1.12 components plus 1.21's chainable withStyle / append */
public final class SqText {
    private SqText() {}

    public static class Literal extends TextComponentString {
        public Literal(String s) { super(s); }
        public Literal withStyle(TextFormatting... f) { Txt.style(this, f); return this; }
        public Literal withStyle(Style st) { setStyle(st); return this; }
        public Literal append(ITextComponent c) { appendSibling(c); return this; }
        public Literal append(String s) { appendText(s); return this; }
        public Literal withColor(int rgb) { Txt.style(this, SqStyle.nearest(rgb)); return this; }
        public Literal withStyle(java.util.function.UnaryOperator<SqStyle> f) { setStyle(f.apply(SqStyle.of(getStyle()))); return this; }
    }

    public static class Translatable extends TextComponentTranslation {
        public Translatable(String key, Object... args) { super(key, args); }
        public Translatable withStyle(TextFormatting... f) { Txt.style(this, f); return this; }
        public Translatable withStyle(Style st) { setStyle(st); return this; }
        public Translatable append(ITextComponent c) { appendSibling(c); return this; }
        public Translatable append(String s) { appendText(s); return this; }
        public Translatable withColor(int rgb) { Txt.style(this, SqStyle.nearest(rgb)); return this; }
        public Translatable withStyle(java.util.function.UnaryOperator<SqStyle> f) { setStyle(f.apply(SqStyle.of(getStyle()))); return this; }
    }
}
