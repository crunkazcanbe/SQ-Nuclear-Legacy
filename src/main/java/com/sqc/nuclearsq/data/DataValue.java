package com.sqc.nuclearsq.data;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.MathHelper;

public record DataValue(String key, ITextComponent label, double value, double max, String unit) {
    public float frac() {
        return max > 0 ? MathHelper.clamp((float) (value / max), 0f, 1f) : 0f;
    }

    public String text() {
        return number(value) + (unit.isEmpty() ? "" : " " + unit);
    }

    public static String number(double v) {
        if (Double.isInfinite(v)) return "\u221e";
        if (Math.abs(v - Math.rint(v)) < 1e-6) return Long.toString(Math.round(v));
        return String.format(java.util.Locale.ROOT, "%.1f", v);
    }
}
