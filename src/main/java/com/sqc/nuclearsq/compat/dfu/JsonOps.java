package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.JsonElement;

public final class JsonOps implements Ops<JsonElement> {
    public static final JsonOps INSTANCE = new JsonOps();
    public static final JsonOps COMPRESSED = INSTANCE;
    private JsonOps() {}
    public JsonElement toJson(JsonElement t) { return t; }
    public JsonElement fromJson(JsonElement e) { return e; }
}
