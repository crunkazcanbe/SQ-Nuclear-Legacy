package com.sqc.nuclearsq.compat.gui;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.21 FormattedCharSequence on 1.12: one wrapped line of styled characters (keeps each char's Style, so insertions,
 * hover events and colours survive word-wrapping like they do in 1.21's Font.split).
 */
public final class FormattedCharSequence {
    @FunctionalInterface public interface Sink { boolean accept(int index, Style style, int codepoint); }

    private final String chars;
    private final Style[] styles;
    public static final FormattedCharSequence EMPTY = new FormattedCharSequence("", new Style[0]);

    private FormattedCharSequence(String chars, Style[] styles) { this.chars = chars; this.styles = styles; }

    public static FormattedCharSequence of(ITextComponent c) {
        StringBuilder b = new StringBuilder(); List<Style> st = new ArrayList<>();
        flatten(c, b, st);
        return new FormattedCharSequence(b.toString(), st.toArray(new Style[0]));
    }
    public static FormattedCharSequence of(String s) { return of(new net.minecraft.util.text.TextComponentString(s)); }

    private static void flatten(ITextComponent root, StringBuilder b, List<Style> st) {
        for (ITextComponent c : root) {
            String t = c.getUnformattedComponentText();
            Style s = c.getStyle();
            for (int i = 0; i < t.length(); i++) { b.append(t.charAt(i)); st.add(s); }
        }
    }

    /** Font.split: word-wrap a component to width, styles kept per character */
    public static List<FormattedCharSequence> split(FontRenderer font, ITextComponent c, int width) {
        FormattedCharSequence all = of(c);
        List<FormattedCharSequence> out = new ArrayList<>();
        int start = 0, lastSpace = -1, w = 0;
        for (int i = 0; i < all.chars.length(); i++) {
            char ch = all.chars.charAt(i);
            if (ch == '\n') { out.add(all.sub(start, i)); start = i + 1; lastSpace = -1; w = 0; continue; }
            int cw = font.getCharWidth(ch) + (Boolean.TRUE.equals(all.styles[i].getBold()) ? 1 : 0);
            if (ch == ' ') lastSpace = i;
            if (w + cw > width && i > start) {
                int cut = lastSpace > start ? lastSpace : i;
                out.add(all.sub(start, cut));
                start = cut < all.chars.length() && all.chars.charAt(cut) == ' ' ? cut + 1 : cut;
                lastSpace = -1;
                w = 0;
                for (int k = start; k <= i; k++) w += font.getCharWidth(all.chars.charAt(k)) + (Boolean.TRUE.equals(all.styles[k].getBold()) ? 1 : 0);
                continue;
            }
            w += cw;
        }
        if (start < all.chars.length() || out.isEmpty()) out.add(all.sub(start, all.chars.length()));
        return out;
    }

    private FormattedCharSequence sub(int a, int b) {
        Style[] s = new Style[b - a];
        System.arraycopy(styles, a, s, 0, b - a);
        return new FormattedCharSequence(chars.substring(a, b), s);
    }

    public boolean accept(Sink sink) {
        for (int i = 0; i < chars.length(); i++) if (!sink.accept(i, styles[i], chars.charAt(i))) return false;
        return true;
    }

    /** FormattedCharSequence.codepoint(cp, style) as a formatted String (for width/drawing) */
    public static String codepoint(int cp, Style st) { return st.getFormattingCode() + new String(Character.toChars(cp)); }

    /** the line as a formatted String for FontRenderer */
    public String text() {
        StringBuilder b = new StringBuilder();
        Style prev = null;
        for (int i = 0; i < chars.length(); i++) {
            if (styles[i] != prev) { b.append("§r").append(styles[i].getFormattingCode()); prev = styles[i]; }
            b.append(chars.charAt(i));
        }
        return b.toString();
    }
    public String plain() { return chars; }
    public boolean isEmpty() { return chars.isEmpty(); }

    /** Font.getSplitter().componentStyleAtWidth(seq, x) */
    public Style styleAt(FontRenderer font, int x) {
        int w = 0;
        for (int i = 0; i < chars.length(); i++) {
            w += font.getCharWidth(chars.charAt(i)) + (Boolean.TRUE.equals(styles[i].getBold()) ? 1 : 0);
            if (x < w) return styles[i];
        }
        return null;
    }
    @Override public String toString() { return text(); }
}
