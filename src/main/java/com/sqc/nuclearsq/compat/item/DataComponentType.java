package com.sqc.nuclearsq.compat.item;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.StreamCodec;
import com.sqc.nuclearsq.compat.reg.Named;
import net.minecraft.util.ResourceLocation;

/** 1.21 DataComponentType: kept in the stack's NBT under "sqc" -> name, written with its persistent codec */
public final class DataComponentType<T> implements Named {
    final Codec<T> codec;
    String key;
    private DataComponentType(Codec<T> codec) { this.codec = codec; }
    @Override public void setId(ResourceLocation id) { this.key = id.getPath(); }
    public String key() { return key; }

    public static <T> Builder<T> builder() { return new Builder<>(); }
    public static final class Builder<T> {
        private Codec<T> codec;
        public Builder<T> persistent(Codec<T> c) { codec = c; return this; }
        public Builder<T> networkSynchronized(StreamCodec<?, T> c) { return this; }
        public Builder<T> cacheEncoding() { return this; }
        public DataComponentType<T> build() { return new DataComponentType<>(codec); }
    }
}
