package com.sqc.nuclearsq.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.util.JsonUtils;

/** 1.21 GsonHelper over 1.12 JsonUtils */
public final class GsonHelper {
    private GsonHelper() {}
    public static String getAsString(JsonObject o, String k) { return JsonUtils.getString(o, k); }
    public static String getAsString(JsonObject o, String k, String d) { return JsonUtils.getString(o, k, d); }
    public static int getAsInt(JsonObject o, String k) { return JsonUtils.getInt(o, k); }
    public static int getAsInt(JsonObject o, String k, int d) { return JsonUtils.getInt(o, k, d); }
    public static long getAsLong(JsonObject o, String k, long d) { return o.has(k) ? o.get(k).getAsLong() : d; }
    public static float getAsFloat(JsonObject o, String k) { return JsonUtils.getFloat(o, k); }
    public static float getAsFloat(JsonObject o, String k, float d) { return JsonUtils.getFloat(o, k, d); }
    public static double getAsDouble(JsonObject o, String k, double d) { return o.has(k) ? o.get(k).getAsDouble() : d; }
    public static boolean getAsBoolean(JsonObject o, String k) { return JsonUtils.getBoolean(o, k); }
    public static boolean getAsBoolean(JsonObject o, String k, boolean d) { return JsonUtils.getBoolean(o, k, d); }
    public static JsonObject getAsJsonObject(JsonObject o, String k) { return JsonUtils.getJsonObject(o, k); }
    public static JsonObject getAsJsonObject(JsonObject o, String k, JsonObject d) { return JsonUtils.getJsonObject(o, k, d); }
    public static JsonArray getAsJsonArray(JsonObject o, String k) { return JsonUtils.getJsonArray(o, k); }
    public static JsonArray getAsJsonArray(JsonObject o, String k, JsonArray d) { return JsonUtils.getJsonArray(o, k, d); }
    public static boolean isStringValue(JsonObject o, String k) { return JsonUtils.isString(o, k); }
    public static JsonObject parse(String s) { return new com.google.gson.JsonParser().parse(s).getAsJsonObject(); }
}
