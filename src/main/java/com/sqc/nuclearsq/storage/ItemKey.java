package com.sqc.nuclearsq.storage;

import net.minecraft.item.ItemStack;

public final class ItemKey {
    private final ItemStack proto;
    private final int hash;

    private ItemKey(ItemStack proto) {
        this.proto = proto;
        this.hash = com.sqc.nuclearsq.compat.M12.hashItemAndComponents(proto);
    }

    public static ItemKey of(ItemStack stack) {
        return stack.isEmpty() ? null : new ItemKey(com.sqc.nuclearsq.compat.Vecs.copyWithCount(stack, 1));
    }

    public ItemStack stack(int count) {
        return com.sqc.nuclearsq.compat.Vecs.copyWithCount(proto, count);
    }

    public ItemStack proto() {
        return proto;
    }

    public boolean matches(ItemStack stack) {
        return com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(proto, stack);
    }

    public int maxStack() {
        return proto.getMaxStackSize();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemKey k && k.hash == hash && com.sqc.nuclearsq.compat.Vecs.sameItemSameComponents(proto, k.proto);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
