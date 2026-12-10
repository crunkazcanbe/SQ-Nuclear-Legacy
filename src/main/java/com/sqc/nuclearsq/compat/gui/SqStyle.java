package com.sqc.nuclearsq.compat.gui;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;

/**
 * 1.21 immutable Style (Style.EMPTY.withColor(..).withBold(..)) on a 1.12 Style. RGB colours map to the nearest
 * of the 16 chat colours (1.12 text has no true colour). ponytail: nearest-colour; exact RGB needs a custom font renderer.
 */
public final class SqStyle extends Style {
    public static final SqStyle EMPTY = new SqStyle();

    private SqStyle copy() {
        SqStyle s = new SqStyle();
        s.setColor(getColor()); s.setBold(getBold()); s.setItalic(getItalic()); s.setUnderlined(getUnderlined());
        s.setStrikethrough(getStrikethrough()); s.setObfuscated(getObfuscated());
        s.setClickEvent(getClickEvent()); s.setHoverEvent(getHoverEvent()); s.setInsertion(getInsertion());
        return s;
    }
    public static SqStyle of(Style st) {
        SqStyle s = new SqStyle();
        if (st == null) return s;
        s.setColor(st.getColor()); s.setBold(st.getBold()); s.setItalic(st.getItalic()); s.setUnderlined(st.getUnderlined());
        s.setStrikethrough(st.getStrikethrough()); s.setObfuscated(st.getObfuscated());
        s.setClickEvent(st.getClickEvent()); s.setHoverEvent(st.getHoverEvent()); s.setInsertion(st.getInsertion());
        return s;
    }

    public SqStyle withColor(TextFormatting f) { SqStyle s = copy(); s.setColor(f); return s; }
    public SqStyle withColor(int rgb) { return withColor(nearest(rgb)); }
    public SqStyle withBold(Boolean b) { SqStyle s = copy(); s.setBold(b); return s; }
    public SqStyle withItalic(Boolean b) { SqStyle s = copy(); s.setItalic(b); return s; }
    public SqStyle withUnderlined(Boolean b) { SqStyle s = copy(); s.setUnderlined(b); return s; }
    public SqStyle withStrikethrough(Boolean b) { SqStyle s = copy(); s.setStrikethrough(b); return s; }
    public SqStyle withObfuscated(Boolean b) { SqStyle s = copy(); s.setObfuscated(b); return s; }
    public SqStyle withInsertion(String i) { SqStyle s = copy(); s.setInsertion(i); return s; }
    public SqStyle withHoverEvent(HoverEvent e) { SqStyle s = copy(); s.setHoverEvent(e); return s; }
    public SqStyle withClickEvent(ClickEvent e) { SqStyle s = copy(); s.setClickEvent(e); return s; }
    public SqStyle withFont(ResourceLocation font) { return this; }
    public SqStyle applyFormat(TextFormatting f) {
        if (f.isColor()) return withColor(f);
        switch (f) {
            case BOLD: return withBold(true);
            case ITALIC: return withItalic(true);
            case UNDERLINE: return withUnderlined(true);
            case STRIKETHROUGH: return withStrikethrough(true);
            case OBFUSCATED: return withObfuscated(true);
            default: return EMPTY;
        }
    }

    private static final int[] RGB = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    public static TextFormatting nearest(int rgb) {
        int best = 15; long bd = Long.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            int dr = (RGB[i] >> 16 & 255) - (rgb >> 16 & 255), dg = (RGB[i] >> 8 & 255) - (rgb >> 8 & 255), db = (RGB[i] & 255) - (rgb & 255);
            long d = (long) dr * dr + (long) dg * dg + (long) db * db;
            if (d < bd) { bd = d; best = i; }
        }
        return TextFormatting.fromColorIndex(best);
    }
}
