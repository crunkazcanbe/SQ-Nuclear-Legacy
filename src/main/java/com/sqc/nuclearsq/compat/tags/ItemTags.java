package com.sqc.nuclearsq.compat.tags;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.item.Item;

public final class ItemTags {
    private ItemTags() {}
    public static TagKey<Item> create(net.minecraft.util.ResourceLocation id) { return TagKey.create(Registries.ITEM, id); }
}
