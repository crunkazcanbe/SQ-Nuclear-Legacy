package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.*;
import net.minecraft.nbt.*;

/** NBT <-> Gson so codecs can save into tile entities / world data like 1.21's NbtOps */
public final class NbtOps implements Ops<NBTBase> {
    public static final NbtOps INSTANCE = new NbtOps();
    private NbtOps() {}

    public JsonElement toJson(NBTBase t) {
        if (t == null || t instanceof NBTTagEnd) return JsonNull.INSTANCE;
        if (t instanceof NBTTagCompound c) {
            JsonObject o = new JsonObject();
            for (String k : c.getKeySet()) o.add(k, toJson(c.getTag(k)));
            return o;
        }
        if (t instanceof NBTTagList l) {
            JsonArray a = new JsonArray();
            for (int i = 0; i < l.tagCount(); i++) a.add(toJson(l.get(i)));
            return a;
        }
        if (t instanceof NBTTagString s) return new JsonPrimitive(s.getString());
        if (t instanceof NBTTagByte b) return new JsonPrimitive(b.getByte());
        if (t instanceof NBTTagShort s) return new JsonPrimitive(s.getShort());
        if (t instanceof NBTTagInt i) return new JsonPrimitive(i.getInt());
        if (t instanceof NBTTagLong l) return new JsonPrimitive(l.getLong());
        if (t instanceof NBTTagFloat f) return new JsonPrimitive(f.getFloat());
        if (t instanceof NBTTagDouble d) return new JsonPrimitive(d.getDouble());
        if (t instanceof NBTTagIntArray a) { JsonArray r = new JsonArray(); for (int v : a.getIntArray()) r.add(v); return r; }
        if (t instanceof NBTTagLongArray) return new JsonPrimitive(t.toString());
        if (t instanceof NBTTagByteArray a) { JsonArray r = new JsonArray(); for (byte v : a.getByteArray()) r.add(v); return r; }
        return new JsonPrimitive(t.toString());
    }

    public NBTBase fromJson(JsonElement e) {
        if (e == null || e.isJsonNull()) return new NBTTagCompound();
        if (e.isJsonObject()) {
            NBTTagCompound c = new NBTTagCompound();
            for (var en : e.getAsJsonObject().entrySet()) c.setTag(en.getKey(), fromJson(en.getValue()));
            return c;
        }
        if (e.isJsonArray()) {
            NBTTagList l = new NBTTagList();
            for (JsonElement x : e.getAsJsonArray()) l.appendTag(fromJson(x));
            return l;
        }
        JsonPrimitive p = e.getAsJsonPrimitive();
        if (p.isBoolean()) return new NBTTagByte((byte) (p.getAsBoolean() ? 1 : 0));
        if (p.isString()) return new NBTTagString(p.getAsString());
        Number n = p.getAsNumber();
        double d = n.doubleValue();
        if (d == Math.rint(d) && !p.getAsString().contains(".")) {
            long v = n.longValue();
            return v == (int) v ? new NBTTagInt((int) v) : new NBTTagLong(v);
        }
        return new NBTTagDouble(d);
    }
}
