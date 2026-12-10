package com.sqc.nuclearsq.compat.attach;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.reg.Named;
import net.minecraft.util.ResourceLocation;

import java.util.function.Supplier;

/** 1.21 AttachmentType: a named value on an entity, saved with its codec; also its own Supplier so call sites take either */
public final class AttachmentType<T> implements Named, Supplier<AttachmentType<T>> {
    final Supplier<T> def;
    final Codec<T> codec;
    final boolean copyOnDeath;
    String key;
    IAttachmentSerializer<net.minecraft.nbt.NBTTagCompound, T> nbt;

    private AttachmentType(Supplier<T> def, Codec<T> codec, boolean copy) { this.def = def; this.codec = codec; this.copyOnDeath = copy; Attachments.TYPES.add(this); }
    @Override public void setId(ResourceLocation id) { key = id.getPath(); }
    @Override public AttachmentType<T> get() { return this; }

    public static <T> Builder<T> builder(Supplier<T> def) { return new Builder<>(def); }
    public static final class Builder<T> {
        private final Supplier<T> def; private Codec<T> codec; private boolean copy;
        Builder(Supplier<T> d) { def = d; }
        public Builder<T> serialize(Codec<T> c) { codec = c; return this; }
        private IAttachmentSerializer<net.minecraft.nbt.NBTTagCompound, T> nbt;
        public Builder<T> serialize(IAttachmentSerializer<net.minecraft.nbt.NBTTagCompound, T> s) { nbt = s; return this; }
        public Builder<T> copyOnDeath() { copy = true; return this; }
        public Builder<T> sync(Object codec) { return this; }
        public AttachmentType<T> build() { AttachmentType<T> t = new AttachmentType<>(def, codec, copy); t.nbt = nbt; return t; }
    }
}
