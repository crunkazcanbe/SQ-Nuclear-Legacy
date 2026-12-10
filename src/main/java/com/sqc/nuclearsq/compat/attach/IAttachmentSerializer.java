package com.sqc.nuclearsq.compat.attach;

import com.sqc.nuclearsq.compat.block.HolderLookup;

/** NeoForge IAttachmentSerializer (holder is the chunk/entity) */
public interface IAttachmentSerializer<S, T> {
    T read(Object holder, S tag, HolderLookup.Provider provider);
    S write(T value, HolderLookup.Provider provider);
}
