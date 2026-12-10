package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.JsonElement;

/** DynamicOps stand-in: every codec works on Gson trees; an Ops converts its own format to and from them */
public interface Ops<T> {
    JsonElement toJson(T t);
    T fromJson(JsonElement e);
}
