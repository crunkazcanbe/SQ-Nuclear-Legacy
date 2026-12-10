package com.sqc.nuclearsq.progression;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.gui.SqStyle;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.init.Items;

public final class TextMarks {
    private TextMarks() {}

    public static final String ITEM = "nsqi:";
    public static final String ICON_GAP = "   ";

    private static final Pattern TAG = Pattern.compile("\\*\\*|\\{(c|hover|item|f)=([^}]*)\\}|\\{/(c|hover|f)\\}");
    public static final Pattern BLOCK = Pattern.compile("^\\{(info|/info|drop|/drop|recipe)(?:=(.*))?\\}$");

    private static final Map<String, Integer> COL = Map.of("gold", 0xE8A33D, "cyan", 0xB4C2FF, "rot", 0xFF6B6B, "gruen", 0x5FE08A,
            "grau", 0x9AA0A8, "weiss", 0xFFFFFF, "orange", 0xFF9A4D, "lila", 0xC58BFF);

    private static final Map<String, String> FONT = Map.of("standard", "default", "uniform", "uniform", "zauber", "alt", "illager", "illageralt");

    public static Integer color(String name) {
        String n = name.trim();
        if (n.matches("#[0-9a-fA-F]{6}")) return Integer.parseInt(n.substring(1), 16);
        return COL.get(n.toLowerCase(java.util.Locale.ROOT));
    }

    public static Item item(String id) {
        ResourceLocation rl = new ResourceLocation(id.contains(":") ? id.trim() : NuclearSQ.MODID + ":" + id.trim());
        return rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).filter(i -> i != Items.AIR).orElse(null);
    }

    public static ITextComponent parse(String s, ToIntFunction<String> link, String linkPrefix) {
        ITextComponent out = new com.sqc.nuclearsq.compat.gui.SqText.Literal("");
        ArrayDeque<SqStyle> open = new ArrayDeque<>();
        SqStyle cur = SqStyle.EMPTY;
        boolean bold = false;
        int pos = 0;
        Matcher m = TAG.matcher(s);
        while (true) {
            boolean more = m.find();
            String part = s.substring(pos, more ? m.start() : s.length());
            if (!part.isEmpty()) {
                SqStyle st = bold ? cur.withColor(0xFFFFFF).withBold(true) : cur;
                int idx = bold && link != null ? link.applyAsInt(part) : -1;
                if (idx >= 0) st = cur.withColor(0xB4C2FF).withUnderlined(true).withInsertion(linkPrefix + idx);
                com.sqc.nuclearsq.compat.M12.append(out, new com.sqc.nuclearsq.compat.gui.SqText.Literal(part).withStyle(st));
            }
            if (!more) return out;
            pos = m.end();
            String tag = m.group(1), arg = m.group(2);
            if (m.group(3) != null) {
                if (!open.isEmpty()) cur = open.pop();
            } else if (tag == null) {
                bold = !bold;
            } else if (tag.equals("item")) {
                Item it = item(arg);
                com.sqc.nuclearsq.compat.M12.append(out, it == null ? new com.sqc.nuclearsq.compat.gui.SqText.Literal(arg).withStyle(cur)
                        : new com.sqc.nuclearsq.compat.gui.SqText.Literal(ICON_GAP).append(com.sqc.nuclearsq.compat.M12.getDescription(it)).withStyle(cur.withInsertion(ITEM + BuiltInRegistries.ITEM.getKey(it))));
            } else {
                open.push(cur);
                if (tag.equals("c")) {
                    Integer c = color(arg);
                    if (c != null) cur = cur.withColor(c);
                } else if (tag.equals("f")) {
                    String f = FONT.get(arg.trim().toLowerCase(java.util.Locale.ROOT));
                    if (f != null) cur = cur.withFont(new net.minecraft.util.ResourceLocation(f));
                } else {
                    cur = cur.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new com.sqc.nuclearsq.compat.gui.SqText.Literal(arg)));
                }
            }
        }
    }
}
